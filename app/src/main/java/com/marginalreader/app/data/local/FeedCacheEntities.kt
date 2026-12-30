package com.marginalreader.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.marginalreader.app.domain.model.ConversationEpisode
import com.marginalreader.app.domain.model.Post
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** Offline cache of the latest Marginal Revolution feed posts. */
@Entity(tableName = "cached_feed_posts")
data class CachedFeedPostEntity(
    @PrimaryKey val link: String,
    val title: String,
    val author: String,
    val publishedEpochMs: Long?,
    val categoriesCsv: String,
    val contentHtml: String,
    val excerpt: String,
    val commentCount: Int?,
    val position: Int,
    val cachedAtEpochMs: Long,
)

/** Offline cache of recent Conversations with Tyler episodes and fetched transcripts. */
@Entity(tableName = "cached_conversations")
data class CachedConversationEntity(
    @PrimaryKey val url: String,
    val title: String,
    val guest: String,
    val episodeNumber: Int?,
    val dateText: String,
    val description: String,
    val transcriptHtml: String,
    val youtubeUrl: String?,
    val position: Int,
    val cachedAtEpochMs: Long,
)

fun CachedFeedPostEntity.toPost(): Post = Post(
    link = link,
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

fun Post.toCachedFeedEntity(position: Int, cachedAtEpochMs: Long): CachedFeedPostEntity =
    CachedFeedPostEntity(
        link = link,
        title = title,
        author = author,
        publishedEpochMs = publishedAt?.toInstant()?.toEpochMilli(),
        categoriesCsv = categories.joinToString("|"),
        contentHtml = contentHtml,
        excerpt = excerpt,
        commentCount = commentCount,
        position = position,
        cachedAtEpochMs = cachedAtEpochMs,
    )

fun CachedConversationEntity.toEpisode(): ConversationEpisode = ConversationEpisode(
    url = url,
    title = title,
    guest = guest,
    episodeNumber = episodeNumber,
    dateText = dateText,
    description = description,
    transcriptHtml = transcriptHtml,
    youtubeUrl = youtubeUrl,
)

fun ConversationEpisode.toCachedEntity(
    position: Int,
    cachedAtEpochMs: Long,
): CachedConversationEntity = CachedConversationEntity(
    url = url,
    title = title,
    guest = guest,
    episodeNumber = episodeNumber,
    dateText = dateText,
    description = description,
    transcriptHtml = transcriptHtml,
    youtubeUrl = youtubeUrl,
    position = position,
    cachedAtEpochMs = cachedAtEpochMs,
)
