package com.marginalreader.app.data.remote

import com.marginalreader.app.domain.model.Category
import org.jsoup.Jsoup
import javax.inject.Inject
import javax.inject.Singleton

/**
 * marginalrevolution.com's /categories page lists every archive as an anchor pointing at
 * `/marginalrevolution/category/{slug}`. We pull the slug from the last path segment and the
 * label from the anchor text — e.g.
 * `<a href="https://marginalrevolution.com/marginalrevolution/category/food-and-drink">Food and Drink</a>`.
 */
@Singleton
class CategoriesParser @Inject constructor() {
    fun parse(html: String): List<Category> {
        // jsoup's Elements.filter(NodeFilter) shadows Kotlin's filter, so drop to a List first.
        val anchors = Jsoup.parse(html).select("a[href*=/marginalrevolution/category/]").toList()
        val seen = mutableSetOf<String>()
        val categories = mutableListOf<Category>()
        for (anchor in anchors) {
            val href = anchor.attr("href")
            if (!CATEGORY_HREF.containsMatchIn(href)) continue
            val slug = href.trimEnd('/').substringAfterLast('/')
            val label = anchor.text().trim()
            if (slug.isBlank() || label.isBlank()) continue
            if (seen.add(slug)) categories += Category(label = label, slug = slug)
        }
        return categories
    }

    private companion object {
        // Absolute (any scheme/host) or site-relative hrefs into the category archive.
        val CATEGORY_HREF = Regex("(?:https?://[^/]+)?/marginalrevolution/category/[^/]+/?$")
    }
}
