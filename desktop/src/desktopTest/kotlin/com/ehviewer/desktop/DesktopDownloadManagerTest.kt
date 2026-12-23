package com.ehviewer.desktop

import com.ehviewer.core.database.EhDatabase
import com.ehviewer.core.database.model.DownloadDirname
import com.ehviewer.core.database.model.DownloadEntity
import com.ehviewer.core.database.model.DownloadInfo
import com.ehviewer.core.database.model.GalleryEntity
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.file.Files
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

class DesktopDownloadManagerTest {
    @Test
    fun restoresInterruptedRowsAndRequeuesThemAfterRestart() = runBlocking {
        withFixture { database, root ->
            val gallery = gallery(42L)
            val dirname = DesktopDownloadFiles.galleryDirectoryName(gallery.gid, gallery.title)
            val directory = root / dirname
            FileSystem.SYSTEM.createDirectories(directory)
            FileSystem.SYSTEM.write(directory / "00000001.jpg") { write(byteArrayOf(1, 2, 3)) }
            database.galleryDao().upsert(gallery)
            database.downloadDirnameDao().upsert(DownloadDirname(gallery.gid, dirname))
            database.downloadsDao().upsert(DownloadEntity(gallery.gid, state = DownloadInfo.STATE_DOWNLOAD))

            var runnerCalls = 0
            val manager = manager(database, root) { _, _, report ->
                runnerCalls++
                report(DesktopDownloadProgress(finished = 1, total = 1))
            }
            try {
                manager.restore()
                val restored = withTimeout(5_000) {
                    manager.items.first { it.singleOrNull()?.state == DownloadInfo.STATE_FINISH }
                }

                assertEquals(1, runnerCalls)
                assertEquals(1, restored.single().finished)
                assertEquals(DownloadInfo.STATE_FINISH, database.downloadsDao().list().single().state)
            } finally {
                manager.close()
            }
        }
    }

    @Test
    fun restartRecognizesAllCommittedPagesBeforeTryingTheNetwork() = runBlocking {
        withFixture { database, root ->
            val gallery = gallery(46L)
            val dirname = DesktopDownloadFiles.galleryDirectoryName(gallery.gid, gallery.title)
            val directory = root / dirname
            FileSystem.SYSTEM.createDirectories(directory)
            FileSystem.SYSTEM.write(directory / "00000001.jpg") { write(validJpeg()) }
            FileSystem.SYSTEM.write(directory / "00000002.jpg") { write(validJpeg()) }
            database.galleryDao().upsert(gallery)
            database.downloadDirnameDao().upsert(DownloadDirname(gallery.gid, dirname))
            database.downloadsDao().upsert(DownloadEntity(gallery.gid, state = DownloadInfo.STATE_FAILED))

            var runnerCalls = 0
            val manager = manager(database, root) { _, _, _ ->
                runnerCalls++
                error("complete local files should not require the network")
            }
            try {
                manager.restore()
                val item = withTimeout(5_000) {
                    manager.items.first { it.singleOrNull()?.state == DownloadInfo.STATE_FINISH }.single()
                }

                assertEquals(2, item.finished)
                assertEquals(0, runnerCalls)
            } finally {
                manager.close()
            }
        }
    }

    @Test
    fun restartResumesPartialGalleryAndDownloadsOnlyMissingPage() = runBlocking {
        withFixture { database, root ->
            val gallery = gallery(52L)
            val dirname = DesktopDownloadFiles.galleryDirectoryName(gallery.gid, gallery.title)
            val directory = root / dirname
            FileSystem.SYSTEM.createDirectories(directory)
            FileSystem.SYSTEM.write(directory / "00000001.jpg") { write(validJpeg()) }
            database.galleryDao().upsert(gallery)
            database.downloadDirnameDao().upsert(DownloadDirname(gallery.gid, dirname))
            database.downloadsDao().upsert(DownloadEntity(gallery.gid, state = DownloadInfo.STATE_DOWNLOAD))

            val imageRequests = mutableListOf<Int>()
            val downloader = DesktopGalleryDownloader(
                getPage = { url ->
                    if (url.contains("/g/")) {
                        DesktopResponse(
                            200,
                            """
                            <a href="https://e-hentai.org/s/0123456789/52-1/"></a>
                            <a href="https://e-hentai.org/s/0123456789/52-2/"></a>
                            """.trimIndent(),
                        )
                    } else {
                        val page = url.substringAfterLast('-').substringBefore('/')
                        DesktopResponse(200, """<img src="https://img.example/page$page.jpg" style="display:block">""")
                    }
                },
                getImage = { url ->
                    imageRequests += url.substringAfterLast("page").substringBefore('.').toInt()
                    DesktopBytesResponse(200, validJpeg())
                },
            )
            val manager = DesktopDownloadManager(
                database = database,
                downloadRoot = { root },
                downloadGallery = { item, path, report -> downloader.download(item, path, report) },
            )
            try {
                manager.restore()
                val finished = withTimeout(5_000) {
                    manager.items.first { it.singleOrNull()?.state == DownloadInfo.STATE_FINISH }.single()
                }

                assertEquals(2, finished.finished)
                assertEquals(listOf(2), imageRequests)
                assertTrue(DesktopDownloadFiles.isPageDownloaded(directory, 1))
                assertTrue(DesktopDownloadFiles.isPageDownloaded(directory, 2))
            } finally {
                manager.close()
            }
        }
    }

    @Test
    fun duplicateEnqueueDoesNotCreateAnotherRowAndFailedDownloadCanRetry() = runBlocking {
        withFixture { database, root ->
            val firstAttemptStarted = CompletableDeferred<Unit>()
            val failFirstAttempt = CompletableDeferred<Unit>()
            var runnerCalls = 0
            val manager = manager(database, root) { _, _, report ->
                runnerCalls++
                if (runnerCalls == 1) {
                    firstAttemptStarted.complete(Unit)
                    failFirstAttempt.await()
                    error("network unavailable")
                }
                report(DesktopDownloadProgress(finished = 2, total = 2))
            }
            try {
                manager.enqueue(gallery(43L))
                withTimeout(5_000) { firstAttemptStarted.await() }
                manager.enqueue(gallery(43L))
                failFirstAttempt.complete(Unit)
                withTimeout(5_000) {
                    manager.items.first { it.singleOrNull()?.state == DownloadInfo.STATE_FAILED }
                }
                assertEquals(1, database.downloadsDao().list().size)

                manager.retry(43L)
                val finished = withTimeout(5_000) {
                    manager.items.first { it.singleOrNull()?.state == DownloadInfo.STATE_FINISH }
                }
                assertEquals(2, runnerCalls)
                assertEquals(2, finished.single().finished)
            } finally {
                manager.close()
            }
        }
    }

    @Test
    fun ioFailureIsPersistedAndCanBeRetried() = runBlocking {
        withFixture { database, root ->
            var runnerCalls = 0
            val manager = manager(database, root) { _, _, report ->
                runnerCalls++
                if (runnerCalls == 1) throw IOException("No space left on device")
                report(DesktopDownloadProgress(finished = 2, total = 2))
            }
            try {
                manager.enqueue(gallery(49L))
                val failed = withTimeout(5_000) {
                    manager.items.first { it.singleOrNull()?.state == DownloadInfo.STATE_FAILED }
                }.single()

                assertEquals("No space left on device", failed.error)
                assertEquals(DownloadInfo.STATE_FAILED, database.downloadsDao().list().single().state)

                manager.retry(49L)
                val finished = withTimeout(5_000) {
                    manager.items.first { it.singleOrNull()?.state == DownloadInfo.STATE_FINISH }
                }.single()

                assertEquals(2, runnerCalls)
                assertEquals(2, finished.finished)
            } finally {
                manager.close()
            }
        }
    }

    @Test
    fun managerAndGalleryDownloaderPersistACompleteGalleryAndRestoreItOffline() = runBlocking {
        withFixture { database, root ->
            val gallery = gallery(50L)
            val downloader = DesktopGalleryDownloader(
                getPage = { url ->
                    if (url.contains("/g/")) {
                        DesktopResponse(
                            200,
                            """
                            <a href="https://e-hentai.org/s/0123456789/50-1/"></a>
                            <a href="https://e-hentai.org/s/0123456789/50-2/"></a>
                            """.trimIndent(),
                        )
                    } else {
                        val page = url.substringAfterLast('-').substringBefore('/')
                        DesktopResponse(200, """<img src="https://img.example/page$page.jpg" style="display:block">""")
                    }
                },
                getImage = { DesktopBytesResponse(200, validJpeg()) },
            )
            val firstManager = DesktopDownloadManager(
                database = database,
                downloadRoot = { root },
                downloadGallery = { item, directory, report ->
                    downloader.download(item, directory, report)
                },
            )
            try {
                firstManager.enqueue(gallery)
                val finished = withTimeout(5_000) {
                    firstManager.items.first { items ->
                        items.singleOrNull()?.state in setOf(DownloadInfo.STATE_FINISH, DownloadInfo.STATE_FAILED)
                    }.single()
                }

                assertTrue(
                    finished.state == DownloadInfo.STATE_FINISH,
                    "download did not finish: state=${finished.state}, error=${finished.error}",
                )
                assertEquals(2, finished.finished)
                assertEquals(2, DesktopDownloadFiles.pageFiles(root / DesktopDownloadFiles.galleryDirectoryName(50L, gallery.title)).size)
                assertEquals(DownloadInfo.STATE_FINISH, database.downloadsDao().list().single().state)
            } finally {
                firstManager.close()
            }

            val restoredManager = DesktopDownloadManager(
                database = database,
                downloadRoot = { root },
                downloadGallery = { _, _, _ -> error("complete local gallery should not restart") },
            )
            try {
                restoredManager.restore()
                val restored = restoredManager.items.value.single()
                assertEquals(DownloadInfo.STATE_FINISH, restored.state)
                assertEquals(2, restoredManager.localPageFiles(50L).size)
                assertEquals(listOf(1, 2), restoredManager.localPageFiles(50L).keys.sorted())
            } finally {
                restoredManager.close()
            }
        }
    }

    @Test
    fun activeDownloadLimitIsRespectedAndPausedQueueCanResume() = runBlocking {
        withFixture { database, root ->
            val firstStarted = CompletableDeferred<Unit>()
            val firstCancelled = CompletableDeferred<Unit>()
            val secondStarted = CompletableDeferred<Unit>()
            val releaseSecond = CompletableDeferred<Unit>()
            var active = 0
            var maxActive = 0
            var firstRuns = 0
            val manager = manager(database, root, maxConcurrent = 1) { gallery, _, report ->
                active++
                maxActive = maxOf(maxActive, active)
                try {
                    if (gallery.gid == 44L) {
                        firstRuns++
                        if (firstRuns == 1) {
                            firstStarted.complete(Unit)
                            try {
                                awaitCancellation()
                            } finally {
                                firstCancelled.complete(Unit)
                            }
                        }
                        report(DesktopDownloadProgress(finished = 1, total = 1))
                    } else {
                        secondStarted.complete(Unit)
                        releaseSecond.await()
                        report(DesktopDownloadProgress(finished = 1, total = 1))
                    }
                } finally {
                    active--
                }
            }
            try {
                manager.enqueue(gallery(44L))
                manager.enqueue(gallery(45L))
                withTimeout(5_000) { firstStarted.await() }
                assertEquals(DownloadInfo.STATE_WAIT, manager.items.value.single { it.gid == 45L }.state)

                manager.pause(44L)
                withTimeout(5_000) { firstCancelled.await() }
                assertEquals(DownloadInfo.STATE_NONE, manager.items.value.single { it.gid == 44L }.state)
                assertEquals(DownloadInfo.STATE_NONE, database.downloadsDao().list().single { it.gid == 44L }.state)

                withTimeout(5_000) { secondStarted.await() }
                manager.resume(44L)
                assertEquals(DownloadInfo.STATE_WAIT, manager.items.value.single { it.gid == 44L }.state)
                releaseSecond.complete(Unit)
                withTimeout(5_000) {
                    manager.items.first { items -> items.all { it.state == DownloadInfo.STATE_FINISH } }
                }

                assertEquals(2, firstRuns)
                assertEquals(1, maxActive)
            } finally {
                releaseSecond.complete(Unit)
                manager.close()
            }
        }
    }

    @Test
    fun cancelBlocksSameGalleryReenqueueUntilOldWorkerHasStopped() = runBlocking {
        withFixture { database, root ->
            val firstStarted = CompletableDeferred<Unit>()
            val firstWorkerCleanup = CompletableDeferred<Unit>()
            var runnerCalls = 0
            val manager = manager(database, root) { gallery, directory, report ->
                runnerCalls++
                if (runnerCalls == 1) {
                    FileSystem.SYSTEM.createDirectories(directory)
                    FileSystem.SYSTEM.write(directory / ".00000001.jpg.123e4567-e89b-12d3-a456-426614174000.tmp") {
                        write(byteArrayOf(1))
                    }
                    firstStarted.complete(Unit)
                    try {
                        awaitCancellation()
                    } finally {
                        withContext(NonCancellable) { firstWorkerCleanup.await() }
                    }
                } else {
                    report(DesktopDownloadProgress(finished = 2, total = 2))
                }
            }
            try {
                manager.enqueue(gallery(47L))
                withTimeout(5_000) { firstStarted.await() }

                val cancel = async { manager.cancel(47L) }
                withTimeout(5_000) {
                    while (database.downloadsDao().list().singleOrNull()?.state != DownloadInfo.STATE_NONE) delay(10)
                }
                val reenqueue = async(start = CoroutineStart.UNDISPATCHED) { manager.enqueue(gallery(47L)) }
                assertFalse(reenqueue.isCompleted)

                firstWorkerCleanup.complete(Unit)
                cancel.await()
                reenqueue.await()
                withTimeout(5_000) {
                    manager.items.first { it.singleOrNull()?.state == DownloadInfo.STATE_FINISH }
                }

                assertEquals(2, runnerCalls)
                assertFalse(
                    FileSystem.SYSTEM.exists(
                        root / DesktopDownloadFiles.galleryDirectoryName(gallery(47L).gid, gallery(47L).title),
                    ),
                )
            } finally {
                firstWorkerCleanup.complete(Unit)
                manager.close()
            }
        }
    }

    @Test
    fun galleryKeepsItsOriginalDownloadRootAfterTheSettingChanges() = runBlocking {
        withFixture { database, initialRoot ->
            val changedRoot = (initialRoot.parent!! / "other-downloads")
            var currentRoot = initialRoot
            var persistedRoots = ""
            val locations = DesktopDownloadLocations(
                load = { persistedRoots },
                save = { persistedRoots = it },
                fallbackRoot = { currentRoot },
            )
            val gallery = gallery(48L)
            val dirname = DesktopDownloadFiles.galleryDirectoryName(gallery.gid, gallery.title)
            val firstManager = DesktopDownloadManager(
                database = database,
                downloadRoot = { currentRoot },
                locations = locations,
                downloadGallery = { _, directory, report ->
                    FileSystem.SYSTEM.createDirectories(directory)
                    FileSystem.SYSTEM.write(directory / "00000001.jpg") { write(validJpeg()) }
                    FileSystem.SYSTEM.write(directory / "00000002.jpg") { write(validJpeg()) }
                    report(DesktopDownloadProgress(finished = 2, total = 2))
                },
            )
            try {
                firstManager.enqueue(gallery)
                withTimeout(5_000) {
                    firstManager.items.first { it.singleOrNull()?.state == DownloadInfo.STATE_FINISH }
                }
            } finally {
                firstManager.close()
            }

            currentRoot = changedRoot
            val restoredManager = DesktopDownloadManager(
                database = database,
                downloadRoot = { currentRoot },
                locations = locations,
                downloadGallery = { _, _, _ -> error("finished local gallery should not restart") },
            )
            try {
                restoredManager.restore()
                assertEquals(
                    initialRoot / dirname / "00000001.jpg",
                    restoredManager.localPageFiles(gallery.gid)[1],
                )
            } finally {
                restoredManager.close()
            }
        }
    }

    @Test
    fun cancelWithoutDeletingFilesKeepsTheDirectoryIndexForOfflineReuse() = runBlocking {
        withFixture { database, root ->
            val gallery = gallery(49L)
            val dirname = DesktopDownloadFiles.galleryDirectoryName(gallery.gid, gallery.title)
            val manager = manager(database, root) { _, directory, report ->
                FileSystem.SYSTEM.createDirectories(directory)
                FileSystem.SYSTEM.write(directory / "00000001.jpg") { write(validJpeg()) }
                report(DesktopDownloadProgress(finished = 1, total = 1))
            }
            try {
                manager.enqueue(gallery)
                withTimeout(5_000) {
                    manager.items.first { it.singleOrNull()?.state == DownloadInfo.STATE_FINISH }
                }

                manager.cancel(gallery.gid, deleteFiles = false)

                assertTrue(FileSystem.SYSTEM.exists(root / dirname / "00000001.jpg"))
                assertEquals(dirname, database.downloadDirnameDao().load(gallery.gid)?.dirname)
                assertEquals(1, manager.localPageFiles(gallery.gid).size)
            } finally {
                manager.close()
            }
        }
    }

    @Test
    fun unsafePersistedDirectoryNameFailsWithoutEscapingDownloadRoot() = runBlocking {
        withFixture { database, root ->
            val gallery = gallery(53L)
            val outside = root.parent!! / "outside"
            database.galleryDao().upsert(gallery)
            database.downloadDirnameDao().upsert(DownloadDirname(gallery.gid, "../outside"))
            database.downloadsDao().upsert(DownloadEntity(gallery.gid, state = DownloadInfo.STATE_WAIT))
            val manager = manager(database, root) { _, _, _ ->
                error("unsafe directory should fail before downloader entry")
            }
            try {
                manager.restore()
                val failed = withTimeout(5_000) {
                    manager.items.first { it.singleOrNull()?.state == DownloadInfo.STATE_FAILED }.single()
                }

                assertTrue(failed.error.orEmpty().contains("Invalid download directory name"))
                assertFalse(FileSystem.SYSTEM.exists(outside))
            } finally {
                manager.close()
            }
        }
    }

    @Test
    fun failedFileCleanupKeepsTheDownloadRetryableAndItsDirectoryIndexed() = runBlocking {
        withFixture { database, root ->
            val gallery = gallery(51L)
            val dirname = DesktopDownloadFiles.galleryDirectoryName(gallery.gid, gallery.title)
            var deleteAttempts = 0
            val manager = DesktopDownloadManager(
                database = database,
                downloadRoot = { root },
                downloadGallery = { _, directory, report ->
                    FileSystem.SYSTEM.createDirectories(directory)
                    FileSystem.SYSTEM.write(directory / "00000001.jpg") { write(validJpeg()) }
                    report(DesktopDownloadProgress(finished = 1, total = 2))
                },
                deleteDirectory = {
                    deleteAttempts++
                    throw IOException("Access denied")
                },
            )
            try {
                manager.enqueue(gallery)
                withTimeout(5_000) {
                    manager.items.first { it.singleOrNull()?.state == DownloadInfo.STATE_FINISH }
                }

                manager.cancel(gallery.gid)

                val failed = manager.items.value.single()
                assertEquals(DownloadInfo.STATE_FAILED, failed.state)
                assertTrue(failed.error.orEmpty().contains("Access denied"))
                assertEquals(DownloadInfo.STATE_FAILED, database.downloadsDao().list().single().state)
                assertEquals(dirname, database.downloadDirnameDao().load(gallery.gid)?.dirname)
                assertEquals(1, manager.localPageFiles(gallery.gid).size)
                assertEquals(1, deleteAttempts)
            } finally {
                manager.close()
            }
        }
    }

    private fun manager(
        database: EhDatabase,
        root: Path,
        maxConcurrent: Int = 2,
        runner: suspend (com.ehviewer.core.model.BaseGalleryInfo, Path, suspend (DesktopDownloadProgress) -> Unit) -> Unit,
    ) = DesktopDownloadManager(
        database = database,
        downloadRoot = { root },
        maxConcurrent = maxConcurrent,
        downloadGallery = runner,
    )

    private fun gallery(gid: Long) = GalleryEntity(
        gid = gid,
        token = "token$gid",
        title = "download $gid",
        titleJpn = null,
        thumbKey = null,
        category = 0,
        posted = null,
        uploader = null,
        rating = 0f,
        simpleTags = null,
        pages = 2,
        simpleLanguage = null,
        favoriteSlot = 0,
    )

    private fun validJpeg(): ByteArray = ByteArrayOutputStream().use { output ->
        check(ImageIO.write(BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "jpeg", output))
        output.toByteArray()
    }

    private suspend fun withFixture(block: suspend (EhDatabase, Path) -> Unit) {
        val dir = Files.createTempDirectory("eh_download_manager")
        val dbPath = dir.resolve("eh.db").toString()
        val database = com.ehviewer.core.database.roomDb<EhDatabase>(dbPath)
        val root = dir.resolve("downloads").toAbsolutePath().toString().toPath()
        try {
            block(database, root)
        } finally {
            runCatching { database.close() }
            runCatching { dir.toFile().deleteRecursively() }
        }
    }
}
