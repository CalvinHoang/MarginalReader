package com.marginalreader.app.domain.model

import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class Post(
    /** Canonical permalink (no query string); doubles as the post's identity. */
    val link: String,
    val title: String,
    val author: String,
    val publishedAt: ZonedDateTime?,
    val categories: List<String>,
    val contentHtml: String,
    /** Plain-text preview for list rows, precomputed at parse time. */
    val excerpt: String,
    val commentCount: Int?,
)

private val displayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM d, yyyy 'at' h:mm a")
private val shortDisplayFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")

fun ZonedDateTime.toDisplayString(): String = format(displayFormatter)

fun ZonedDateTime.toShortDisplayString(): String = format(shortDisplayFormatter)
