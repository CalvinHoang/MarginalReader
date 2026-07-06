package com.marginalreader.app.ui.post

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the ordered list of post links the reader was browsing when they opened a
 * post, so the detail screen can page ("swipe") forward and back through the same
 * deck — feed, category, search, or saved. Set by a list screen just before it
 * navigates; read by the detail pager. A plain snapshot is enough: it only needs
 * to survive the single navigate() into the detail route.
 */
@Singleton
class PostDeckHolder @Inject constructor() {
    @Volatile
    var links: List<String> = emptyList()
}
