package com.webscare.volumenormalizer.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.room3.Room

private var cached: AppDatabase? = null

@Composable
actual fun rememberAppDatabase(): AppDatabase {
    val appContext = LocalContext.current.applicationContext
    return remember(appContext) {
        cached ?: buildAppDatabase(
            Room.databaseBuilder<AppDatabase>(
                context = appContext,
                name = appContext.getDatabasePath(DATABASE_FILE_NAME).absolutePath
            )
        ).also { cached = it }
    }
}