package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BrowserExtensionEntity::class,
        BookmarkEntity::class,
        HistoryEntity::class,
        NetworkLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class VulpisDatabase : RoomDatabase() {
    abstract fun extensionDao(): ExtensionDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao
    abstract fun networkLogDao(): NetworkLogDao

    companion object {
        @Volatile
        private var instance: VulpisDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `network_logs` (
                        `id` TEXT NOT NULL,
                        `tabId` TEXT NOT NULL,
                        `url` TEXT NOT NULL,
                        `host` TEXT NOT NULL,
                        `path` TEXT NOT NULL,
                        `method` TEXT NOT NULL,
                        `resourceType` TEXT NOT NULL,
                        `statusCode` INTEGER,
                        `statusText` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `durationMs` INTEGER,
                        `sizeBytes` INTEGER,
                        `timestamp` INTEGER NOT NULL,
                        `isHttps` INTEGER NOT NULL,
                        `isBlocked` INTEGER NOT NULL,
                        `blockedByRule` TEXT NOT NULL,
                        `requestHeadersJson` TEXT NOT NULL,
                        `responseHeadersJson` TEXT NOT NULL,
                        `requestBodyPreview` TEXT NOT NULL,
                        `responseBodyPreview` TEXT NOT NULL,
                        `protocol` TEXT NOT NULL,
                        `tlsVersion` TEXT NOT NULL,
                        `cipherSuite` TEXT NOT NULL,
                        `redirectCount` INTEGER NOT NULL,
                        `captureSource` TEXT NOT NULL,
                        `isProbed` INTEGER NOT NULL,
                        `probeError` TEXT,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_network_logs_tabId` ON `network_logs` (`tabId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_network_logs_timestamp` ON `network_logs` (`timestamp`)")
            }
        }

        fun getInstance(context: Context): VulpisDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VulpisDatabase::class.java,
                    "vulpis_dev_browser.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
