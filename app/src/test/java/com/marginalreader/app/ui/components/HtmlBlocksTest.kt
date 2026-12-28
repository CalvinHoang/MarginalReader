package com.marginalreader.app.ui.components

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HtmlBlocksTest {

    private fun parse(html: String) = parseHtmlBlocks(html, Color.Black)

    @Test
    fun `youtube iframe inside a paragraph becomes an embed card`() {
        val blocks = parse(
            """<p><iframe src="https://www.youtube.com/embed/abc123?feature=oembed" width="500"></iframe></p>""",
        )
        val embed = blocks.filterIsInstance<HtmlBlock.Embed>().single()
        assertEquals("https://www.youtube.com/watch?v=abc123", embed.url)
        assertEquals("https://img.youtube.com/vi/abc123/hqdefault.jpg", embed.thumbnailUrl)
    }

    @Test
    fun `youtube iframe inside a figure becomes an embed card and keeps the caption`() {
        val blocks = parse(
            """<figure><iframe src="https://www.youtube.com/embed/xyz789"></iframe><figcaption>A clip</figcaption></figure>""",
        )
        assertEquals(1, blocks.filterIsInstance<HtmlBlock.Embed>().size)
        assertTrue(blocks.filterIsInstance<HtmlBlock.Paragraph>().any { it.text.text == "A clip" })
    }

    @Test
    fun `non-youtube iframe degrades to a link paragraph`() {
        val blocks = parse("""<p><iframe src="https://open.spotify.com/embed/episode/e1"></iframe></p>""")
        assertTrue(blocks.filterIsInstance<HtmlBlock.Embed>().isEmpty())
        val paragraph = blocks.filterIsInstance<HtmlBlock.Paragraph>().single()
        assertEquals("Open embedded content", paragraph.text.text)
    }

    @Test
    fun `image inside a paragraph still renders as an image block`() {
        val blocks = parse("""<p><img src="/wp-content/uploads/pic.jpeg" alt="pic"/></p>""")
        val image = blocks.filterIsInstance<HtmlBlock.Image>().single()
        assertEquals("https://marginalrevolution.com/wp-content/uploads/pic.jpeg", image.src)
    }

    @Test
    fun `extracts plain text and highlights case-insensitive matches`() {
        val blocks = parse("""<p>Tyler on <strong>Productivity</strong> and productivity growth.</p>""")
        val paragraph = blocks.filterIsInstance<HtmlBlock.Paragraph>().single()
        assertEquals("Tyler on Productivity and productivity growth.", paragraph.plainText())

        val highlighted = paragraph.text.highlightMatches("productivity", Color.Yellow)
        val highlightSpans = highlighted.spanStyles.filter { it.item.background == Color.Yellow }
        assertEquals(2, highlightSpans.size)
    }
}
