package com.marginalreader.app.data.repository

import com.marginalreader.app.data.remote.MrClient
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.data.remote.RssParser
import com.marginalreader.app.domain.model.Post
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FeedRepository @Inject constructor(
    private val client: MrClient,
    private val parser: RssParser,
) {
    // Session cache so the detail screen can show a post without refetching the feed.
    private val postCache = ConcurrentHashMap<String, Post>()

    suspend fun fetchFeed(feedUrl: String, page: Int = 1): List<Post> {
        val posts = parser.parse(client.fetchString(MrUrls.paged(feedUrl, page)))
        posts.forEach { postCache[it.link] = it }
        return posts
    }

    suspend fun pageExists(feedUrl: String, page: Int): Boolean =
        client.pageExists(MrUrls.paged(feedUrl, page))

    fun cachedPost(link: String): Post? = postCache[link]
}
