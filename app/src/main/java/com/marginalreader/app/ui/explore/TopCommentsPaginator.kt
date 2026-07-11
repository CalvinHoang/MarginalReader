package com.marginalreader.app.ui.explore

import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.data.repository.CommentRepository
import com.marginalreader.app.data.repository.FeedRepository
import com.marginalreader.app.domain.model.Comment
import com.marginalreader.app.domain.model.FeaturedComment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

class TopCommentsPaginator(
    private val feedRepository: FeedRepository,
    private val commentRepository: CommentRepository,
    private val scope: CoroutineScope,
    private val random: Random = Random.Default,
) {
    data class State(
        val comments: List<FeaturedComment> = emptyList(),
        val isLoadingInitial: Boolean = true,
        val isRefreshing: Boolean = false,
        val isLoadingMore: Boolean = false,
        val endReached: Boolean = false,
        val initialError: String? = null,
        val loadMoreError: String? = null,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private var pages: List<Int>? = null
    private var cursor = 0
    private var job: Job? = null

    init {
        loadNext()
    }

    fun refresh() {
        job?.cancel()
        pages = null
        cursor = 0
        _state.update {
            it.copy(
                isLoadingInitial = it.comments.isEmpty(),
                isRefreshing = it.comments.isNotEmpty(),
                isLoadingMore = false,
                endReached = false,
                initialError = null,
                loadMoreError = null,
            )
        }
        loadNext()
    }

    fun loadNext() {
        if (job?.isActive == true || _state.value.endReached) return
        val refreshing = _state.value.isRefreshing
        job = scope.launch {
            val initial = _state.value.comments.isEmpty()
            _state.update {
                it.copy(
                    isLoadingInitial = initial,
                    isLoadingMore = !initial && !refreshing,
                    initialError = null,
                    loadMoreError = null,
                )
            }
            try {
                val orderedPages = pages ?: discoverPages().also { pages = it }
                val found = mutableListOf<FeaturedComment>()
                while (cursor < orderedPages.size && found.size < PAGE_TARGET) {
                    val page = orderedPages[cursor++]
                    val candidatePosts = feedRepository.fetchFeed(MrUrls.RECENT_FEED, page)
                        .filter { (it.commentCount ?: 0) >= MIN_POST_COMMENTS }
                        .sortedByDescending { it.commentCount ?: 0 }
                        .take(POSTS_PER_PAGE)
                    candidatePosts.forEach { post ->
                        val ranked = commentRepository.fetchComments(post.link)
                            .flatten()
                            .filter { it.contentHtml.isNotBlank() }
                            .sortedWith(
                                compareByDescending<Comment> { it.voteTotal }
                                    .thenByDescending { it.upvotes - it.downvotes },
                            )
                            .take(COMMENTS_PER_POST)
                        found += ranked.map { FeaturedComment(post, it) }
                    }
                }
                _state.update { state ->
                    val comments = if (state.isRefreshing) found else state.comments + found
                    state.copy(
                        comments = comments.distinctBy { "${it.post.link}#${it.comment.id}" },
                        isLoadingInitial = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        endReached = cursor >= orderedPages.size,
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoadingInitial = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        initialError = if (initial) e.message ?: "Couldn't load top comments" else it.initialError,
                        loadMoreError = if (!initial) e.message ?: "Couldn't load more top comments" else null,
                    )
                }
            }
        }
    }

    private suspend fun discoverPages(): List<Int> {
        val finalPage = findLastArchivePage { page ->
            feedRepository.pageExists(MrUrls.RECENT_FEED, page)
        }
        return if (finalPage <= 1) listOf(1) else (2..finalPage).toList().shuffled(random)
    }

    private fun List<Comment>.flatten(): List<Comment> = flatMap { comment ->
        listOf(comment) + comment.children.flatten()
    }

    private companion object {
        const val MIN_POST_COMMENTS = 20
        const val POSTS_PER_PAGE = 4
        const val COMMENTS_PER_POST = 2
        const val PAGE_TARGET = 12
    }
}
