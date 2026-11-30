package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ExtensionDao {
    @Query("SELECT * FROM extensions ORDER BY isBuiltIn DESC, createdAt ASC")
    fun observeAll(): Flow<List<BrowserExtensionEntity>>

    @Query("SELECT COUNT(*) FROM extensions")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(extension: BrowserExtensionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(extensions: List<BrowserExtensionEntity>)

    @Query("UPDATE extensions SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("DELETE FROM extensions WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustom(id: String)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT COUNT(*) FROM bookmarks")
    suspend fun count(): Int

    @Query("SELECT * FROM bookmarks WHERE url = :url LIMIT 1")
    suspend fun findByUrl(url: String): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(bookmarks: List<BookmarkEntity>)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM bookmarks WHERE url = :url")
    suspend fun deleteByUrl(url: String)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY visitedAt DESC LIMIT 120")
    fun observeRecent(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntity)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history")
    suspend fun clearAll()
}

@Dao
interface NetworkLogDao {
    @Query("SELECT * FROM network_logs ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 400): Flow<List<NetworkLogEntity>>

    @Query(
        """
        SELECT * FROM network_logs
        WHERE (:query = '' OR url LIKE '%' || :query || '%' OR host LIKE '%' || :query || '%' OR method LIKE '%' || :query || '%' OR CAST(statusCode AS TEXT) LIKE '%' || :query || '%')
        ORDER BY timestamp DESC
        LIMIT :limit
        """
    )
    fun observeFiltered(query: String, limit: Int = 400): Flow<List<NetworkLogEntity>>

    @Query("SELECT * FROM network_logs WHERE tabId = :tabId ORDER BY timestamp DESC LIMIT :limit")
    fun observeByTab(tabId: String, limit: Int = 400): Flow<List<NetworkLogEntity>>

    @Query("SELECT COUNT(*) FROM network_logs")
    suspend fun count(): Int

    @Query("SELECT * FROM network_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): NetworkLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: NetworkLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<NetworkLogEntity>)

    @Query(
        """
        DELETE FROM network_logs
        WHERE id NOT IN (
            SELECT id FROM network_logs ORDER BY timestamp DESC LIMIT :maxRows
        )
        """
    )
    suspend fun trimToLatest(maxRows: Int = 500)

    @Query("DELETE FROM network_logs WHERE tabId = :tabId")
    suspend fun deleteByTab(tabId: String)

    @Query("DELETE FROM network_logs")
    suspend fun clearAll()
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC LIMIT 100")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DownloadEntity): Long

    @Query("UPDATE downloads SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads")
    suspend fun clearAll()
}

@Dao
interface SitePermissionDao {
    @Query("SELECT * FROM site_permissions ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<SitePermissionEntity>>

    @Query("SELECT * FROM site_permissions WHERE host = :host LIMIT 1")
    suspend fun getByHost(host: String): SitePermissionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(permission: SitePermissionEntity)

    @Query("DELETE FROM site_permissions WHERE host = :host")
    suspend fun deleteByHost(host: String)

    @Query("DELETE FROM site_permissions")
    suspend fun clearAll()
}

@Dao
interface SavedSessionDao {
    @Query("SELECT * FROM saved_sessions ORDER BY savedAt DESC LIMIT 30")
    fun observeAll(): Flow<List<SavedSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: SavedSessionEntity): Long

    @Query("DELETE FROM saved_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)
}
