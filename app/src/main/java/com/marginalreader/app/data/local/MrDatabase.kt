package com.marginalreader.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [SavedPostEntity::class, SavedViewEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class MrDatabase : RoomDatabase() {
    abstract fun savedPostDao(): SavedPostDao
    abstract fun savedViewDao(): SavedViewDao
}
