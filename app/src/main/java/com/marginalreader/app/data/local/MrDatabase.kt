package com.marginalreader.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [SavedPostEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class MrDatabase : RoomDatabase() {
    abstract fun savedPostDao(): SavedPostDao
}
