package com.marginalreader.app

import com.marginalreader.app.data.remote.MrUrls
import org.junit.Assert.assertEquals
import org.junit.Test

class MrUrlsTest {

    @Test
    fun `page 1 leaves the feed url untouched`() {
        assertEquals(
            "https://marginalrevolution.com/feed",
            MrUrls.paged("https://marginalrevolution.com/feed", 1),
        )
    }

    @Test
    fun `later pages append paged as the first query param`() {
        assertEquals(
            "https://marginalrevolution.com/feed?paged=3",
            MrUrls.paged("https://marginalrevolution.com/feed", 3),
        )
        assertEquals(
            "https://marginalrevolution.com/marginalrevolution/category/economics/feed?paged=2",
            MrUrls.paged(MrUrls.categoryFeed("economics"), 2),
        )
    }

    @Test
    fun `search feeds already have a query string so paged appends with ampersand`() {
        val searchFeed = MrUrls.searchFeed("ai")
        assertEquals("$searchFeed&paged=2", MrUrls.paged(searchFeed, 2))
    }

    @Test
    fun `youtube embeds open as watch urls`() {
        assertEquals(
            "https://www.youtube.com/watch?v=abc123",
            MrUrls.browsableUrl("https://www.youtube.com/embed/abc123?feature=oembed"),
        )
        assertEquals(
            "https://www.youtube.com/watch?v=xyz789",
            MrUrls.browsableUrl("https://youtu.be/xyz789?t=30"),
        )
    }

    @Test
    fun `youtube thumbnails resolve for embed and browsable watch urls`() {
        val embedSrc = "https://www.youtube.com/embed/abc123?feature=oembed"
        assertEquals(
            "https://img.youtube.com/vi/abc123/hqdefault.jpg",
            MrUrls.youtubeThumbnail(embedSrc),
        )
        // The parser looks thumbnails up after browsableUrl normalizes to watch form.
        assertEquals(
            "https://img.youtube.com/vi/abc123/hqdefault.jpg",
            MrUrls.youtubeThumbnail(MrUrls.browsableUrl(embedSrc)),
        )
        assertEquals(null, MrUrls.youtubeThumbnail("https://example.com/embed/other"))
    }

    @Test
    fun `detects marginal revolution search urls`() {
        assertEquals(true, MrUrls.isSearchUrl("https://marginalrevolution.com/?s=marc+conversation"))
        assertEquals(false, MrUrls.isSearchUrl("https://marginalrevolution.com/marginalrevolution/test"))
    }
}
