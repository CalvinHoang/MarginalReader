package com.marginalreader.app.data.repository

import com.marginalreader.app.data.local.SavedItemEntity
import com.marginalreader.app.data.local.SavedPostDao
import com.marginalreader.app.data.local.toConversationEpisode
import com.marginalreader.app.data.local.toDomain
import com.marginalreader.app.data.local.toEntity
import com.marginalreader.app.data.local.toPost
import com.marginalreader.app.data.local.toSavedEntity
import com.marginalreader.app.domain.model.Comment
import com.marginalreader.app.domain.model.ConversationEpisode
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.domain.model.SavedItem
import com.marginalreader.app.domain.model.savedItemId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class SavedImportSummary(
    val imported: Int,
    val updated: Int,
    val skipped: Int,
    val failed: Int,
)

@Singleton
class SavedRepository @Inject constructor(
    private val savedPostDao: SavedPostDao,
) {
    fun observeSavedItems(): Flow<List<SavedItem>> =
        savedPostDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    fun observeSavedIds(): Flow<Set<String>> =
        savedPostDao.observeAllIds().map { it.toSet() }

    fun observeSavedItemCount(): Flow<Int> = savedPostDao.observeCount()

    suspend fun getSavedItemsPage(limit: Int, offset: Int): List<SavedItem> =
        savedPostDao.getPage(limit, offset).map { it.toDomain() }

    fun observeSavedPosts(): Flow<List<Post>> =
        savedPostDao.observeAll().map { entities -> entities.mapNotNull { it.toDomain().post } }

    fun observeIsSaved(link: String): Flow<Boolean> = savedPostDao.observeIsSaved(link)

    fun observeSavedCommentIds(sourceLink: String): Flow<Set<Long>> =
        savedPostDao.observeSavedCommentItemIds(sourceLink).map { ids ->
            ids.mapNotNull { it.substringAfterLast("#comment-", "").toLongOrNull() }.toSet()
        }

    suspend fun getSavedPost(link: String): Post? = savedPostDao.get(link)?.toPost()

    suspend fun getSavedConversation(url: String): ConversationEpisode? =
        savedPostDao.get(url)?.toConversationEpisode()

    suspend fun toggleSaved(post: Post) {
        if (savedPostDao.get(post.link) != null) {
            savedPostDao.delete(post.link)
        } else {
            savedPostDao.insert(post.toEntity())
        }
    }

    suspend fun toggleSavedComment(parentPost: Post, comment: Comment) {
        val id = comment.savedItemId(parentPost.link)
        if (savedPostDao.get(id) != null) {
            savedPostDao.delete(id)
        } else {
            savedPostDao.insert(comment.toEntity(parentPost))
        }
    }

    suspend fun toggleSavedConversation(episode: ConversationEpisode) {
        if (savedPostDao.get(episode.url) != null) {
            savedPostDao.delete(episode.url)
        } else {
            savedPostDao.insert(episode.toSavedEntity())
        }
    }

    /**
     * Merges imported saved items by stable identity. Never replaces an existing
     * item that already has body HTML with a sparser record.
     */
    suspend fun importItems(
        entities: List<SavedItemEntity>,
        parseFailures: Int = 0,
    ): SavedImportSummary {
        var imported = 0
        var updated = 0
        var skipped = 0
        for (incoming in entities) {
            val existing = savedPostDao.get(incoming.id)
            when {
                existing == null -> {
                    savedPostDao.insert(incoming)
                    imported++
                }
                existing.contentHtml.isBlank() && incoming.contentHtml.isNotBlank() -> {
                    savedPostDao.insert(incoming)
                    updated++
                }
                else -> skipped++
            }
        }
        return SavedImportSummary(
            imported = imported,
            updated = updated,
            skipped = skipped,
            failed = parseFailures,
        )
    }

    suspend fun unsave(id: String) = savedPostDao.delete(id)
}
