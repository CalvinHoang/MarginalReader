package com.marginalreader.app.feed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarginalFeedProviderTest {

    @Test
    fun `stablePostId is deterministic, non-negative, and ignores query or fragment`() {
        val base = "https://marginalrevolution.com/marginalrevolution/2026/12/sample-post.html"
        val withQuery = "$base?utm_source=rss#comments"
        val other = "https://marginalrevolution.com/marginalrevolution/2026/12/other-post.html"

        val id1 = MarginalFeedProvider.stablePostId(base)
        val id2 = MarginalFeedProvider.stablePostId(withQuery)
        val id3 = MarginalFeedProvider.stablePostId(other)

        assertTrue(id1 >= 0L)
        assertEquals(id1, id2)
        assertNotEquals(id1, id3)
    }

    @Test
    fun `numberedLinks lists assorted links and leaves other posts alone`() {
        assertEquals(
            listOf("A visit to the Groypers?", "Born in 1990. Still here.", "Taxi prices."),
            MarginalFeedProvider.numberedLinks("1. A visit to the Groypers? 2. Born in 1990. Still here. 3. Taxi prices. " +
                "The post Tuesday assorted links appeared first on Marginal REVOLUTION."),
        )
        assertEquals(6, MarginalFeedProvider.numberedLinks((1..9).joinToString(" ") { "$it. Link" }).size)
        assertEquals(emptyList<String>(), MarginalFeedProvider.numberedLinks("Three reasons: 1. This 2. That 3. Other"))
        assertEquals(emptyList<String>(), MarginalFeedProvider.numberedLinks("1. Only 2. Two"))
    }

    @Test
    fun `formatMetaSubtitle falls back when uncached`() {
        assertEquals("Latest posts", MarginalFeedProvider.formatMetaSubtitle(null))
        assertEquals("Latest posts", MarginalFeedProvider.formatMetaSubtitle(0L))
        assertTrue(MarginalFeedProvider.formatMetaSubtitle(1_700_000_000_000L).startsWith("Updated "))
    }
}
