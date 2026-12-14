package com.webscare.volumenormalizer.data

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/**
 * One file the user picked from the phone. It is what the Home "Recent" list is built from, and it
 * stays in the database after the app is closed.
 *
 * [rowId] grows with every insert, so the newest file always has the biggest number and no clock
 * is needed to sort. [uri] is unique: picking the same file again moves it to the top.
 */
@Entity(
    tableName = "recent_files",
    indices = [Index(value = ["uri"], unique = true)]
)
data class RecentFileEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val uri: String,
    val displayName: String,
    val durationMs: Long,
    val sizeBytes: Long? = null,
    val mimeType: String? = null
)