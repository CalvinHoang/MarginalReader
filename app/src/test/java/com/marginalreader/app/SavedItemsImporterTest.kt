package com.marginalreader.app.ui.settings

import com.marginalreader.app.data.local.SavedItemEntity
import com.marginalreader.app.data.local.SavedPostDao
import com.marginalreader.app.data.repository.SavedRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SavedItemsImporterTest {

    @Test
    fun `parses legacy v1 export and skips malformed entries`() {
        val raw = """
            {
              "app": "Marginal Reader",
              "exportedAtEpochMs": 1700000000000,
              "items": [
                {
                  "id": "https://marginalrevolution.com/p1",
                  "type": "POST",
                  "sourceLink": "https://marginalrevolution.com/p1",
                  "title": "Old Export Post",
                  "author": "Tyler Cowen",
                  "parentTitle": "",
                  "excerpt": "Summary",
                  "savedAtEpochMs": 1700000000001,
                  "contentHtml": "<p>Body</p>",
                  "categories": "Economics|Books",
                  "commentCount": 12
                },
                {
                  "id": "",
                  "type": "POST"
                }
              ]
            }
        """.trimIndent()

        val parsed = SavedItemsImporter.parse(raw)
        assertEquals(1, parsed.items.size)
        assertEquals(1, parsed.failed)
        assertEquals("Old Export Post", parsed.items[0].title)
        assertEquals("Economics|Books", parsed.items[0].categoriesCsv)
    }

    @Test
    fun `rejects invalid JSON before any database writes`() {
        assertThrows(IllegalArgumentException::class.java) {
            SavedItemsImporter.parse("not valid json")
        }
        assertThrows(IllegalArgumentException::class.java) {
            SavedItemsImporter.parse("""{"app": "Marginal Reader"}""")
        }
    }

    @Test
    fun `merge never overwrites a complete saved item with an incomplete record`() = runBlocking {
        val dao = FakeSavedPostDao()
        val repository = SavedRepository(dao)

        val complete = SavedItemEntity(
            id = "https://marginalrevolution.com/p1#comment-7",
            type = "COMMENT",
            sourceLink = "https://marginalrevolution.com/p1",
            title = "Commenter",
            author = "Commenter",
            publishedEpochMs = null,
            categoriesCsv = "",
            contentHtml = "<p>Complete saved comment</p>",
            excerpt = "Complete saved comment",
            commentCount = null,
            parentTitle = "Parent",
            savedAtEpochMs = 100L,
        )
        dao.insert(complete)

        val sparse = complete.copy(contentHtml = "")
        val emptyExisting = complete.copy(id = "https://marginalrevolution.com/p2#comment-8", contentHtml = "")
        dao.insert(emptyExisting)
        val completedIncoming = emptyExisting.copy(contentHtml = "<p>Restored body</p>")
        val brandNew = complete.copy(id = "https://marginalrevolution.com/p3")

        val summary = repository.importItems(listOf(sparse, completedIncoming, brandNew), parseFailures = 1)

        assertEquals(1, summary.imported)
        assertEquals(1, summary.updated)
        assertEquals(1, summary.skipped)
        assertEquals(1, summary.failed)
        assertEquals("<p>Complete saved comment</p>", dao.get(complete.id)?.contentHtml)
        assertEquals("<p>Restored body</p>", dao.get(emptyExisting.id)?.contentHtml)
    }

    private class FakeSavedPostDao : SavedPostDao {
        private val store = LinkedHashMap<String, SavedItemEntity>()
        private val state = MutableStateFlow<List<SavedItemEntity>>(emptyList())

        override fun observeAll(): Flow<List<SavedItemEntity>> = state
        override fun observeAllIds(): Flow<List<String>> = state.map { list -> list.map { it.id } }
        override fun observeCount(): Flow<Int> = state.map { it.size }
        override suspend fun getPage(limit: Int, offset: Int): List<SavedItemEntity> =
            store.values.drop(offset).take(limit)
        override suspend fun get(id: String): SavedItemEntity? = store[id]
        override fun observeIsSaved(id: String): Flow<Boolean> = state.map { list -> list.any { it.id == id } }
        override fun observeSavedCommentItemIds(sourceLink: String): Flow<List<String>> =
            state.map { list -> list.filter { it.type == "COMMENT" && it.sourceLink == sourceLink }.map { it.id } }
        override suspend fun insert(entity: SavedItemEntity) {
            store[entity.id] = entity
            state.value = store.values.toList()
        }
        override suspend fun delete(id: String) {
            store.remove(id)
            state.value = store.values.toList()
        }
    }
}
