package com.marginalreader.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedPostDao {

    @Query("SELECT * FROM saved_posts ORDER BY savedAtEpochMs DESC")
    fun observeAll(): Flow<List<SavedPostEntity>>

    @Query("SELECT * FROM saved_posts WHERE link = :link")
    suspend fun get(link: String): SavedPostEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM saved_posts WHERE link = :link)")
    fun observeIsSaved(link: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SavedPostEntity)

    @Query("DELETE FROM saved_posts WHERE link = :link")
    suspend fun delete(link: String)
}
