package com.marginalreader.app.data.repository

import com.marginalreader.app.data.remote.CategoriesParser
import com.marginalreader.app.data.remote.MrClient
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.domain.model.Category
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoryRepository @Inject constructor(
    private val client: MrClient,
    private val parser: CategoriesParser,
) {
    // Successful fetches are stable for a session; parsing the page again buys nothing.
    private var cached: List<Category>? = null

    suspend fun fetchCategories(): List<Category> {
        cached?.let { return it }
        val categories = try {
            val html = client.fetchString("${MrUrls.BASE}/categories")
            withContext(Dispatchers.Default) { parser.parse(html) }
        } catch (e: Exception) {
            emptyList()
        }
        // Only cache genuine fetches: caching the fallback would pin a transient
        // network blip to the whole session and make retry a no-op.
        if (categories.isNotEmpty()) {
            cached = categories
            return categories
        }
        return FALLBACK
    }

    private companion object {
        // Verified live 2026-07-05 from marginalrevolution.com/categories.
        val FALLBACK = listOf(
            Category("Books", "books"),
            Category("Current Affairs", "current-affairs"),
            Category("Data Source", "data-source"),
            Category("Economics", "economics"),
            Category("Education", "education"),
            Category("Film", "film"),
            Category("Food and Drink", "food-and-drink"),
            Category("Games", "games"),
            Category("History", "history"),
            Category("Law", "law"),
            Category("Media", "media"),
            Category("Medicine", "medicine"),
            Category("Music", "music"),
            Category("Philosophy", "philosophy"),
            Category("Political Science", "political-science"),
            Category("Religion", "religion"),
            Category("Science", "science"),
            Category("Sports", "sports"),
            Category("Television", "television"),
            Category("The Arts", "the-arts"),
            Category("Travel", "travel"),
            Category("Travels", "travels"),
            Category("Uncategorized", "uncategorized"),
            Category("Web/Tech", "webtech"),
            Category("Weblogs", "weblogs"),
        )
    }
}
