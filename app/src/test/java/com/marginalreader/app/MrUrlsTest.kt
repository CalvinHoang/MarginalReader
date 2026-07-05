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
}
