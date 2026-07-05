package com.marginalreader.app

import com.marginalreader.app.data.remote.CategoriesParser
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoriesParserTest {

    private val parser = CategoriesParser()

    @Test
    fun `parses category anchors, preserving order and de-duplicating by slug`() {
        // Mirrors marginalrevolution.com/categories: absolute category links, a repeated
        // link (should collapse to one), a site-relative link, and an unrelated anchor.
        val html = """
            <html><body>
            <ul>
              <li><a href="https://marginalrevolution.com/marginalrevolution/category/books">Books</a></li>
              <li><a href="https://marginalrevolution.com/marginalrevolution/category/food-and-drink">Food and Drink</a></li>
              <li><a href="/marginalrevolution/category/economics">Economics</a></li>
              <li><a href="https://marginalrevolution.com/marginalrevolution/category/books/">Books</a></li>
              <li><a href="https://marginalrevolution.com/about">About</a></li>
            </ul>
            </body></html>
        """.trimIndent()

        val categories = parser.parse(html)

        assertEquals(3, categories.size)
        assertEquals(listOf("Books", "Food and Drink", "Economics"), categories.map { it.label })
        assertEquals(listOf("books", "food-and-drink", "economics"), categories.map { it.slug })
    }

    @Test
    fun `returns empty list when page has no category links`() {
        assertEquals(
            emptyList<Any>(),
            parser.parse("<html><body><a href=\"https://marginalrevolution.com/about\">About</a></body></html>"),
        )
    }
}
