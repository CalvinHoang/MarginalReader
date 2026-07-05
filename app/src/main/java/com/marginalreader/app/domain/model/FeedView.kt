package com.marginalreader.app.domain.model

import com.marginalreader.app.data.remote.MrUrls

/** A feed the user can switch to: the built-in recent-posts view or a saved category/author/search view. */
data class FeedView(
    val id: Long,
    val label: String,
    val feedUrl: String,
) {
    companion object {
        val Recent = FeedView(id = 0, label = "Recent", feedUrl = MrUrls.RECENT_FEED)
    }
}
