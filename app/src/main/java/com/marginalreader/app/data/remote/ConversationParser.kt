package com.marginalreader.app.data.remote

import com.marginalreader.app.domain.model.ConversationEpisode
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConversationParser @Inject constructor() {
    fun parseEpisodeList(html: String): List<ConversationEpisode> {
        val doc = Jsoup.parse(html, CwtUrls.BASE)
        return doc.select("h1 a[href], h2 a[href], h3 a[href]").asSequence()
            .filter { it.absUrl("href").contains("/episodes/") }
            .filterNot { CwtUrls.absolute(it.absUrl("href")).trimEnd('/') == CwtUrls.EPISODES.trimEnd('/') }
            .mapNotNull { link ->
                val url = CwtUrls.absolute(link.absUrl("href"))
                val title = link.text().cleanTitle()
                if (title.isBlank()) return@mapNotNull null
                val card = link.closest("article, li, div")
                ConversationEpisode(
                    url = url,
                    title = title,
                    guest = title.substringBefore(" on ").substringBefore(" with ").trim(),
                    episodeNumber = episodeNumber(title),
                    dateText = card?.selectFirst("time")?.text().orEmpty(),
                    description = nearbyDescription(link),
                )
            }
            .distinctBy { it.url }
            .toList()
    }

    fun parseEpisode(url: String, html: String): ConversationEpisode {
        val doc = Jsoup.parse(html, CwtUrls.BASE)
        val body = doc.selectFirst("article, main, .entry-content, body") ?: doc.body()
        val title = doc.selectFirst("h1, h2, h3")?.text()?.cleanTitle()
            ?: url.substringAfterLast('/').replace('-', ' ').replaceFirstChar { it.uppercase() }
        val youtube = body.select("a[href*=youtube], a[href*=youtu.be], iframe[src*=youtube]")
            .firstOrNull()
            ?.let { it.absUrl("href").ifBlank { it.absUrl("src") } }
            ?.takeIf { it.isNotBlank() }
        val mrPostUrl = body.select("a[href*=${MrUrls.BASE.removePrefix("https://")}]")
            .asSequence()
            .mapNotNull { it.absUrl("href").ifBlank { null } }
            .map { MrUrls.canonical(MrUrls.absolute(it)) }
            .firstOrNull { it.startsWith(MrUrls.BASE) }

        return ConversationEpisode(
            url = CwtUrls.absolute(url),
            title = title,
            guest = title.substringBefore(" on ").substringBefore(" with ").trim(),
            episodeNumber = episodeNumber(title),
            dateText = doc.selectFirst("time")?.text().orEmpty(),
            description = firstLongParagraph(body),
            transcriptHtml = transcriptHtml(body),
            youtubeUrl = youtube,
            mrPostUrl = mrPostUrl,
        )
    }

    private fun nearbyDescription(link: Element): String {
        val heading = link.parent()
        return generateSequence(heading?.nextElementSibling()) { it.nextElementSibling() }
            .firstOrNull { it.text().trim().length > 30 }
            ?.text()
            ?.trim()
            .orEmpty()
    }

    private fun firstLongParagraph(root: Element): String =
        root.select("p").firstOrNull { it.text().trim().length > 80 }?.text()?.trim().orEmpty()

    private fun transcriptHtml(root: Element): String {
        val paragraphs = root.select("p")
        val start = paragraphs.indexOfFirst { it.text().contains("COWEN:") }
            .takeIf { it >= 0 }
            ?: paragraphs.indexOfFirst { it.text().contains("TYLER COWEN:", ignoreCase = true) }
                .takeIf { it >= 0 }
            ?: 0
        return paragraphs.drop(start)
            .filter { it.text().isNotBlank() }
            .joinToString("\n") { it.outerHtml() }
    }

    private fun episodeNumber(title: String): Int? =
        Regex("""Ep\.\s*(\d+)""").find(title)?.groupValues?.getOrNull(1)?.toIntOrNull()

    private fun String.cleanTitle(): String =
        replace(Regex("""\s+"""), " ").trim()
}
