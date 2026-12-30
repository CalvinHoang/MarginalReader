package com.marginalreader.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface FeedCacheDao {

    @Query("SELECT * FROM cached_feed_posts ORDER BY position ASC")
    suspend fun getRecentPosts(): List<CachedFeedPostEntity>

    @Query("SELECT * FROM cached_feed_posts WHERE link = :link")
    suspend fun getPost(link: String): CachedFeedPostEntity?

    @Query("SELECT MAX(cachedAtEpochMs) FROM cached_feed_posts")
    suspend fun lastCachedAt(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(posts: List<CachedFeedPostEntity>)

    @Query("DELETE FROM cached_feed_posts")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceRecentPosts(posts: List<CachedFeedPostEntity>) {
        clearAll()
        if (posts.isNotEmpty()) insertAll(posts)
    }
}
