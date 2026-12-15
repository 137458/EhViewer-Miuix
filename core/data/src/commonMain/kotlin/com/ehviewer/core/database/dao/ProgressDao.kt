package com.ehviewer.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ehviewer.core.database.model.ProgressInfo
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {
    @Query("SELECT IFNULL(PAGE, 0) FROM PROGRESS WHERE GID = :gid")
    suspend fun getPage(gid: Long): Int

    @Query("SELECT IFNULL(PAGE, 0) FROM PROGRESS WHERE GID = :gid")
    fun getPageFlow(gid: Long): Flow<Int>

    @Query("SELECT * FROM PROGRESS")
    suspend fun list(): List<ProgressInfo>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOrIgnore(progress: List<ProgressInfo>)

    suspend fun upsert(progress: ProgressInfo) = upsertIfGalleryExists(progress.gid, progress.page)

    @Query(
        """
        INSERT OR REPLACE INTO PROGRESS (GID, PAGE)
        SELECT :gid, :page
        WHERE EXISTS (SELECT 1 FROM GALLERIES WHERE GID = :gid)
        """,
    )
    suspend fun upsertIfGalleryExists(gid: Long, page: Int)

    @Query("DELETE FROM PROGRESS")
    suspend fun deleteAll()
}
