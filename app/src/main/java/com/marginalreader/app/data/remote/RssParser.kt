package com.marginalreader.app.data.remote

import com.marginalreader.app.domain.model.Post
import org.jsoup.Jsoup
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Parses WordPress RSS 2.0 feeds (marginalrevolution.com serves full post content
 * in content:encoded, the author in dc:creator, and comment counts in slash:comments).
 */
@Singleton
class RssParser @Inject constructor() {

    fun parse(xml: String): List<Post> {
        val parser = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }.newPullParser()
        parser.setInput(StringReader(xml))

        val posts = mutableListOf<Post>()
        var inItem = false
        var title = ""
        var link = ""
        var creator = ""
        var pubDate = ""
        var content = ""
        var description = ""
        var commentCount: Int? = null
        val categories = mutableListOf<String>()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "item" -> {
                        inItem = true
                        title = ""; link = ""; creator = ""; pubDate = ""; content = ""; description = ""
                        commentCount = null
                        categories.clear()
                    }
                    "title" -> if (inItem) title = parser.nextTextSafe()
                    "link" -> if (inItem) link = parser.nextTextSafe()
                    "dc:creator" -> if (inItem) creator = parser.nextTextSafe()
                    "pubDate" -> if (inItem) pubDate = parser.nextTextSafe()
                    "category" -> if (inItem) parser.nextTextSafe().takeIf { it.isNotBlank() }?.let(categories::add)
                    "content:encoded" -> if (inItem) content = parser.nextTextSafe()
                    "description" -> if (inItem) description = parser.nextTextSafe()
                    "slash:comments" -> if (inItem) commentCount = parser.nextTextSafe().toIntOrNull()
                }
                XmlPullParser.END_TAG -> if (parser.name == "item" && inItem) {
                    inItem = false
                    if (link.isNotBlank()) {
                        val html = content.ifBlank { description }
                        posts += Post(
                            link = MrUrls.canonical(link),
                            title = Jsoup.parse(title).text(),
                            author = creator.trim(),
                            publishedAt = parsePubDate(pubDate),
                            categories = categories.toList(),
                            contentHtml = html,
                            excerpt = buildExcerpt(html),
                            commentCount = commentCount,
                        )
                    }
                }
            }
            event = parser.next()
        }
        return posts
    }

    private fun XmlPullParser.nextTextSafe(): String = try {
        nextText().trim()
    } catch (e: Exception) {
        ""
    }

    private fun parsePubDate(raw: String): ZonedDateTime? = try {
        ZonedDateTime.parse(raw, DateTimeFormatter.RFC_1123_DATE_TIME)
    } catch (e: Exception) {
        null
    }

    private fun buildExcerpt(html: String): String {
        val text = Jsoup.parse(html).text()
        return if (text.length <= 240) text else text.take(240).substringBeforeLast(' ') + "…"
    }
}
