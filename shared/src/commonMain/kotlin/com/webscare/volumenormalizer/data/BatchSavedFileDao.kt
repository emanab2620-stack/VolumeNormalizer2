package com.webscare.volumenormalizer.data



import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BatchSavedFileDao {

    @Query("SELECT * FROM batch_saved_files ORDER BY rowId ASC")
    fun observeAll(): Flow<List<BatchSavedFileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(file: BatchSavedFileEntity)

    @Query("UPDATE batch_saved_files SET uri = :newUri, displayName = :newName WHERE uri = :oldUri")
    suspend fun rename(oldUri: String, newUri: String, newName: String)

    @Query("DELETE FROM batch_saved_files WHERE uri = :uri")
    suspend fun deleteByUri(uri: String)

    @Query("DELETE FROM batch_saved_files")
    suspend fun deleteAll()
}