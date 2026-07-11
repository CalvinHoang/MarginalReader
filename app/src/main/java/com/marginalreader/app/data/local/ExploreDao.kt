package com.marginalreader.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ExploreDao {

    @Query("SELECT * FROM explore_posts")
    suspend fun allPosts(): List<ExplorePostEntity>

    /** Returns one row id per input; -1 marks a duplicate that was ignored. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPosts(posts: List<ExplorePostEntity>): List<Long>

    @Query("SELECT COUNT(*) FROM explore_posts")
    suspend fun postCount(): Int

    @Query("SELECT * FROM explore_posts WHERE commentsMinedAtEpochMs IS NULL ORDER BY commentCount DESC LIMIT :limit")
    suspend fun unminedPosts(limit: Int): List<ExplorePostEntity>

    @Query("UPDATE explore_posts SET commentsMinedAtEpochMs = :minedAtEpochMs WHERE link = :link")
    suspend fun markMined(link: String, minedAtEpochMs: Long)

    @Query(
        """
        DELETE FROM explore_posts WHERE link IN (
            SELECT link FROM explore_posts ORDER BY addedAtEpochMs ASC LIMIT :count
        )
        """,
    )
    suspend fun pruneOldestPosts(count: Int)

    @Query("SELECT * FROM explore_comments")
    suspend fun allComments(): List<ExploreCommentEntity>

    /** Returns one row id per input; -1 marks a duplicate that was ignored. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertComments(comments: List<ExploreCommentEntity>): List<Long>

    @Query("SELECT * FROM archive_meta WHERE id = 1")
    suspend fun archiveMeta(): ArchiveMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArchiveMeta(meta: ArchiveMetaEntity)
}
