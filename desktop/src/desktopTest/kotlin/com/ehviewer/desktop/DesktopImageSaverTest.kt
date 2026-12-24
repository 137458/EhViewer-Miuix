package com.ehviewer.desktop

import java.nio.charset.CodingErrorAction
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okio.FileMetadata
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.Path.Companion.toPath

class DesktopImageSaverTest {
    private fun tempDir(tag: String): okio.Path = Files.createTempDirectory("eh_saver_$tag").toFile().absolutePath.toPath()

    private inline fun <T> withTempDir(tag: String, block: (okio.Path) -> T): T {
        val dir = tempDir(tag)
        try {
            return block(dir)
        } finally {
            dir.toFile().deleteRecursively()
        }
    }

    @Test
    fun fileNameDerivedFromUrlLastSegment() {
        assertEquals(
            "123-456.webp",
            DesktopImageSaver.fileNameForUrl("https://ei.example/t/abc/123-456.webp", gid = 42L, page = 3),
        )
        assertEquals(
            "cover.jpg",
            DesktopImageSaver.fileNameForUrl("https://ehgt.org/w/01/cover.jpg", gid = 42L, page = 1),
        )
    }

    @Test
    fun fileNameFallsBackWithoutUsableExtension() {
        // 无扩展名/空段回退 eh_{gid}_p{page}.jpg
        assertEquals(
            "eh_42_p3.jpg",
            DesktopImageSaver.fileNameForUrl("https://e-hentai.org/fullimage?q=x", gid = 42L, page = 3),
        )
        assertEquals(
            "eh_42_p1.jpg",
            DesktopImageSaver.fileNameForUrl("https://e-hentai.org/", gid = 42L, page = 1),
        )
    }

    @Test
    fun illegalNameCharactersSanitized() {
        assertEquals(
            "a_b_c.jpg",
            DesktopImageSaver.fileNameForUrl("https://x/a:b\\c.jpg", gid = 1L, page = 1),
        )
    }

    @Test
    fun windowsReservedNamesGetPrefix() {
        // CON/NUL 等保留名在 Windows 上无法创建，落盘前统一加前缀
        assertEquals("_CON.jpg", DesktopImageSaver.fileNameForUrl("https://x/CON.jpg", gid = 1L, page = 1))
        assertEquals("_nul.jpg", DesktopImageSaver.fileNameForUrl("https://x/nul.jpg", gid = 1L, page = 1))
        assertEquals("_LPT1.png", DesktopImageSaver.fileNameForUrl("https://x/LPT1.png", gid = 1L, page = 1))
        // 含保留名但主名更长的不是保留名
        assertEquals("CONSOLE.jpg", DesktopImageSaver.fileNameForUrl("https://x/CONSOLE.jpg", gid = 1L, page = 1))
    }

    @Test
    fun overlyLongNamesAreTruncated() {
        val longName = "a".repeat(300) + ".jpg"
        val sanitized = DesktopImageSaver.sanitizeFileName(longName)
        assertTrue(sanitized.length <= 160, "文件名应被截断，实际: $sanitized")
        assertTrue(sanitized.endsWith(".jpg"))
    }

    @Test
    fun overlyLongUnicodeNamesStayWithinFileNameLimitsWithoutBrokenSurrogates() {
        val emojiName = "😀".repeat(60) + ".webp"
        val sanitizedEmoji = DesktopImageSaver.sanitizeFileName(emojiName)
        assertTrue(sanitizedEmoji.endsWith(".webp"), "截断必须保留扩展名，实际: $sanitizedEmoji")
        assertTrue(sanitizedEmoji.length <= 120, "UTF-16 长度必须受限，实际: ${sanitizedEmoji.length}")
        val malformed = runCatching {
            Charsets.UTF_8.newEncoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .encode(java.nio.CharBuffer.wrap(sanitizedEmoji))
        }.exceptionOrNull()
        assertNull(malformed, "截断不能拆开代理对，否则落盘会失败或产生替换字符")

        val cjkName = "汉".repeat(200) + ".png"
        val sanitizedCjk = DesktopImageSaver.sanitizeFileName(cjkName)
        assertTrue(sanitizedCjk.endsWith(".png"), "截断必须保留扩展名，实际: $sanitizedCjk")
        val byteLength = sanitizedCjk.toByteArray(Charsets.UTF_8).size
        assertTrue(byteLength <= 255, "UTF-8 文件名不能超过常见文件系统的 255 字节上限，实际: $byteLength")
        assertTrue(sanitizedCjk.length <= 120, "UTF-16 长度必须受限，实际: ${sanitizedCjk.length}")
    }

    @Test
    fun overlyLongNamesEndingWithSpaceOrDotAtCutoffRemainValidSingleSegmentNames() {
        val cases = listOf(
            "a".repeat(119) + " " + "b".repeat(20),
            "a".repeat(119) + "." + "b".repeat(20),
            "a." + " ".repeat(118) + "b".repeat(20),
            " ".repeat(5) + ".".repeat(130) + "x",
        )
        withTempDir("cutoff_trim") { dir ->
            cases.forEach { raw ->
                val sanitized = DesktopImageSaver.sanitizeFileName(raw)
                assertTrue(
                    DesktopImageSaver.isValidSingleSegmentName(sanitized),
                    "截断后的文件名必须是合法单段名，raw=$raw, sanitized='$sanitized'",
                )
                assertTrue(
                    !sanitized.endsWith(' ') && !sanitized.endsWith('.'),
                    "截断后的文件名不能以空格或点结尾，raw=$raw, sanitized='$sanitized'",
                )
                assertEquals(dir, DesktopImageSaver.uniqueTarget(dir, sanitized, FileSystem.SYSTEM).parent)
            }
        }
    }

    @Test
    fun saveBytesCleansTempFileOnCancellation() = runBlocking {
        withTempDir("cancel_cleanup") { dir ->
            val cancellingFs = object : ForwardingFileSystem(FileSystem.SYSTEM) {
                override fun atomicMove(source: okio.Path, target: okio.Path): Unit = throw CancellationException("cancelled during move")
            }
            assertFailsWith<CancellationException> {
                DesktopImageSaver.saveBytes(byteArrayOf(1, 2, 3), dir, "cover.jpg", cancellingFs)
            }
            val remaining = FileSystem.SYSTEM.list(dir)
            assertTrue(remaining.isEmpty(), "协程取消后不得残留临时文件: $remaining")
        }
    }

    @Test
    fun concurrentSavesWithSameNameKeepEveryFileIntact() = runBlocking {
        withTempDir("concurrent") { dir ->
            val count = 8
            val slowFs = SlowExistsFileSystem(FileSystem.SYSTEM, dir / "cover.jpg", delayMs = 150)
            val payloads = (0 until count).map { index ->
                ByteArray(2048) { offset -> ((index + 1) * 37 + offset).toByte() }
            }
            val results = withTimeout(15_000) {
                coroutineScope {
                    payloads.map { bytes ->
                        async(Dispatchers.IO) {
                            runCatching { DesktopImageSaver.saveBytes(bytes, dir, "cover.jpg", slowFs) }
                        }
                    }.awaitAll()
                }
            }
            val failures = results.mapNotNull { it.exceptionOrNull() }
            assertTrue(failures.isEmpty(), "并发保存不应因同名竞争失败: $failures")
            val targets = results.map { it.getOrThrow() }
            assertEquals(count, targets.toSet().size, "每次保存必须获得独立目标文件")
            assertEquals(
                (0 until count).map { if (it == 0) "cover.jpg" else "cover($it).jpg" }.toSet(),
                targets.map { it.name }.toSet(),
            )
            targets.zip(payloads).forEach { (target, expected) ->
                assertEquals(dir, target.parent)
                assertContentEquals(expected, FileSystem.SYSTEM.read(target) { readByteArray() })
            }
        }
    }

    private class SlowExistsFileSystem(
        delegate: FileSystem,
        private val slowPath: okio.Path,
        private val delayMs: Long,
    ) : ForwardingFileSystem(delegate) {
        override fun metadataOrNull(path: okio.Path): FileMetadata? {
            if (path == slowPath) Thread.sleep(delayMs)
            return super.metadataOrNull(path)
        }
    }

    @Test
    fun uniqueTargetAppendsCounterOnCollision() {
        withTempDir("collision") { dir ->
            val fs = FileSystem.SYSTEM
            // 无冲突：原名
            assertEquals(dir / "pic.jpg", DesktopImageSaver.uniqueTarget(dir, "pic.jpg", fs))
            fs.write(dir / "pic.jpg") { }
            assertEquals(dir / "pic(1).jpg", DesktopImageSaver.uniqueTarget(dir, "pic.jpg", fs))
            fs.write(dir / "pic(1).jpg") { }
            assertEquals(dir / "pic(2).jpg", DesktopImageSaver.uniqueTarget(dir, "pic.jpg", fs))
        }
    }

    @Test
    fun uniqueTargetMissingDirectoryFails() {
        val fs = FileSystem.SYSTEM
        val dir = tempDir("absent_root")
        try {
            val absent = dir / "absent"
            assertFailsWith<java.io.IOException> {
                DesktopImageSaver.uniqueTarget(absent, "a.jpg", fs)
            }
        } finally {
            dir.toFile().deleteRecursively()
        }
    }

    @Test
    fun uniqueTargetRejectsPathTraversal() {
        withTempDir("traversal") { dir ->
            val fs = FileSystem.SYSTEM
            // 名称必须是单段文件名：任何分隔符或 ".." 都不能把目标移出保存目录
            assertFailsWith<java.io.IOException> { DesktopImageSaver.uniqueTarget(dir, "../escaped.jpg", fs) }
            assertFailsWith<java.io.IOException> { DesktopImageSaver.uniqueTarget(dir, "sub/escaped.jpg", fs) }
            assertFailsWith<java.io.IOException> { DesktopImageSaver.uniqueTarget(dir, "sub\\escaped.jpg", fs) }
            assertFailsWith<java.io.IOException> { DesktopImageSaver.uniqueTarget(dir, "..", fs) }
            assertFailsWith<java.io.IOException> { DesktopImageSaver.uniqueTarget(dir, "   ", fs) }
        }
    }

    @Test
    fun uniqueTargetStaysInsideDirectory() {
        withTempDir("inside") { dir ->
            val fs = FileSystem.SYSTEM
            val target = DesktopImageSaver.uniqueTarget(dir, "a.jpg", fs)
            assertEquals(dir, target.parent)
        }
    }

    @Test
    fun resolveSaveDirPrefersConfiguredDirectory() {
        val home = Files.createTempDirectory("eh_saver_home").toString()
        val configured = Files.createTempDirectory("eh_saver_configured")
        try {
            val target = configured.resolve("pics").toString()
            // 实现统一正斜杠风格，期望值同构
            assertEquals(
                target.replace('\\', '/').toPath(),
                DesktopImageSaver.resolveSaveDir(configured = target, userHome = home),
            )
        } finally {
            configured.toFile().deleteRecursively()
        }
    }

    @Test
    fun resolveSaveDirFallsBackToDownloadsWhenUnconfiguredOrInvalid() {
        val home = Files.createTempDirectory("eh_saver_home2").toString()
        // 未配置：默认下载目录
        assertEquals("$home/Downloads/EhViewer".toPath(), DesktopImageSaver.resolveSaveDir(configured = null, userHome = home))
        // 配置不可创建（含非法字符）：回落下载目录
        assertEquals(
            "$home/Downloads/EhViewer".toPath(),
            DesktopImageSaver.resolveSaveDir(configured = "\u0000illegal", userHome = home),
        )
        // 空白配置等同未配置
        assertEquals("$home/Downloads/EhViewer".toPath(), DesktopImageSaver.resolveSaveDir(configured = "   ", userHome = home))
    }
}
