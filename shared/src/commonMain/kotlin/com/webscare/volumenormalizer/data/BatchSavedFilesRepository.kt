package com.webscare.volumenormalizer.data




import kotlinx.coroutines.flow.Flow

class BatchSavedFilesRepository(
    private val dao: BatchSavedFileDao
) {
    fun observe(): Flow<List<BatchSavedFileEntity>> =
        dao.observeAll()

    suspend fun remember(file: BatchSavedFileEntity) {
        dao.insert(file)
    }

    suspend fun rename(
        oldUri: String,
        newUri: String,
        newName: String
    ) {
        dao.rename(oldUri, newUri, newName)
    }

    suspend fun forget(uri: String) {
        dao.deleteByUri(uri)
    }

    suspend fun clear() {
        dao.deleteAll()
    }
}
