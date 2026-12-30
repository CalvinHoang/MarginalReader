package com.marginalreader.app.feed

import com.marginalreader.app.domain.model.Post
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
    fun `formatPostSource prefers comment count then primary category`() {
        assertEquals("42 comments", MarginalFeedProvider.formatPostSource(samplePost(commentCount = 42)))
        assertEquals("1 comment", MarginalFeedProvider.formatPostSource(samplePost(commentCount = 1)))
        assertEquals(
            "Economics",
            MarginalFeedProvider.formatPostSource(samplePost(commentCount = 0, categories = listOf("Economics", "Books"))),
        )
        assertEquals(
            "",
            MarginalFeedProvider.formatPostSource(samplePost(commentCount = null, categories = emptyList())),
        )
    }

    @Test
    fun `formatMetaSubtitle falls back when uncached`() {
        assertEquals("Latest posts", MarginalFeedProvider.formatMetaSubtitle(null))
        assertEquals("Latest posts", MarginalFeedProvider.formatMetaSubtitle(0L))
        assertTrue(MarginalFeedProvider.formatMetaSubtitle(1_700_000_000_000L).startsWith("Updated "))
    }

    private fun samplePost(
        commentCount: Int? = null,
        categories: List<String> = emptyList(),
    ) = Post(
        link = "https://marginalrevolution.com/marginalrevolution/2026/12/test.html",
        title = "Test",
        author = "Tyler Cowen",
        publishedAt = null,
        categories = categories,
        contentHtml = "",
        excerpt = "",
        commentCount = commentCount,
    )
}
