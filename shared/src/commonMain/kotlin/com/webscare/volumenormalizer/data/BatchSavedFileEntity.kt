package com.webscare.volumenormalizer.data



import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "batch_saved_files",
    indices = [Index(value = ["uri"], unique = true)]
)
data class BatchSavedFileEntity(
    @PrimaryKey(autoGenerate = true)
    val rowId: Long = 0,
    val uri: String,
    val displayName: String,
    val durationMs: Long,
    val sizeBytes: Long? = null,
    val mimeType: String? = null
)