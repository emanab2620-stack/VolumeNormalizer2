package com.webscare.volumenormalizer.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentFileDao {

    /** Newest first. The Flow sends a new list every time the table changes. */
    @Query("SELECT * FROM recent_files ORDER BY rowId DESC LIMIT :limit")
    fun observeLatest(limit: Int): Flow<List<RecentFileEntity>>

    @Insert
    suspend fun insert(file: RecentFileEntity): Long

    @Query("DELETE FROM recent_files WHERE uri = :uri")
    suspend fun deleteByUri(uri: String)

    @Query("DELETE FROM recent_files")
    suspend fun deleteAll()

    /** Keeps only the newest [keep] rows so the table never grows without limit. */
    @Query(
        "DELETE FROM recent_files WHERE rowId NOT IN " +
                "(SELECT rowId FROM recent_files ORDER BY rowId DESC LIMIT :keep)"
    )
    suspend fun trimTo(keep: Int)
}