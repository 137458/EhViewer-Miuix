package com.ehviewer.core.database

import com.ehviewer.core.database.model.DownloadLabel
import com.ehviewer.core.database.model.Search
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okio.FileSystem

// 搜索建议与下载标签按用户输入的字面前缀/子串匹配，% _ \\ 不能被 SQLite LIKE 当成通配符或转义符。
class LikeQueryEscapingTest {
    @Test
    fun searchSuggestionsTreatWildcardsAndBackslashLiterally() {
        val path = (FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "ehviewer_like_suggestions_${System.nanoTime()}.db").toString()
        val db = roomDb<SearchDatabase>(path)
        try {
            runBlocking {
                withTimeout(10_000) {
                    val dao = db.searchDao()
                    listOf(
                        "100% cotton" to 500L,
                        "1000 pages" to 400L,
                        "100_off" to 300L,
                        "100Xoff" to 250L,
                        "C:\\Comics" to 200L,
                        "C:xComics" to 150L,
                        "plain" to 100L,
                    ).forEach { (query, date) -> dao.insert(Search(date = date, query = query)) }
                    dao.insert(Search(date = 900L, query = "100% cotton"))

                    assertEquals(listOf("100% cotton"), dao.rawSuggestions("100%", 10))
                    assertEquals(listOf("100_off"), dao.rawSuggestions("100_", 10))
                    assertEquals(listOf("C:\\Comics"), dao.rawSuggestions("C:\\", 10))
                    // 常规前缀仍按时间倒序返回，并遵守 limit
                    assertEquals(listOf("100% cotton", "1000 pages", "100_off", "100Xoff"), dao.rawSuggestions("100", 10))
                    assertEquals(listOf("100% cotton", "1000 pages"), dao.rawSuggestions("100", 2))
                    assertEquals(listOf("plain"), dao.rawSuggestions("plain", 10))
                }
            }
        } finally {
            runCatching { db.close() }
            runCatching { File(path).delete() }
        }
    }

    @Test
    fun downloadLabelSearchTreatsWildcardsAndBackslashLiterally() {
        val path = (FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "ehviewer_like_labels_${System.nanoTime()}.db").toString()
        val db = roomDb<EhDatabase>(path)
        try {
            runBlocking {
                withTimeout(10_000) {
                    val dao = db.downloadLabelDao()
                    listOf("100% done", "1000 done", "100_off", "100Xoff", "C:\\Comics", "C:xComics", "plain")
                        .forEachIndexed { index, label -> dao.insert(DownloadLabel(label = label, position = index)) }

                    assertEquals(listOf("100% done"), dao.search("%", 10))
                    assertEquals(listOf("100_off"), dao.search("_", 10))
                    assertEquals(listOf("C:\\Comics"), dao.search("\\", 10))
                    // 常规子串仍按位置返回，并遵守 limit
                    assertEquals(listOf("100% done", "1000 done", "100_off", "100Xoff"), dao.search("100", 10))
                    assertEquals(listOf("100% done", "1000 done"), dao.search("100", 2))
                    assertEquals(listOf("plain"), dao.search("lain", 10))
                }
            }
        } finally {
            runCatching { db.close() }
            runCatching { File(path).delete() }
        }
    }
}
