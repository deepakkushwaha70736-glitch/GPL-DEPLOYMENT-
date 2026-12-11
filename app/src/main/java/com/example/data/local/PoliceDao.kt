package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PoliceDao {
    // --- Bookmarks ---
    @Query("SELECT * FROM bookmarks ORDER BY timestamp DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE recordKey = :key)")
    fun isBookmarkedFlow(key: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE recordKey = :key)")
    suspend fun isBookmarked(key: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE recordKey = :key")
    suspend fun deleteBookmark(key: String)

    @Query("UPDATE bookmarks SET note = :note WHERE recordKey = :key")
    suspend fun updateNote(key: String, note: String)

    // --- Recent Searches ---
    @Query("SELECT * FROM recent_searches ORDER BY timestamp DESC LIMIT 8")
    fun getRecentSearches(): Flow<List<RecentSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearch(search: RecentSearchEntity)

    @Query("DELETE FROM recent_searches WHERE query = :query AND mode = :mode")
    suspend fun deleteRecentSearch(query: String, mode: String)

    @Query("DELETE FROM recent_searches")
    suspend fun clearRecentSearches()

    // --- User Accounts (Login & Roles) ---
    @Query("SELECT * FROM user_accounts ORDER BY CASE WHEN role = 'ADMIN' THEN 0 ELSE 1 END, displayName ASC")
    fun getAllUsers(): Flow<List<UserAccountEntity>>

    @Query("SELECT * FROM user_accounts WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): UserAccountEntity?

    @Query("SELECT COUNT(*) FROM user_accounts")
    suspend fun getUserCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserAccountEntity)

    @Query("DELETE FROM user_accounts WHERE username = :username")
    suspend fun deleteUser(username: String)

    // --- GPL Overrides (Admin Edits & Custom Stations) ---
    @Query("SELECT * FROM gpl_overrides ORDER BY updatedAt DESC")
    fun getAllGplOverrides(): Flow<List<GplOverrideEntity>>

    @Query("SELECT * FROM gpl_overrides")
    suspend fun getAllGplOverridesOnce(): List<GplOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGplOverride(override: GplOverrideEntity)

    @Query("DELETE FROM gpl_overrides WHERE recordId = :recordId")
    suspend fun deleteGplOverride(recordId: String)

    // --- Set Transfer Audit History ---
    @Query("SELECT * FROM set_transfers ORDER BY timestamp DESC")
    fun getAllTransfers(): Flow<List<SetTransferEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransfer(transfer: SetTransferEntity)

    @Transaction
    suspend fun performAtomicSetTransfer(
        updatedSource: GplOverrideEntity,
        updatedDestination: GplOverrideEntity,
        transferRecord: SetTransferEntity
    ) {
        upsertGplOverride(updatedSource)
        upsertGplOverride(updatedDestination)
        insertTransfer(transferRecord)
    }
}
