package com.marginalreader.app.domain.model

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class Comment(
    val id: Long,
    val author: String,
    val date: LocalDateTime?,
    val contentHtml: String,
    val upvotes: Int,
    val downvotes: Int,
    val voteTotal: Int,
    val children: List<Comment>,
)

fun List<Comment>.countRecursive(): Int = sumOf { 1 + it.children.countRecursive() }

private val commentDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a")

fun LocalDateTime.toCommentDisplayString(): String = format(commentDateFormatter)
