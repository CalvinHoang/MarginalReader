package com.marginalreader.app.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Tracks read/unread status and last scroll position per canonical article or episode URL. */
@Entity(tableName = "reading_state")
data class ReadingStateEntity(
    @PrimaryKey val canonicalUrl: String,
    val isRead: Boolean,
    val lastOpenedEpochMs: Long,
    val scrollIndex: Int,
    val scrollOffsetPx: Int,
)

@Dao
interface ReadingStateDao {

    @Query("SELECT canonicalUrl FROM reading_state WHERE isRead = 1")
    fun observeReadUrls(): Flow<List<String>>

    @Query("SELECT * FROM reading_state WHERE canonicalUrl = :canonicalUrl")
    suspend fun get(canonicalUrl: String): ReadingStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ReadingStateEntity)

    @Query("DELETE FROM reading_state")
    suspend fun clearAll()
}
