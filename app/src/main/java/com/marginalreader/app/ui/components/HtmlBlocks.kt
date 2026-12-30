package com.marginalreader.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import com.marginalreader.app.data.remote.MrUrls
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

/**
 * A lightweight HTML-to-native model: post/comment HTML is parsed once into a list
 * of blocks that HtmlContent renders as real Compose text, images, quotes, and lists.
 */
sealed interface HtmlBlock {
    data class Paragraph(val text: AnnotatedString) : HtmlBlock
    data class Heading(val level: Int, val text: AnnotatedString) : HtmlBlock
    data class Quote(val blocks: List<HtmlBlock>) : HtmlBlock
    data class ListBlock(val items: List<AnnotatedString>, val ordered: Boolean) : HtmlBlock
    data class Image(val src: String, val alt: String) : HtmlBlock
    data class Embed(val url: String, val thumbnailUrl: String) : HtmlBlock
    data object Rule : HtmlBlock
}

fun parseHtmlBlocks(html: String, linkColor: Color): List<HtmlBlock> {
    val blocks = mutableListOf<HtmlBlock>()
    Jsoup.parse(html).body().childNodes().forEach { parseNode(it, blocks, linkColor) }
    return blocks.filterNot { it is HtmlBlock.Paragraph && it.text.text.isBlank() }
}

/** Extracts searchable plain text from a parsed [HtmlBlock]. */
fun HtmlBlock.plainText(): String = when (this) {
    is HtmlBlock.Paragraph -> text.text
    is HtmlBlock.Heading -> text.text
    is HtmlBlock.Quote -> blocks.joinToString("\n") { it.plainText() }
    is HtmlBlock.ListBlock -> items.joinToString("\n") { it.text }
    is HtmlBlock.Image -> alt
    is HtmlBlock.Embed -> url
    HtmlBlock.Rule -> ""
}

/** Applies a subtle highlight background span over case-insensitive occurrences of [query]. */
fun AnnotatedString.highlightMatches(query: String, highlightColor: Color): AnnotatedString {
    val needle = query.trim()
    if (needle.isEmpty()) return this
    val source = text
    var startIndex = source.indexOf(needle, startIndex = 0, ignoreCase = true)
    if (startIndex < 0) return this
    return buildAnnotatedString {
        append(this@highlightMatches)
        while (startIndex >= 0) {
            val endIndex = startIndex + needle.length
            addStyle(SpanStyle(background = highlightColor), startIndex, endIndex)
            startIndex = source.indexOf(needle, startIndex = endIndex, ignoreCase = true)
        }
    }
}

private val headingRegex = Regex("h[1-6]")

private fun parseNode(node: Node, blocks: MutableList<HtmlBlock>, linkColor: Color) {
    when (node) {
        is TextNode -> {
            if (node.text().isNotBlank()) {
                blocks += HtmlBlock.Paragraph(buildInline(listOf(node), linkColor))
            }
        }
        is Element -> when {
            node.tagName() == "p" -> parseParagraph(node, blocks, linkColor)
            node.tagName().matches(headingRegex) -> blocks += HtmlBlock.Heading(
                level = node.tagName().substring(1).toInt(),
                text = buildInline(node.childNodes(), linkColor),
            )
            node.tagName() == "blockquote" -> {
                val inner = mutableListOf<HtmlBlock>()
                node.childNodes().forEach { parseNode(it, inner, linkColor) }
                if (inner.isNotEmpty()) blocks += HtmlBlock.Quote(inner)
            }
            node.tagName() == "ul" || node.tagName() == "ol" -> {
                val items = node.children().toList()
                    .filter { it.tagName() == "li" }
                    .map { buildInline(it.childNodes(), linkColor) }
                    .filter { it.text.isNotBlank() }
                if (items.isNotEmpty()) blocks += HtmlBlock.ListBlock(items, ordered = node.tagName() == "ol")
            }
            node.tagName() == "img" -> emitImage(node, blocks)
            node.tagName() == "figure" -> {
                node.select(MEDIA_SELECTOR).forEach { emitMedia(it, blocks, linkColor) }
                node.selectFirst("figcaption")?.let { caption ->
                    val text = buildInline(caption.childNodes(), linkColor)
                    if (text.text.isNotBlank()) blocks += HtmlBlock.Paragraph(text)
                }
            }
            node.tagName() == "hr" -> blocks += HtmlBlock.Rule
            node.tagName() in embedTags -> emitEmbed(node, blocks, linkColor)
            node.tagName() == "table" -> {
                // Tables are rare on MR; degrade to readable text rather than dropping them.
                val text = node.text()
                if (text.isNotBlank()) blocks += HtmlBlock.Paragraph(AnnotatedString(text))
            }
            else -> {
                // div/section/article and unknown wrappers: recurse if they hold block
                // children, otherwise flatten to a paragraph.
                if (node.children().any { it.isBlock }) {
                    node.childNodes().forEach { parseNode(it, blocks, linkColor) }
                } else {
                    val text = buildInline(node.childNodes(), linkColor)
                    if (text.text.isNotBlank()) blocks += HtmlBlock.Paragraph(text)
                }
            }
        }
    }
}

private val embedTags = setOf("iframe", "embed", "video")
private val MEDIA_SELECTOR = (listOf("img") + embedTags).joinToString(", ")

/** A paragraph may hold inline images or embeds; split it so they render full-width between text runs. */
private fun parseParagraph(p: Element, blocks: MutableList<HtmlBlock>, linkColor: Color) {
    val pending = mutableListOf<Node>()
    fun flush() {
        if (pending.isNotEmpty()) {
            val text = buildInline(pending.toList(), linkColor)
            if (text.text.isNotBlank()) blocks += HtmlBlock.Paragraph(text)
            pending.clear()
        }
    }
    p.childNodes().forEach { child ->
        val media = (child as? Element)?.let { el ->
            if (el.tagName() == "img" || el.tagName() in embedTags) listOf(el)
            else el.select(MEDIA_SELECTOR).toList()
        }.orEmpty()
        if (media.isNotEmpty() && (child as Element).text().isBlank()) {
            flush()
            media.forEach { emitMedia(it, blocks, linkColor) }
        } else {
            pending += child
        }
    }
    flush()
}

private fun emitMedia(el: Element, blocks: MutableList<HtmlBlock>, linkColor: Color) {
    if (el.tagName() == "img") emitImage(el, blocks) else emitEmbed(el, blocks, linkColor)
}

private fun emitImage(img: Element, blocks: MutableList<HtmlBlock>) {
    val src = MrUrls.absolute(img.attr("src"))
    if (src.isNotBlank()) blocks += HtmlBlock.Image(src = src, alt = img.attr("alt"))
}

/** YouTube embeds become a tappable thumbnail card; other embeds degrade to a link. */
private fun emitEmbed(el: Element, blocks: MutableList<HtmlBlock>, linkColor: Color) {
    val rawSrc = el.attr("src").ifBlank { el.selectFirst("source")?.attr("src").orEmpty() }
    val src = MrUrls.browsableUrl(rawSrc)
    if (src.isBlank()) return
    val thumbnail = MrUrls.youtubeThumbnail(src)
    if (thumbnail != null) {
        blocks += HtmlBlock.Embed(url = src, thumbnailUrl = thumbnail)
    } else {
        blocks += HtmlBlock.Paragraph(buildAnnotatedString {
            appendLink(
                url = src,
                linkColor = linkColor,
                decoration = TextDecoration.Underline,
            ) {
                append(if (el.tagName() == "video") "Open video" else "Open embedded content")
            }
        })
    }
}

private fun buildInline(nodes: List<Node>, linkColor: Color): AnnotatedString = buildAnnotatedString {
    nodes.forEach { appendInline(it, linkColor) }
}

private fun AnnotatedString.Builder.appendInline(node: Node, linkColor: Color) {
    when (node) {
        is TextNode -> append(node.text())
        is Element -> when (node.tagName()) {
            "br" -> append('\n')
            "a" -> {
                val href = MrUrls.browsableUrl(node.attr("href"))
                if (href.isBlank()) {
                    node.childNodes().forEach { appendInline(it, linkColor) }
                } else {
                    appendLink(url = href, linkColor = linkColor) {
                        node.childNodes().forEach { appendInline(it, linkColor) }
                    }
                }
            }
            "b", "strong" -> withSpan(SpanStyle(fontWeight = FontWeight.Bold), node, linkColor)
            "i", "em", "cite" -> withSpan(SpanStyle(fontStyle = FontStyle.Italic), node, linkColor)
            "u" -> withSpan(SpanStyle(textDecoration = TextDecoration.Underline), node, linkColor)
            "s", "del", "strike" -> withSpan(SpanStyle(textDecoration = TextDecoration.LineThrough), node, linkColor)
            "code", "tt", "kbd" -> withSpan(SpanStyle(fontFamily = FontFamily.Monospace), node, linkColor)
            "img" -> Unit // inline images are lifted out by parseParagraph
            else -> node.childNodes().forEach { appendInline(it, linkColor) }
        }
    }
}

private inline fun AnnotatedString.Builder.appendLink(
    url: String,
    linkColor: Color,
    decoration: TextDecoration? = null,
    content: AnnotatedString.Builder.() -> Unit,
) {
    withLink(
        LinkAnnotation.Url(
            url = url,
            styles = TextLinkStyles(
                style = SpanStyle(color = linkColor, textDecoration = decoration),
            ),
        ),
        content,
    )
}

private fun AnnotatedString.Builder.withSpan(style: SpanStyle, node: Element, linkColor: Color) {
    pushStyle(style)
    node.childNodes().forEach { appendInline(it, linkColor) }
    pop()
}
