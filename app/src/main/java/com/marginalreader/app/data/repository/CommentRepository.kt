package com.marginalreader.app.data.repository

import com.marginalreader.app.data.remote.CommentsParser
import com.marginalreader.app.data.remote.MrClient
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
    /** Fetches the post's page and pulls the embedded threaded-comment JSON out of it. */
    suspend fun fetchComments(postLink: String): List<Comment> {
        val html = client.fetchString(postLink)
        // Post pages run to megabytes on busy threads; parse off the main thread.
        return withContext(Dispatchers.Default) { parser.parse(html) }
    }
}
