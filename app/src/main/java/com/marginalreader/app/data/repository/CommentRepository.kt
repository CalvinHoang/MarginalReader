package com.marginalreader.app.data.repository

import com.marginalreader.app.data.remote.CommentsParser
import com.marginalreader.app.data.remote.MrClient
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.domain.model.Comment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CommentRepository @Inject constructor(
    private val client: MrClient,
    private val parser: CommentsParser,
) {
    // Small LRU session cache so reopening or swiping back avoids re-downloading megabytes of HTML.
    private val cacheLock = Any()
    private val cache = object : LinkedHashMap<String, List<Comment>>(MAX_CACHED_THREADS, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Comment>>?): Boolean =
            size > MAX_CACHED_THREADS
    }

    /** Fetches the post's page and pulls the embedded threaded-comment JSON out of it. */
    suspend fun fetchComments(postLink: String, forceRefresh: Boolean = false): List<Comment> {
        val canonical = MrUrls.canonical(postLink)
        if (!forceRefresh) {
            synchronized(cacheLock) { cache[canonical] }?.let { return it }
        }
        val html = client.fetchString(postLink)
        // Post pages run to megabytes on busy threads; parse off the main thread.
        val parsed = withContext(Dispatchers.Default) { parser.parse(html) }
        synchronized(cacheLock) { cache[canonical] = parsed }
        return parsed
    }

    private companion object {
        const val MAX_CACHED_THREADS = 20
    }
}
