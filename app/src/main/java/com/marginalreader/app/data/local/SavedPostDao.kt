package com.marginalreader.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedPostDao {

    @Query("SELECT * FROM saved_items ORDER BY savedAtEpochMs DESC")
    fun observeAll(): Flow<List<SavedItemEntity>>

    @Query("SELECT * FROM saved_items WHERE id = :id")
    suspend fun get(id: String): SavedItemEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM saved_items WHERE id = :id)")
    fun observeIsSaved(id: String): Flow<Boolean>

    @Query("SELECT id FROM saved_items WHERE type = 'COMMENT' AND sourceLink = :sourceLink")
    fun observeSavedCommentItemIds(sourceLink: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SavedItemEntity)

    @Query("DELETE FROM saved_items WHERE id = :id")
    suspend fun delete(id: String)
}
