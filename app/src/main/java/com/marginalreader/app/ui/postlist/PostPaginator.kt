package com.marginalreader.app.ui.postlist

import com.marginalreader.app.data.remote.HttpStatusException
import com.marginalreader.app.data.repository.FeedRepository
import com.marginalreader.app.domain.model.Post
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Page-by-page loader for any WordPress feed URL (?paged=N). Past-the-end pages
 * return HTTP 404, which is treated as the end of the archive, not an error.
 * Shared by the recent feed, category feeds, and search results.
 */
class PostPaginator(
    private val feedUrl: String,
    private val feedRepository: FeedRepository,
    private val scope: CoroutineScope,
    private val loadCached: (suspend () -> List<Post>)? = null,
    private val loadLastCachedAt: (suspend () -> Long?)? = null,
    private val persistPosts: (suspend (List<Post>) -> Unit)? = null,
) {
    data class State(
        val posts: List<Post> = emptyList(),
        val isLoadingInitial: Boolean = true,
        val isRefreshing: Boolean = false,
        val isLoadingMore: Boolean = false,
        val endReached: Boolean = false,
        /** Failure before any posts arrived — render full-screen with retry. */
        val initialError: String? = null,
        /** Failure while appending — render as a footer with retry. */
        val loadMoreError: String? = null,
        /** Non-null when showing persisted offline content after a failed refresh. */
        val offlineSinceEpochMs: Long? = null,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private var nextPage = 1
    private var job: Job? = null

    init {
        if (loadCached != null) {
            scope.launch {
                val cached = runCatching { loadCached.invoke() }.getOrDefault(emptyList())
                if (cached.isNotEmpty() && _state.value.posts.isEmpty()) {
                    _state.update {
                        it.copy(
                            posts = cached,
                            isLoadingInitial = false,
                            isRefreshing = true,
                        )
                    }
                }
                loadNext()
            }
        } else {
            loadNext()
        }
    }

    fun refresh() {
        job?.cancel()
        nextPage = 1
        _state.update {
            it.copy(
                isLoadingInitial = it.posts.isEmpty(),
                isRefreshing = it.posts.isNotEmpty(),
                isLoadingMore = false,
                endReached = false,
                initialError = null,
                loadMoreError = null,
            )
        }
        loadNext()
    }

    fun loadNext() {
        if (job?.isActive == true) return
        if (_state.value.endReached) return
        val page = nextPage
        job = scope.launch {
            _state.update {
                it.copy(
                    isLoadingInitial = page == 1 && it.posts.isEmpty(),
                    isLoadingMore = page > 1,
                    initialError = null,
                    loadMoreError = null,
                )
            }
            try {
                val newPosts = feedRepository.fetchFeed(feedUrl, page)
                nextPage = page + 1
                var mergedPosts: List<Post> = emptyList()
                _state.update {
                    val merged = if (page == 1) {
                        newPosts.distinctBy { post -> post.link }
                    } else {
                        (it.posts + newPosts).distinctBy { post -> post.link }
                    }
                    mergedPosts = merged
                    it.copy(
                        posts = merged,
                        isLoadingInitial = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        // A fully-duplicate page (some WP configs repeat the last page
                        // instead of 404ing) also means there's nothing further.
                        endReached = newPosts.isEmpty() || (page > 1 && merged.size == it.posts.size),
                        initialError = null,
                        loadMoreError = null,
                        offlineSinceEpochMs = null,
                    )
                }
                if (persistPosts != null && mergedPosts.isNotEmpty()) {
                    runCatching { persistPosts.invoke(mergedPosts) }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                // A cancelled load (refresh() during flight) must not write state:
                // the replacement load owns it now.
                throw e
            } catch (e: Exception) {
                val pastLastPage = e is HttpStatusException && e.code == 404 && page > 1
                val hasCached = _state.value.posts.isNotEmpty()
                val cachedAt = if (page == 1 && hasCached) {
                    runCatching { loadLastCachedAt?.invoke() }.getOrNull() ?: System.currentTimeMillis()
                } else {
                    null
                }
                _state.update {
                    it.copy(
                        isLoadingInitial = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        endReached = it.endReached || pastLastPage,
                        initialError = if (page == 1 && !hasCached) e.message ?: "Couldn't load posts" else null,
                        loadMoreError = if (page > 1 && !pastLastPage) e.message ?: "Couldn't load more posts" else null,
                        offlineSinceEpochMs = if (page == 1 && hasCached) cachedAt else it.offlineSinceEpochMs,
                    )
                }
            }
        }
    }
}
