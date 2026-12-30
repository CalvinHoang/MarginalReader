package com.marginalreader.app.domain.model

import com.marginalreader.app.data.remote.CwtUrls
import org.jsoup.Jsoup

enum class SavedItemType {
    POST,
    COMMENT,
    CONVERSATION,
}

data class SavedItem(
    val id: String,
    val type: SavedItemType,
    val sourceLink: String,
    val title: String,
    val author: String,
    val parentTitle: String,
    val excerpt: String,
    val contentHtml: String = "",
    val publishedEpochMs: Long? = null,
    val post: Post?,
    val savedAtEpochMs: Long,
) {
    /** True when this saved item links directly to a conversationswithtyler.com episode page. */
    val isCwtEpisode: Boolean
        get() = sourceLink.startsWith(CwtUrls.BASE, ignoreCase = true)
}

fun Post.conversationIntervieweeName(): String? {
    val normalizedTitle = title.replace(Regex("\\s+"), " ").trim()
    val titlePatterns = listOf(
        Regex("(?i)^conversations\\s+with\\s+tyler\\s*[:\\-]\\s*(.+)$"),
        Regex("(?i)^(.+?)\\s*[,;:\\-]\\s*conversations\\s+with\\s+tyler$"),
        Regex("(?i)^(.+?)\\s+on\\s+conversations\\s+with\\s+tyler$"),
        Regex("(?i)^(?:my\\s+)?conversation(?:s)?\\s+with\\s+(.+)$"),
    )
    titlePatterns.forEach { pattern ->
        pattern.matchEntire(normalizedTitle)?.groupValues?.getOrNull(1)?.cleanIntervieweeName()?.let { return it }
    }

    val text = Jsoup.parse(contentHtml).text().replace(Regex("\\s+"), " ")
    val textPatterns = listOf(
        Regex("(?i)conversation\\s+with\\s+([A-Z][^.!?]+?)(?:\\s+is\\s+now|\\s+on\\s+|\\s+at\\s+|[.!?])"),
        Regex("(?i)conversations\\s+with\\s+tyler\\s+episode\\s+with\\s+([A-Z][^.!?]+?)(?:\\s+is\\s+now|\\s+on\\s+|\\s+at\\s+|[.!?])"),
    )
    return textPatterns.firstNotNullOfOrNull { pattern ->
        pattern.find(text)?.groupValues?.getOrNull(1)?.cleanIntervieweeName()
    }
}

/** The one place that knows how to phrase an MR search for a CWT guest. */
fun mrConversationSearchQuery(name: String): String? =
    name.trim().takeIf { it.isNotBlank() }?.let { "$it conversation" }

fun Post.conversationSearchQuery(): String? =
    conversationIntervieweeName()?.let { mrConversationSearchQuery(it) }

fun Post.savedItemType(): SavedItemType =
    if (conversationIntervieweeName() != null) SavedItemType.CONVERSATION else SavedItemType.POST

fun Comment.savedItemId(postLink: String): String = "${postLink.trimEnd('/')}#comment-$id"

fun Comment.toPlainTextExcerpt(limit: Int = 240): String {
    val text = Jsoup.parse(contentHtml).text().replace(Regex("\\s+"), " ").trim()
    return if (text.length <= limit) text else text.take(limit).substringBeforeLast(' ') + "..."
}

private fun String.cleanIntervieweeName(): String? {
    val cleaned = replace(Regex("\\s+\\|.*$"), "")
        .replace(Regex("\\s+-\\s+Conversations\\s+with\\s+Tyler.*$", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s+on\\s+Conversations\\s+with\\s+Tyler.*$", RegexOption.IGNORE_CASE), "")
        .trim(' ', '.', ':', ';', ',', '-', '|')
    return cleaned.takeIf { it.isNotBlank() && !it.equals("Tyler", ignoreCase = true) }
}
