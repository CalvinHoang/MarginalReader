package com.marginalreader.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface ConversationCacheDao {

    @Query("SELECT * FROM cached_conversations ORDER BY position ASC")
    suspend fun getEpisodes(): List<CachedConversationEntity>

    @Query("SELECT * FROM cached_conversations WHERE url = :url")
    suspend fun getEpisode(url: String): CachedConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(episodes: List<CachedConversationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(episode: CachedConversationEntity)

    @Query("DELETE FROM cached_conversations")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceEpisodes(episodes: List<CachedConversationEntity>) {
        clearAll()
        if (episodes.isNotEmpty()) insertAll(episodes)
    }
}
