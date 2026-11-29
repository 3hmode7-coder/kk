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
        NetworkLogEntity::class,
        DownloadEntity::class,
        SitePermissionEntity::class,
        SavedSessionEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class VulpisDatabase : RoomDatabase() {
    abstract fun extensionDao(): ExtensionDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao
    abstract fun networkLogDao(): NetworkLogDao
    abstract fun downloadDao(): DownloadDao
    abstract fun sitePermissionDao(): SitePermissionDao
    abstract fun savedSessionDao(): SavedSessionDao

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

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `downloads` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `downloadManagerId` INTEGER NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `url` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_downloads_createdAt` ON `downloads` (`createdAt`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `site_permissions` (
                        `host` TEXT NOT NULL,
                        `allowJavaScript` INTEGER NOT NULL,
                        `allowCookies` INTEGER NOT NULL,
                        `allowMedia` INTEGER NOT NULL,
                        `allowLocation` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`host`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saved_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `tabCount` INTEGER NOT NULL,
                        `tabsJson` TEXT NOT NULL,
                        `activeIndex` INTEGER NOT NULL,
                        `savedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_saved_sessions_savedAt` ON `saved_sessions` (`savedAt`)")
            }
        }

        fun getInstance(context: Context): VulpisDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VulpisDatabase::class.java,
                    "vulpis_dev_browser.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
