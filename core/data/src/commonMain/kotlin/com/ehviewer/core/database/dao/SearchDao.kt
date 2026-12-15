package com.ehviewer.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.ehviewer.core.database.model.Search

@Dao
interface SearchDao {
    @Query("DELETE FROM suggestions")
    suspend fun clear()

    @Query("DELETE FROM suggestions WHERE `query` = :query")
    suspend fun deleteQuery(query: String)

    @Query("SELECT DISTINCT `query` FROM suggestions WHERE `query` LIKE :pattern ESCAPE '\\' ORDER BY date DESC LIMIT :limit")
    suspend fun suggestionsLike(pattern: String, limit: Int): List<String>

    suspend fun rawSuggestions(prefix: String, limit: Int): List<String> = suggestionsLike(escapeLikeLiteral(prefix) + "%", limit)

    @Query("SELECT DISTINCT `query` FROM suggestions ORDER BY date DESC LIMIT :limit")
    suspend fun list(limit: Int): List<String>

    @Insert
    suspend fun insert(search: Search)
}
