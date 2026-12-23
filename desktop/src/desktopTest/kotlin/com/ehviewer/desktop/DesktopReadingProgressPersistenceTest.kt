package com.ehviewer.desktop

import com.ehviewer.core.database.model.GalleryEntity
import com.ehviewer.core.database.model.ProgressInfo
import com.ehviewer.core.database.roomDb
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking

class DesktopReadingProgressPersistenceTest {
    @Test
    fun sharedProgressSurvivesDatabaseReopen() = runBlocking {
        val directory = Files.createTempDirectory("eh_reader_progress")
        val databasePath = directory.resolve("eh.db").toString()
        try {
            val firstDatabase = roomDb<com.ehviewer.core.database.EhDatabase>(databasePath)
            firstDatabase.galleryDao().upsert(
                GalleryEntity(
                    gid = 901L,
                    token = "token",
                    title = "progress test",
                    titleJpn = null,
                    thumbKey = null,
                    category = 0,
                    posted = null,
                    uploader = null,
                    rating = 0f,
                    simpleTags = null,
                    pages = 12,
                    simpleLanguage = null,
                    favoriteSlot = 0,
                ),
            )
            firstDatabase.progressDao().upsert(ProgressInfo(gid = 901L, page = 7))
            firstDatabase.close()

            val reopenedDatabase = roomDb<com.ehviewer.core.database.EhDatabase>(databasePath)
            try {
                assertEquals(7, reopenedDatabase.progressDao().getPage(901L))
            } finally {
                reopenedDatabase.close()
            }
        } finally {
            directory.toFile().deleteRecursively()
        }
    }
}
