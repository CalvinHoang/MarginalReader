package com.marginalreader.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        SavedItemEntity::class,
        ExplorePostEntity::class,
        ExploreCommentEntity::class,
        ArchiveMetaEntity::class,
        CachedFeedPostEntity::class,
        CachedConversationEntity::class,
        ReadingStateEntity::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class MrDatabase : RoomDatabase() {
    abstract fun savedPostDao(): SavedPostDao
    abstract fun exploreDao(): ExploreDao
    abstract fun feedCacheDao(): FeedCacheDao
    abstract fun conversationCacheDao(): ConversationCacheDao
    abstract fun readingStateDao(): ReadingStateDao
}
