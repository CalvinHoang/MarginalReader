package com.marginalreader.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.marginalreader.app.domain.model.Comment
import com.marginalreader.app.domain.model.FeaturedComment
import com.marginalreader.app.domain.model.Post
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Pool of high-discussion archive posts backing Explore's Top Posts tab and
 * feeding the Top Comments miner. Persisted so Explore renders instantly on
 * later launches instead of re-crawling the archive.
 */
@Entity(tableName = "explore_posts")
data class ExplorePostEntity(
    @PrimaryKey val link: String,
    val title: String,
    val author: String,
    val publishedEpochMs: Long?,
    val categoriesCsv: String,
    val contentHtml: String,
    val excerpt: String,
    val commentCount: Int?,
    /** Null until the Top Comments miner has pulled this post's comment thread. */
    val commentsMinedAtEpochMs: Long?,
    val addedAtEpochMs: Long,
)

@Entity(tableName = "explore_comments")
data class ExploreCommentEntity(
    /** "{postLink}#comment-{commentId}" — matches saved-comment identity. */
    @PrimaryKey val id: String,
    val postLink: String,
    val postTitle: String,
    val commentId: Long,
    val author: String,
    val dateEpochMs: Long?,
    val contentHtml: String,
    val upvotes: Int,
    val downvotes: Int,
    val voteTotal: Int,
    val addedAtEpochMs: Long,
)

/** Single-row table remembering the archive's discovered page count. */
@Entity(tableName = "archive_meta")
data class ArchiveMetaEntity(
    @PrimaryKey val id: Int = 1,
    val pageCount: Int,
    val updatedAtEpochMs: Long,
)

fun ExplorePostEntity.toPost(): Post = Post(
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

fun Post.toExploreEntity(addedAtEpochMs: Long = System.currentTimeMillis()): ExplorePostEntity =
    ExplorePostEntity(
        link = link,
        title = title,
        author = author,
        publishedEpochMs = publishedAt?.toInstant()?.toEpochMilli(),
        categoriesCsv = categories.joinToString("|"),
        contentHtml = contentHtml,
        excerpt = excerpt,
        commentCount = commentCount,
        commentsMinedAtEpochMs = null,
        addedAtEpochMs = addedAtEpochMs,
    )

fun ExploreCommentEntity.toFeaturedComment(): FeaturedComment = FeaturedComment(
    post = Post(
        link = postLink,
        title = postTitle,
        author = "",
        publishedAt = null,
        categories = emptyList(),
        contentHtml = "",
        excerpt = "",
        commentCount = null,
    ),
    comment = Comment(
        id = commentId,
        author = author,
        date = dateEpochMs?.let {
            LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault())
        },
        contentHtml = contentHtml,
        upvotes = upvotes,
        downvotes = downvotes,
        voteTotal = voteTotal,
        children = emptyList(),
    ),
)

fun FeaturedComment.toEntity(addedAtEpochMs: Long = System.currentTimeMillis()): ExploreCommentEntity =
    ExploreCommentEntity(
        id = "${post.link.trimEnd('/')}#comment-${comment.id}",
        postLink = post.link,
        postTitle = post.title,
        commentId = comment.id,
        author = comment.author,
        dateEpochMs = comment.date?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli(),
        contentHtml = comment.contentHtml,
        upvotes = comment.upvotes,
        downvotes = comment.downvotes,
        voteTotal = comment.voteTotal,
        addedAtEpochMs = addedAtEpochMs,
    )
