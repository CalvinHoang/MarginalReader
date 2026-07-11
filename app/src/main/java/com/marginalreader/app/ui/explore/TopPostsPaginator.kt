package com.marginalreader.app.ui.explore

import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.data.repository.FeedRepository
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.ui.postlist.PostPaginator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

class TopPostsPaginator(
    private val feedRepository: FeedRepository,
    private val scope: CoroutineScope,
    private val random: Random = Random.Default,
) {
    private val _state = MutableStateFlow(PostPaginator.State())
    val state: StateFlow<PostPaginator.State> = _state.asStateFlow()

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
        if (job?.isActive == true || _state.value.endReached) return
        val refreshing = _state.value.isRefreshing
        job = scope.launch {
            val initial = _state.value.posts.isEmpty()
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
                val found = mutableListOf<Post>()
                while (cursor < orderedPages.size && found.size < PAGE_TARGET) {
                    val page = orderedPages[cursor++]
                    found += feedRepository.fetchFeed(MrUrls.RECENT_FEED, page)
                        .filter { (it.commentCount ?: 0) >= MIN_COMMENTS }
                        .sortedByDescending { it.commentCount ?: 0 }
                }
                _state.update { state ->
                    val posts = if (state.isRefreshing) found else state.posts + found
                    state.copy(
                        posts = posts.distinctBy { it.link },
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
                        initialError = if (initial) e.message ?: "Couldn't load top posts" else it.initialError,
                        loadMoreError = if (!initial) e.message ?: "Couldn't load more top posts" else null,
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

    private companion object {
        const val MIN_COMMENTS = 25
        const val PAGE_TARGET = 15
    }
}
