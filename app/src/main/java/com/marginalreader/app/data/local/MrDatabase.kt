package com.marginalreader.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        SavedItemEntity::class,
        ExplorePostEntity::class,
        ExploreCommentEntity::class,
        ArchiveMetaEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class MrDatabase : RoomDatabase() {
    abstract fun savedPostDao(): SavedPostDao
    abstract fun exploreDao(): ExploreDao
}
