package com.ehviewer.desktop

import com.ehviewer.core.database.EhDatabase
import com.ehviewer.core.database.model.DownloadDirname
import com.ehviewer.core.database.model.DownloadEntity
import com.ehviewer.core.database.model.DownloadInfo
import com.ehviewer.core.database.model.HistoryInfo
import com.ehviewer.core.model.BaseGalleryInfo
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

internal data class DesktopDownloadItem(
    val gallery: BaseGalleryInfo,
    val state: Int,
    val finished: Int = 0,
    val total: Int = gallery.pages.coerceAtLeast(0),
    val error: String? = null,
) {
    val gid: Long get() = gallery.gid
}

internal class DesktopDownloadManager(
    private val database: EhDatabase,
    private val downloadRoot: () -> Path,
    maxConcurrent: Int = 2,
    private val downloadGallery: suspend (
        BaseGalleryInfo,
        Path,
        suspend (DesktopDownloadProgress) -> Unit,
    ) -> Unit = { gallery, directory, onProgress ->
        DesktopGalleryDownloader().download(gallery, directory, onProgress)
    },
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
    private val locations: DesktopDownloadLocations = DesktopDownloadLocations.settings(downloadRoot),
    private val deleteDirectory: (Path) -> Unit = { path ->
        fileSystem.deleteRecursively(path, mustExist = false)
    },
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val jobs = mutableMapOf<Long, Job>()
    private val cancellations = mutableMapOf<Long, CompletableDeferred<Unit>>()
    private val mutableItems = MutableStateFlow<List<DesktopDownloadItem>>(emptyList())

    @Volatile
    private var maxConcurrent = maxConcurrent.coerceIn(MIN_CONCURRENT, MAX_CONCURRENT)
    private var restored = false

    val items: StateFlow<List<DesktopDownloadItem>> = mutableItems.asStateFlow()

    suspend fun restore() {
        mutex.withLock {
            if (restored) return
            val loaded = database.downloadsDao().joinList()
            val recovered = loaded.map { info ->
                val directoryName = database.downloadDirnameDao().load(info.gid)?.dirname
                    ?: DesktopDownloadFiles.galleryDirectoryName(info.gid, info.title).also { name ->
                        database.downloadDirnameDao().upsert(DownloadDirname(info.gid, name))
                    }
                locations.remember(info.gid, locations.rootFor(info.gid))
                val finished = runCatching {
                    downloadedPageCount(info.gid, directoryName, info.pages)
                }.getOrDefault(0)
                val state = when {
                    info.pages > 0 && finished == info.pages -> DownloadInfo.STATE_FINISH
                    info.state == DownloadInfo.STATE_WAIT || info.state == DownloadInfo.STATE_DOWNLOAD ->
                        DownloadInfo.STATE_WAIT
                    info.state == DownloadInfo.STATE_FINISH &&
                        info.pages > 0 &&
                        finished < info.pages -> DownloadInfo.STATE_FAILED
                    else -> info.state
                }
                if (state != info.state) database.downloadsDao().upsert(info.downloadInfo.copy(state = state))
                DesktopDownloadItem(
                    gallery = info.galleryInfo,
                    state = state,
                    finished = finished,
                    total = info.pages.coerceAtLeast(0),
                    error = if (state == DownloadInfo.STATE_FAILED && info.state == DownloadInfo.STATE_FINISH) {
                        "Downloaded pages are missing"
                    } else {
                        null
                    },
                )
            }
            mutableItems.value = recovered
            restored = true
            scheduleLocked()
        }
    }

    suspend fun enqueue(gallery: BaseGalleryInfo, label: String? = null) {
        restore()
        while (true) {
            val cancellation = mutex.withLock { cancellations[gallery.gid] }
            if (cancellation != null) {
                cancellation.await()
                continue
            }
            val enqueued = mutex.withLock {
                if (gallery.gid in cancellations) return@withLock false
                val existing = mutableItems.value.firstOrNull { it.gid == gallery.gid }
                if (existing != null) {
                    when (existing.state) {
                        DownloadInfo.STATE_WAIT, DownloadInfo.STATE_DOWNLOAD, DownloadInfo.STATE_FINISH -> return
                        DownloadInfo.STATE_NONE, DownloadInfo.STATE_FAILED -> setStateLocked(gallery.gid, DownloadInfo.STATE_WAIT)
                        else -> return
                    }
                } else {
                    val entity = DesktopFavoritesState.toGalleryEntity(gallery)
                    val dirname = DesktopDownloadFiles.galleryDirectoryName(gallery.gid, gallery.title)
                    locations.remember(gallery.gid, downloadRoot())
                    database.galleryDao().upsert(entity)
                    database.downloadDirnameDao().upsert(DownloadDirname(gallery.gid, dirname))
                    database.downloadsDao().upsert(
                        DownloadEntity(
                            gid = gallery.gid,
                            state = DownloadInfo.STATE_WAIT,
                            label = label,
                        ),
                    )
                    database.historyDao().upsert(HistoryInfo(gallery.gid))
                    mutableItems.value = mutableItems.value + DesktopDownloadItem(
                        gallery = entity,
                        state = DownloadInfo.STATE_WAIT,
                    )
                }
                scheduleLocked()
                true
            }
            if (enqueued) return
        }
    }

    suspend fun resume(gid: Long) {
        restore()
        mutex.withLock {
            val item = mutableItems.value.firstOrNull { it.gid == gid } ?: return
            if (item.state != DownloadInfo.STATE_NONE && item.state != DownloadInfo.STATE_FAILED) return
            setStateLocked(gid, DownloadInfo.STATE_WAIT)
            scheduleLocked()
        }
    }

    suspend fun retry(gid: Long) = resume(gid)

    suspend fun localPageFiles(gid: Long): Map<Int, Path> {
        val dirname = database.downloadDirnameDao().load(gid)?.dirname ?: return emptyMap()
        val directory = directoryFor(gid, dirname)
        return DesktopDownloadFiles.pageFiles(directory, fileSystem).mapNotNull { path ->
            DesktopDownloadFiles.pageNumber(path)?.let { page -> page to path }
        }.toMap()
    }

    suspend fun pause(gid: Long) {
        restore()
        val job = mutex.withLock {
            val item = mutableItems.value.firstOrNull { it.gid == gid } ?: return
            if (item.state != DownloadInfo.STATE_WAIT && item.state != DownloadInfo.STATE_DOWNLOAD) return
            setStateLocked(gid, DownloadInfo.STATE_NONE)
            jobs[gid]
        }
        job?.cancelAndJoin()
        mutex.withLock { scheduleLocked() }
    }

    suspend fun cancel(gid: Long, deleteFiles: Boolean = true) {
        restore()
        val cancellation = CompletableDeferred<Unit>()
        val (job, dirname) = mutex.withLock {
            val item = mutableItems.value.firstOrNull { it.gid == gid } ?: return
            cancellations[gid] = cancellation
            val job = jobs[gid]
            val dirname = database.downloadDirnameDao().load(gid)?.dirname
            setStateLocked(gid, DownloadInfo.STATE_NONE)
            job to dirname
        }
        try {
            job?.cancelAndJoin()
            val cleanupFailure = if (deleteFiles) {
                runCatching {
                    dirname?.let { deleteDirectory(directoryFor(gid, it)) }
                }.exceptionOrNull()
            } else {
                null
            }

            if (cleanupFailure != null) {
                mutex.withLock {
                    setStateLocked(
                        gid,
                        DownloadInfo.STATE_FAILED,
                        cleanupFailure.message ?: cleanupFailure::class.simpleName,
                    )
                }
                return
            }

            if (deleteFiles) {
                database.downloadDirnameDao().deleteByKey(gid)
                locations.forget(gid)
            }
            database.downloadsDao().delete(DownloadEntity(gid = gid))
            mutex.withLock {
                mutableItems.value = mutableItems.value.filterNot { it.gid == gid }
            }
        } finally {
            mutex.withLock {
                if (jobs[gid] === job) jobs.remove(gid)
                cancellations.remove(gid)
                cancellation.complete(Unit)
                scheduleLocked()
            }
        }
    }

    fun close() {
        scope.cancel()
    }

    suspend fun updateConcurrency(value: Int) {
        mutex.withLock {
            maxConcurrent = value.coerceIn(MIN_CONCURRENT, MAX_CONCURRENT)
            scheduleLocked()
        }
    }

    private suspend fun runDownload(item: DesktopDownloadItem) {
        val owner = currentCoroutineContext().job
        try {
            val dirname = database.downloadDirnameDao().load(item.gid)?.dirname
                ?: throw IOException("Download directory is not configured")
            val directory = directoryFor(item.gid, dirname)
            downloadGallery(item.gallery, directory) { progress ->
                mutex.withLock {
                    if (jobs[item.gid] === owner && item.gid !in cancellations) {
                        updateItemLocked(item.gid) {
                            copy(
                                finished = progress.finished.coerceAtLeast(0),
                                total = progress.total.coerceAtLeast(0),
                            )
                        }
                    }
                }
            }
            mutex.withLock {
                if (jobs[item.gid] === owner && item.gid !in cancellations) {
                    setStateLocked(item.gid, DownloadInfo.STATE_FINISH)
                    updateItemLocked(item.gid) {
                        copy(
                            finished = if (total > 0) total else finished,
                            error = null,
                        )
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            mutex.withLock {
                if (jobs[item.gid] === owner && item.gid !in cancellations) {
                    setStateLocked(
                        item.gid,
                        DownloadInfo.STATE_FAILED,
                        failure.message ?: failure::class.simpleName,
                    )
                }
            }
        } finally {
            mutex.withLock {
                if (jobs[item.gid] === owner) {
                    jobs.remove(item.gid)
                    scheduleLocked()
                }
            }
        }
    }

    private suspend fun scheduleLocked() {
        val limit = maxConcurrent.coerceAtLeast(1)
        while (jobs.size < limit) {
            val item = mutableItems.value.firstOrNull {
                it.state == DownloadInfo.STATE_WAIT && it.gid !in jobs && it.gid !in cancellations
            } ?: break
            setStateLocked(item.gid, DownloadInfo.STATE_DOWNLOAD)
            val job = scope.launch(Dispatchers.IO, start = kotlinx.coroutines.CoroutineStart.LAZY) {
                runDownload(item.copy(state = DownloadInfo.STATE_DOWNLOAD))
            }
            jobs[item.gid] = job
            job.start()
        }
    }

    private suspend fun setStateLocked(gid: Long, state: Int, error: String? = null) {
        val entity = database.downloadsDao().list().firstOrNull { it.gid == gid } ?: return
        database.downloadsDao().upsert(entity.copy(state = state))
        updateItemLocked(gid) {
            copy(
                state = state,
                error = if (state == DownloadInfo.STATE_FAILED) error ?: this.error else null,
            )
        }
    }

    private fun updateItemLocked(gid: Long, transform: DesktopDownloadItem.() -> DesktopDownloadItem) {
        mutableItems.value = mutableItems.value.map { item -> if (item.gid == gid) item.transform() else item }
    }

    private fun downloadedPageCount(gid: Long, dirname: String, expectedPages: Int): Int {
        val directory = directoryFor(gid, dirname)
        return if (expectedPages > 0) {
            (1..expectedPages).count { page -> DesktopDownloadFiles.isPageDownloaded(directory, page, fileSystem) }
        } else {
            DesktopDownloadFiles.pageFiles(directory, fileSystem).size
        }
    }

    private fun directoryFor(gid: Long, dirname: String): Path {
        if (!DesktopDownloadFiles.isSafeDirectoryName(dirname)) {
            throw IOException("Invalid download directory name")
        }
        val root = locations.rootFor(gid).normalized()
        val directory = (root / dirname).normalized()
        if (directory.parent != root) throw IOException("Download directory escapes its root")
        return directory
    }

    private companion object {
        const val MIN_CONCURRENT = 1
        const val MAX_CONCURRENT = 4
    }
}

internal object DesktopDownloadQueue {
    val manager by lazy {
        DesktopDownloadManager(
            database = DesktopDatabase.eh,
            downloadRoot = {
                DesktopSettings.imageSaveDir.value
                    ?.takeIf(String::isNotBlank)
                    ?.toPath()
                    ?: DesktopImageSaver.defaultSaveDirPath(System.getProperty("user.home")).toPath()
            },
            maxConcurrent = DesktopSettings.downloadConcurrency.value,
        )
    }
}
