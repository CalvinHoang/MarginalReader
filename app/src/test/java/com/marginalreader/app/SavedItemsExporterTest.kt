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
            assertEquals(SavedItemsExporter.SCHEMA_VERSION, root.getValue("schemaVersion").jsonPrimitive.content.toInt())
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

    @Test
    fun `exports full HTML body for saved comments and round trips through importer`() = runBlocking {
        val commentItem = SavedItem(
            id = "https://marginalrevolution.com/post-1#comment-42",
            type = SavedItemType.COMMENT,
            sourceLink = "https://marginalrevolution.com/post-1",
            title = "Jane Doe",
            author = "Jane Doe",
            parentTitle = "Interesting Post",
            excerpt = "Full comment body",
            contentHtml = "<p>Full comment body with <em>emphasis</em>.</p>",
            publishedEpochMs = 1_700_000_000_000L,
            post = null,
            savedAtEpochMs = 1_700_000_100_000L,
        )
        val file = File.createTempFile("marginal-reader-comment-export", ".json")

        try {
            SavedItemsExporter.write(file) { _, offset ->
                if (offset == 0) listOf(commentItem) else emptyList()
            }
            val raw = file.readText()
            val root = Json.parseToJsonElement(raw).jsonObject
            val exported = root.getValue("items").jsonArray.single().jsonObject
            assertEquals("<p>Full comment body with <em>emphasis</em>.</p>", exported.getValue("contentHtml").jsonPrimitive.content)

            val parsed = SavedItemsImporter.parse(raw)
            assertEquals(0, parsed.failed)
            val entity = parsed.items.single()
            assertEquals(commentItem.id, entity.id)
            assertEquals("COMMENT", entity.type)
            assertEquals(commentItem.contentHtml, entity.contentHtml)
            assertEquals(commentItem.parentTitle, entity.parentTitle)
            assertEquals(commentItem.publishedEpochMs, entity.publishedEpochMs)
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
            contentHtml = post.contentHtml,
            post = post,
            savedAtEpochMs = index.toLong(),
        )
    }
}
