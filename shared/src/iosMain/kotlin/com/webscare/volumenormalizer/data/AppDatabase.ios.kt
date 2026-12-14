package com.webscare.volumenormalizer.data



import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.room3.Room
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

private var cached: AppDatabase? = null

@Composable
actual fun rememberAppDatabase(): AppDatabase = remember {
    cached ?: buildAppDatabase(
        Room.databaseBuilder<AppDatabase>(name = databaseFilePath())
    ).also { cached = it }
}

private fun databaseFilePath(): String {
    val folder = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
        .firstOrNull() as? String ?: ""
    return "$folder/$DATABASE_FILE_NAME"
}