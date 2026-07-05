package com.marginalreader.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.marginalreader.app.domain.model.Post
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

@Entity(tableName = "saved_posts")
data class SavedPostEntity(
    @PrimaryKey val link: String,
    val title: String,
    val author: String,
    val publishedEpochMs: Long?,
    val categoriesCsv: String,
    val contentHtml: String,
    val excerpt: String,
    val commentCount: Int?,
    val savedAtEpochMs: Long,
)

fun SavedPostEntity.toDomain(): Post = Post(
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

fun Post.toEntity(savedAtEpochMs: Long = System.currentTimeMillis()): SavedPostEntity = SavedPostEntity(
    link = link,
    title = title,
    author = author,
    publishedEpochMs = publishedAt?.toInstant()?.toEpochMilli(),
    categoriesCsv = categories.joinToString("|"),
    contentHtml = contentHtml,
    excerpt = excerpt,
    commentCount = commentCount,
    savedAtEpochMs = savedAtEpochMs,
)
