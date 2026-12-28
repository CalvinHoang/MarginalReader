package com.marginalreader.app.ui.post

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds a bounded slice of post links the reader was browsing when they opened a
 * post, so the detail screen can page ("swipe") forward and back through the same
 * deck without holding an unbounded list in memory.
 */
@Singleton
class PostDeckHolder @Inject constructor() {
    @Volatile
    var links: List<String> = emptyList()

    fun setBounded(allLinks: List<String>, anchorLink: String, maxSize: Int = DEFAULT_MAX_DECK) {
        if (allLinks.size <= maxSize) {
            links = allLinks
            return
        }
        val index = allLinks.indexOf(anchorLink)
        if (index < 0) {
            links = allLinks.take(maxSize)
            return
        }
        val half = maxSize / 2
        val start = (index - half).coerceIn(0, (allLinks.size - maxSize).coerceAtLeast(0))
        val end = (start + maxSize).coerceAtMost(allLinks.size)
        links = allLinks.subList(start, end)
    }

    companion object {
        const val DEFAULT_MAX_DECK = 100
    }
}
