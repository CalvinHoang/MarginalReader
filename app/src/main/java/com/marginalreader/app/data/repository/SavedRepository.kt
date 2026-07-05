package com.marginalreader.app.data.repository

import com.marginalreader.app.data.local.SavedPostDao
import com.marginalreader.app.data.local.toDomain
import com.marginalreader.app.data.local.toEntity
import com.marginalreader.app.domain.model.Post
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SavedRepository @Inject constructor(
    private val savedPostDao: SavedPostDao,
) {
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
}
