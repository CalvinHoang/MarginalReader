package com.marginalreader.app.ui.settings

import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.domain.model.SavedItem
import com.marginalreader.app.domain.model.SavedItemType
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SavedItemsExporterTest {

    @Test
    fun `writes valid JSON while loading bounded pages`() = runBlocking {
        val items = List(121, ::savedItem)
        val requests = mutableListOf<Pair<Int, Int>>()
        val file = File.createTempFile("marginal-reader-export", ".json")

        try {
            val written = SavedItemsExporter.write(file) { limit, offset ->
                requests += limit to offset
                items.drop(offset).take(limit)
            }

            val root = Json.parseToJsonElement(file.readText()).jsonObject
            assertEquals(121, written)
            assertEquals(121, root.getValue("itemCount").jsonPrimitive.content.toInt())
            assertEquals(121, root.getValue("items").jsonArray.size)
            assertEquals(listOf(0, 50, 100), requests.map { it.second })
            assertTrue(requests.all { it.first == SavedItemsExporter.PAGE_SIZE })
        } finally {
            file.delete()
        }
    }

    @Test
    fun `writes a valid empty export`() = runBlocking {
        val file = File.createTempFile("marginal-reader-empty-export", ".json")

        try {
            val written = SavedItemsExporter.write(file) { _, _ -> emptyList() }
            val root = Json.parseToJsonElement(file.readText()).jsonObject

            assertEquals(0, written)
            assertEquals(0, root.getValue("itemCount").jsonPrimitive.content.toInt())
            assertTrue(root.getValue("items").jsonArray.isEmpty())
        } finally {
            file.delete()
        }
    }

    private fun savedItem(index: Int): SavedItem {
        val post = Post(
            link = "https://example.com/post-$index",
            title = "Post $index",
            author = "Author",
            publishedAt = null,
            categories = listOf("Category"),
            contentHtml = "<p>${"content ".repeat(100)}</p>",
            excerpt = "Excerpt $index",
            commentCount = index,
        )
        return SavedItem(
            id = post.link,
            type = SavedItemType.POST,
            sourceLink = post.link,
            title = post.title,
            author = post.author,
            parentTitle = "",
            excerpt = post.excerpt,
            post = post,
            savedAtEpochMs = index.toLong(),
        )
    }
}
