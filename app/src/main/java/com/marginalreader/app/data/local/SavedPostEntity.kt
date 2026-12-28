package com.marginalreader.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.marginalreader.app.domain.model.Comment
import com.marginalreader.app.domain.model.ConversationEpisode
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.domain.model.SavedItem
import com.marginalreader.app.domain.model.SavedItemType
import com.marginalreader.app.domain.model.savedItemId
import com.marginalreader.app.domain.model.savedItemType
import com.marginalreader.app.domain.model.toPlainTextExcerpt
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

@Entity(tableName = "saved_items")
data class SavedItemEntity(
    @PrimaryKey val id: String,
    val type: String,
    val sourceLink: String,
    val title: String,
    val author: String,
    val publishedEpochMs: Long?,
    val categoriesCsv: String,
    val contentHtml: String,
    val excerpt: String,
    val commentCount: Int?,
    val parentTitle: String,
    val savedAtEpochMs: Long,
)

fun SavedItemEntity.toPost(): Post = Post(
    link = sourceLink,
    title = title,
    author = author,
    publishedAt = publishedEpochMs?.let {
        ZonedDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault())
    },
    categories = categoriesCsv.split('|').filter { it.isNotBlank() },
    contentHtml = contentHtml,
    excerpt = excerpt,
    commentCount = commentCount,
)

fun SavedItemEntity.toConversationEpisode(): ConversationEpisode = ConversationEpisode(
    url = sourceLink,
    title = title,
    guest = author,
    episodeNumber = commentCount,
    dateText = parentTitle,
    description = excerpt,
    transcriptHtml = contentHtml,
    youtubeUrl = categoriesCsv.takeIf { it.startsWith("http") },
)

fun SavedItemEntity.toDomain(): SavedItem {
    val itemType = runCatching { SavedItemType.valueOf(type) }.getOrDefault(SavedItemType.POST)
    val post = if (itemType == SavedItemType.POST || itemType == SavedItemType.CONVERSATION) toPost() else null
    return SavedItem(
        id = id,
        type = itemType,
        sourceLink = sourceLink,
        title = title,
        author = author,
        parentTitle = parentTitle,
        excerpt = excerpt,
        contentHtml = contentHtml,
        publishedEpochMs = publishedEpochMs,
        post = post,
        savedAtEpochMs = savedAtEpochMs,
    )
}

fun Post.toEntity(savedAtEpochMs: Long = System.currentTimeMillis()): SavedItemEntity = SavedItemEntity(
    id = link,
    type = savedItemType().name,
    sourceLink = link,
    title = title,
    author = author,
    publishedEpochMs = publishedAt?.toInstant()?.toEpochMilli(),
    categoriesCsv = categories.joinToString("|"),
    contentHtml = contentHtml,
    excerpt = excerpt,
    commentCount = commentCount,
    parentTitle = "",
    savedAtEpochMs = savedAtEpochMs,
)

fun Comment.toEntity(parentPost: Post, savedAtEpochMs: Long = System.currentTimeMillis()): SavedItemEntity = SavedItemEntity(
    id = savedItemId(parentPost.link),
    type = SavedItemType.COMMENT.name,
    sourceLink = parentPost.link,
    title = author.ifBlank { "Anonymous" },
    author = author,
    publishedEpochMs = date?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli(),
    categoriesCsv = "",
    contentHtml = contentHtml,
    excerpt = toPlainTextExcerpt(),
    commentCount = null,
    parentTitle = parentPost.title,
    savedAtEpochMs = savedAtEpochMs,
)

fun ConversationEpisode.toSavedEntity(savedAtEpochMs: Long = System.currentTimeMillis()): SavedItemEntity =
    SavedItemEntity(
        id = url,
        type = SavedItemType.CONVERSATION.name,
        sourceLink = url,
        title = title,
        author = guest,
        publishedEpochMs = null,
        categoriesCsv = youtubeUrl.orEmpty(),
        contentHtml = transcriptHtml,
        excerpt = description,
        commentCount = episodeNumber,
        parentTitle = dateText,
        savedAtEpochMs = savedAtEpochMs,
    )
