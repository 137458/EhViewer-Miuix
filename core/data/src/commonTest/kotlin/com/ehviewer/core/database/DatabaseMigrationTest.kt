package com.ehviewer.core.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlin.test.Test
import kotlin.test.assertEquals

class DatabaseMigrationTest {
    @Test
    fun schema17to18DropsGalleriesWithoutToken() = withConnection { connection ->
        connection.execSQL(
            "CREATE TABLE GALLERIES (GID INTEGER NOT NULL, TOKEN TEXT, TITLE TEXT, TITLE_JPN TEXT, " +
                "THUMB TEXT, CATEGORY INTEGER NOT NULL, POSTED TEXT, UPLOADER TEXT, RATING REAL NOT NULL, " +
                "SIMPLE_LANGUAGE TEXT, FAVORITE_SLOT INTEGER NOT NULL, PRIMARY KEY(GID))",
        )
        connection.execSQL(
            "INSERT INTO GALLERIES (GID, TOKEN, TITLE, CATEGORY, RATING, FAVORITE_SLOT) " +
                "VALUES (2, NULL, 'Incomplete', 0, 0, -1), (3, 'token3', 'Complete', 0, 4.5, -1)",
        )

        Schema17to18().migrate(connection)

        assertEquals(1L, connection.count("SELECT COUNT(*) FROM GALLERIES"))
        assertEquals("Complete", connection.text("SELECT TITLE FROM GALLERIES WHERE GID = 3"))
    }

    @Test
    fun schema23to24RebuildsGalleryFtsIndex() = withConnection { connection ->
        connection.execSQL("CREATE TABLE GALLERIES (GID INTEGER PRIMARY KEY, TITLE TEXT NOT NULL)")
        connection.execSQL("INSERT INTO GALLERIES (GID, TITLE) VALUES (1, 'Alpha Needle')")
        connection.execSQL("CREATE VIRTUAL TABLE GALLERIES_FTS USING fts4(TITLE, content='GALLERIES')")
        assertEquals(0L, connection.count("SELECT COUNT(*) FROM GALLERIES_FTS WHERE GALLERIES_FTS MATCH 'needle'"))

        Schema23to24().onPostMigrate(connection)

        assertEquals(1L, connection.count("SELECT COUNT(*) FROM GALLERIES_FTS WHERE GALLERIES_FTS MATCH 'needle'"))
    }
}

private fun <T> withConnection(block: (SQLiteConnection) -> T): T {
    val connection = BundledSQLiteDriver().open(":memory:")
    return try {
        block(connection)
    } finally {
        connection.close()
    }
}

private fun SQLiteConnection.count(sql: String): Long = prepare(sql).use { statement ->
    check(statement.step()) { "no row returned: $sql" }
    statement.getLong(0)
}

private fun SQLiteConnection.text(sql: String): String = prepare(sql).use { statement ->
    check(statement.step()) { "no row returned: $sql" }
    statement.getText(0)
}
