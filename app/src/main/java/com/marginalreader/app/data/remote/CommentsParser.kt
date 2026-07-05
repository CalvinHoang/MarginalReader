package com.marginalreader.app.data.remote

import com.marginalreader.app.domain.model.Comment
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jsoup.Jsoup
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * marginalrevolution.com embeds the full threaded comment tree in each post page as
 * `<div class="comment_thread" data-json='[...]'>` (rendered client-side by the site's
 * endless_thread plugin). We parse that JSON directly — no fragile HTML scraping.
 */
@Serializable
data class CommentDto(
    val id: Long = 0,
    val author: String = "",
    val content: String = "",
    val date: String = "",
    val depth: Int = 0,
    val updoots: Int = 0,
    val downboops: Int = 0,
    @SerialName("vote_total") val voteTotal: Int = 0,
    val children: List<CommentDto> = emptyList(),
)

@Singleton
class CommentsParser @Inject constructor(
    private val json: Json,
) {
    fun parse(postPageHtml: String): List<Comment> {
        val thread = Jsoup.parse(postPageHtml).selectFirst("div.comment_thread") ?: return emptyList()
        val raw = thread.attr("data-json")
        if (raw.isBlank()) return emptyList()
        return json.decodeFromString<List<CommentDto>>(raw).map { it.toDomain() }
    }

    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    private fun CommentDto.toDomain(): Comment = Comment(
        id = id,
        author = author,
        date = try {
            LocalDateTime.parse(date, dateFormatter)
        } catch (e: Exception) {
            null
        },
        contentHtml = content,
        upvotes = updoots,
        downvotes = downboops,
        voteTotal = voteTotal,
        children = children.map { it.toDomain() },
    )
}
