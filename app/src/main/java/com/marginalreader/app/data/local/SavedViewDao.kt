package com.marginalreader.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedViewDao {

    @Query("SELECT * FROM saved_views ORDER BY position ASC, id ASC")
    fun observeAll(): Flow<List<SavedViewEntity>>

    @Query("SELECT COALESCE(MAX(position), 0) FROM saved_views")
    suspend fun maxPosition(): Int

    @Insert
    suspend fun insert(entity: SavedViewEntity)

    @Query("DELETE FROM saved_views WHERE id = :id")
    suspend fun delete(id: Long)
}
