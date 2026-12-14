
package com.webscare.volumenormalizer.data

import androidx.compose.runtime.Composable
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
@Database(
    entities = [
        RecentFileEntity::class,
        BatchSavedFileEntity::class
    ],
    version = 2,
    exportSchema = false
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun recentFiles(): RecentFileDao
    abstract fun batchSavedFiles(): BatchSavedFileDao
}

@Suppress("KotlinNoActualForExpect", "EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

internal const val DATABASE_FILE_NAME = "volume_normalizer.db"

internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `batch_saved_files` (
                `rowId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `uri` TEXT NOT NULL,
                `displayName` TEXT NOT NULL,
                `durationMs` INTEGER NOT NULL,
                `sizeBytes` INTEGER,
                `mimeType` TEXT
            )
            """.trimIndent()
        )

        connection.execSQL(
            """
            CREATE UNIQUE INDEX IF NOT EXISTS
            `index_batch_saved_files_uri`
            ON `batch_saved_files` (`uri`)
            """.trimIndent()
        )
    }
}

internal fun buildAppDatabase(
    builder: RoomDatabase.Builder<AppDatabase>
): AppDatabase =
    builder
        .addMigrations(MIGRATION_1_2)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

@Composable
expect fun rememberAppDatabase(): AppDatabase
