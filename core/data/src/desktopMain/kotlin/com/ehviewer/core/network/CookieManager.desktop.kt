package com.ehviewer.core.network

import com.ehviewer.core.DesktopDirs
import io.ktor.http.Cookie
import io.ktor.http.Url
import java.net.CookieStore
import java.net.HttpCookie
import java.net.URI
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path as NioPath
import java.nio.file.StandardOpenOption
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import okio.Path
import okio.Path.Companion.toPath

// 落盘键：同一 cookie 无论由哪个请求 URI 写入都归并到一条记录
internal data class CookieKey(val domain: String, val path: String, val name: String)

private data class CookieFileStamp(val exists: Boolean, val size: Long, val lastModifiedMillis: Long)

private val cookieStoreLocks = ConcurrentHashMap<Path, Any>()
private val cookieStoreVersions = ConcurrentHashMap<Path, AtomicLong>()

private fun lockFilePath(path: Path): Path = path.parent?.let { it / "${path.name}.lock" } ?: "${path.name}.lock".toPath()

private fun readFileStamp(path: Path): CookieFileStamp {
    val nioPath = NioPath.of(path.toString())
    return if (!Files.exists(nioPath)) {
        CookieFileStamp(exists = false, size = -1L, lastModifiedMillis = -1L)
    } else {
        runCatching {
            CookieFileStamp(
                exists = true,
                size = Files.size(nioPath),
                lastModifiedMillis = Files.getLastModifiedTime(nioPath).toMillis(),
            )
        }.getOrElse {
            CookieFileStamp(exists = false, size = -1L, lastModifiedMillis = -1L)
        }
    }
}

// 内存 cookie 在桌面重启即丢登录态；getCookieManager() 每次调用返回新 CookieManager，
// store 必须全局单例，否则多实例各自持内存态会互相覆盖
internal class DesktopCookieStore(private val cookieFile: () -> Path) : CookieStore {
    private val entries = LinkedHashMap<CookieKey, CookieJsonRecord>()
    private var loadedPath: Path? = null
    private var loadedVersion: Long = -1L
    private var loadedFileStamp: CookieFileStamp? = null

    init {
        refreshEntriesFromDisk()
    }

    override fun add(uri: URI, cookie: HttpCookie) {
        val host = normalizedHost(uri) ?: return
        val rawDomain = cookie.domain
        val hostOnly = rawDomain == null
        val domain = if (hostOnly) host else normalizeCookieDomain(rawDomain) ?: return
        // 域属性必须覆盖请求 host，且拒绝顶层单标签域（supercookie 可向任意站点广播）
        if (!hostOnly && !cookieDomainMatches(domain, host, hostOnly = false)) return
        if (!hostOnly && !domain.contains('.')) return
        val path = cookie.path?.let(::normalizeCookiePath) ?: defaultCookiePath(uri)
        val key = CookieKey(domain, path, cookie.name)
        val maxAgeSeconds = cookie.maxAge
        withLockedStore { persistence, normalizedPath ->
            // maxAge=0 = 删除指令，不落盘新值
            if (maxAgeSeconds == 0L) {
                if (entries.remove(key) != null) save(persistence, normalizedPath)
                return@withLockedStore
            }
            val expiresAt = if (maxAgeSeconds > 0) System.currentTimeMillis() + maxAgeSeconds * 1000 else null
            entries[key] = CookieJsonRecord(
                name = cookie.name,
                value = cookie.value,
                domain = domain,
                path = path,
                secure = cookie.secure,
                hostOnly = hostOnly,
                expiresAtEpochMs = expiresAt,
            )
            save(persistence, normalizedPath)
        }
    }

    override fun get(uri: URI): List<HttpCookie> = withFreshEntries {
        val host = normalizedHost(uri)
        if (host == null) {
            return@withFreshEntries emptyList()
        }
        val now = System.currentTimeMillis()
        val requestPath = normalizeCookiePath(uri.path)
        // Secure cookie 只允许随 https 发往网络，明文通道下等同不存在
        val secureChannel = uri.scheme?.equals("https", ignoreCase = true) == true
        entries.values
            .filter { !it.isExpired(now) }
            .filter { cookieDomainMatches(it.domain, host, it.hostOnly) }
            .filter { cookiePathMatches(requestPath, it.path) }
            .filter { secureChannel || !it.secure }
            .sortedByDescending { it.path.length }
            .map { it.toHttpCookie(now) }
    }

    override fun getCookies(): List<HttpCookie> = withFreshEntries {
        val now = System.currentTimeMillis()
        entries.values.filter { !it.isExpired(now) }.map { it.toHttpCookie(now) }
    }

    override fun getURIs(): List<URI> = withFreshEntries {
        entries.values.map { URI("https", it.domain, it.path, null) }
    }

    override fun remove(uri: URI, cookie: HttpCookie): Boolean = withLockedStore { persistence, normalizedPath ->
        val host = normalizedHost(uri) ?: return@withLockedStore false
        val domain = cookie.domain?.let(::normalizeCookieDomain) ?: host
        val path = cookie.path?.let(::normalizeCookiePath) ?: defaultCookiePath(uri)
        val removed = entries.remove(CookieKey(domain, path, cookie.name)) != null
        if (removed) save(persistence, normalizedPath)
        removed
    }

    override fun removeAll(): Boolean = withLockedStore { persistence, normalizedPath ->
        val hadAny = entries.isNotEmpty()
        entries.clear()
        save(persistence, normalizedPath)
        hadAny
    }

    private fun normalizedHost(uri: URI): String? = uri.host?.lowercase()?.takeIf { it.isNotEmpty() }

    private fun defaultCookiePath(uri: URI): String {
        val requestPath = uri.path.orEmpty()
        if (!requestPath.startsWith("/")) return "/"
        val lastSlash = requestPath.lastIndexOf('/')
        return if (lastSlash <= 0) "/" else requestPath.substring(0, lastSlash)
    }

    private fun <T> withCrossProcessLock(path: Path, block: () -> T): T {
        val lockNioPath = NioPath.of(lockFilePath(path).toString())
        lockNioPath.parent?.let { Files.createDirectories(it) }
        return FileChannel.open(lockNioPath, StandardOpenOption.CREATE, StandardOpenOption.WRITE).use { channel ->
            channel.lock().use {
                block()
            }
        }
    }

    private fun reloadEntriesLocked(normalizedPath: Path, versionCounter: AtomicLong, persistence: CookiePersistence) {
        entries.clear()
        persistence.load().forEach { entries[CookieKey(it.domain, it.path, it.name)] = it }
        loadedPath = normalizedPath
        loadedVersion = versionCounter.get()
        loadedFileStamp = readFileStamp(normalizedPath)
    }

    private fun refreshEntriesFromDisk() {
        val normalizedPath = cookieFile().normalized()
        val lock = cookieStoreLocks.computeIfAbsent(normalizedPath) { Any() }
        val versionCounter = cookieStoreVersions.computeIfAbsent(normalizedPath) { AtomicLong(0L) }
        synchronized(lock) {
            synchronized(this) {
                val persistence = CookiePersistence(normalizedPath)
                if (Files.exists(NioPath.of(normalizedPath.toString()))) {
                    withCrossProcessLock(normalizedPath) {
                        reloadEntriesLocked(normalizedPath, versionCounter, persistence)
                    }
                } else {
                    entries.clear()
                    loadedPath = normalizedPath
                    loadedVersion = versionCounter.get()
                    loadedFileStamp = readFileStamp(normalizedPath)
                }
            }
        }
    }

    private fun <T> withFreshEntries(block: () -> T): T {
        val normalizedPath = cookieFile().normalized()
        val lock = cookieStoreLocks.computeIfAbsent(normalizedPath) { Any() }
        val versionCounter = cookieStoreVersions.computeIfAbsent(normalizedPath) { AtomicLong(0L) }
        return synchronized(lock) {
            synchronized(this) {
                val currentVersion = versionCounter.get()
                val currentStamp = readFileStamp(normalizedPath)
                if (loadedPath != normalizedPath || loadedVersion != currentVersion || loadedFileStamp != currentStamp) {
                    val persistence = CookiePersistence(normalizedPath)
                    if (currentStamp.exists) {
                        withCrossProcessLock(normalizedPath) {
                            reloadEntriesLocked(normalizedPath, versionCounter, persistence)
                        }
                    } else {
                        entries.clear()
                        loadedPath = normalizedPath
                        loadedVersion = currentVersion
                        loadedFileStamp = currentStamp
                    }
                }
                block()
            }
        }
    }

    private fun <T> withLockedStore(block: (CookiePersistence, Path) -> T): T {
        val normalizedPath = cookieFile().normalized()
        val persistence = CookiePersistence(normalizedPath)
        val lock = cookieStoreLocks.computeIfAbsent(normalizedPath) { Any() }
        val versionCounter = cookieStoreVersions.computeIfAbsent(normalizedPath) { AtomicLong(0L) }
        return synchronized(lock) {
            withCrossProcessLock(normalizedPath) {
                synchronized(this) {
                    // 在同进程锁与跨进程文件锁内重载磁盘，确保多实例与多进程合并变更而不互覆
                    reloadEntriesLocked(normalizedPath, versionCounter, persistence)
                    val result = block(persistence, normalizedPath)
                    loadedPath = normalizedPath
                    loadedVersion = versionCounter.get()
                    loadedFileStamp = readFileStamp(normalizedPath)
                    result
                }
            }
        }
    }

    private fun save(persistence: CookiePersistence, normalizedPath: Path) {
        persistence.save(entries.values.toList())
        cookieStoreVersions.computeIfAbsent(normalizedPath) { AtomicLong(0L) }.incrementAndGet()
    }
}

private val defaultCookieStore: DesktopCookieStore by lazy {
    DesktopCookieStore { DesktopDirs.filesDir / "cookies.dat" }
}

internal class DesktopCookieManager(private val store: CookieStore = defaultCookieStore) : CookieManager {
    override fun getCookies(url: Url): Map<String, String>? {
        val cookies = store.get(URI(url.toString()))
        if (cookies.isEmpty()) return null
        // get() 已按路径长度降序返回，同名 cookie 取路径更具体的一条（RFC 6265 §5.4）
        val result = LinkedHashMap<String, String>(cookies.size)
        cookies.forEach { result.putIfAbsent(it.name, it.value) }
        return result
    }

    override fun setCookie(url: Url, cookie: Cookie) {
        val uri = URI(url.toString())
        val maxAgeSeconds = cookie.maxAge
        val expiresAt = cookie.expires
        val httpCookie = HttpCookie(cookie.name, cookie.value).apply {
            // 域属性缺省时保持 null：由 store 记为 host-only，避免放宽到子域
            cookie.domain?.let { domain = it }
            cookie.path?.let { path = it }
            setSecure(cookie.secure)
            maxAge = when {
                maxAgeSeconds != null -> maxAgeSeconds.toLong()
                // 绝对过期换算成剩余秒数，store 再落成绝对时间戳
                expiresAt != null -> ((expiresAt.timestamp - System.currentTimeMillis()) / 1000).coerceAtLeast(0)
                else -> -1L
            }
        }
        store.add(uri, httpCookie)
    }

    override fun removeAllCookies() {
        store.removeAll()
    }

    override fun flush() {
        // store 每次变更即同步写盘，无积压批次可刷写
    }
}

actual fun getCookieManager(): CookieManager = DesktopCookieManager()
