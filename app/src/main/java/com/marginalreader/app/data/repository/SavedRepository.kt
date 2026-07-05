package com.marginalreader.app.data.repository

import com.marginalreader.app.data.local.SavedPostDao
import com.marginalreader.app.data.local.SavedViewDao
import com.marginalreader.app.data.local.SavedViewEntity
import com.marginalreader.app.data.local.toDomain
import com.marginalreader.app.data.local.toEntity
import com.marginalreader.app.domain.model.FeedView
import com.marginalreader.app.domain.model.Post
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SavedRepository @Inject constructor(
    private val savedPostDao: SavedPostDao,
    private val savedViewDao: SavedViewDao,
) {
    // Saved posts -------------------------------------------------------

    fun observeSavedPosts(): Flow<List<Post>> =
        savedPostDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    fun observeIsSaved(link: String): Flow<Boolean> = savedPostDao.observeIsSaved(link)

    suspend fun getSavedPost(link: String): Post? = savedPostDao.get(link)?.toDomain()

    suspend fun toggleSaved(post: Post) {
        if (savedPostDao.get(post.link) != null) {
            savedPostDao.delete(post.link)
        } else {
            savedPostDao.insert(post.toEntity())
        }
    }

    suspend fun unsave(link: String) = savedPostDao.delete(link)

    // Saved feed views ---------------------------------------------------

    fun observeViews(): Flow<List<FeedView>> =
        savedViewDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun addView(label: String, feedUrl: String) {
        savedViewDao.insert(
            SavedViewEntity(label = label, feedUrl = feedUrl, position = savedViewDao.maxPosition() + 1)
        )
    }

    suspend fun deleteView(id: Long) = savedViewDao.delete(id)
}
