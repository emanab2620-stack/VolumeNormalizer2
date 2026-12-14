package com.webscare.volumenormalizer.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** A recent file as the rest of the app sees it (no Room types leave this package). */
data class StoredRecentFile(
    val uri: String,
    val displayName: String,
    val durationMs: Long,
    val sizeBytes: Long? = null,
    val mimeType: String? = null
)

private const val MAX_STORED = 20

class RecentFilesRepository(private val dao: RecentFileDao) {

    /** Newest first. Collect it and the Home list updates by itself. */
    fun observe(limit: Int = MAX_STORED): Flow<List<StoredRecentFile>> =
        dao.observeLatest(limit).map { rows -> rows.map { it.toStored() } }

    /** Called when the user picks a file from the phone. Picking it again moves it to the top. */
    suspend fun remember(file: StoredRecentFile) {
        dao.deleteByUri(file.uri)
        dao.insert(file.toEntity())
        dao.trimTo(MAX_STORED)
    }

    /** For a file that cannot be opened any more (deleted, or access was lost). */
    suspend fun forget(uri: String) = dao.deleteByUri(uri)

    /** "Clear history and cache" in Settings. */
    suspend fun clear() = dao.deleteAll()
}

private fun RecentFileEntity.toStored() = StoredRecentFile(
    uri = uri,
    displayName = displayName,
    durationMs = durationMs,
    sizeBytes = sizeBytes,
    mimeType = mimeType
)

private fun StoredRecentFile.toEntity() = RecentFileEntity(
    uri = uri,
    displayName = displayName,
    durationMs = durationMs,
    sizeBytes = sizeBytes,
    mimeType = mimeType
)