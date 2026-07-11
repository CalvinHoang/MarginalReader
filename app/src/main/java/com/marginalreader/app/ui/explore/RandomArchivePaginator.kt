package com.marginalreader.app.ui.explore

import com.marginalreader.app.data.remote.HttpStatusException
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.data.repository.FeedRepository
import com.marginalreader.app.ui.postlist.PostPaginator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Finds the final valid WordPress page with logarithmic existence checks. */
internal suspend fun findLastArchivePage(
    pageExists: suspend (Int) -> Boolean,
): Int {
    check(pageExists(1)) { "The archive feed is unavailable" }

    var low = 1
    var high = 2
    while (pageExists(high)) {
        low = high
        check(high <= Int.MAX_VALUE / 2) { "Archive page range is too large" }
        high *= 2
    }

    while (low + 1 < high) {
        val midpoint = low + (high - low) / 2
        if (pageExists(midpoint)) low = midpoint else high = midpoint
    }
    return low
}

/**
 * Loads archive pages in a session-randomized order. Pages and posts are consumed once,
 * so the list can scroll for years without duplicates or unstable Compose keys.
 */
class RandomArchivePaginator(
    private val feedRepository: FeedRepository,
    private val scope: CoroutineScope,
    private val random: Random = Random.Default,
) {
    private val _state = MutableStateFlow(PostPaginator.State())
    val state: StateFlow<PostPaginator.State> = _state.asStateFlow()

    private var shuffledPages: List<Int> = emptyList()
    private var pageIndex = 0
    private var job: Job? = null

    init {
        loadNext()
    }

    fun refresh() {
        job?.cancel()
        shuffledPages = emptyList()
        pageIndex = 0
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
        val initial = _state.value.posts.isEmpty()
        val refreshing = _state.value.isRefreshing
        job = scope.launch {
            _state.update {
                it.copy(
                    isLoadingInitial = initial,
                    isLoadingMore = !initial && !refreshing,
                    initialError = null,
                    loadMoreError = null,
                )
            }

            try {
                if (shuffledPages.isEmpty()) {
                    val finalPage = findLastArchivePage { page ->
                        feedRepository.pageExists(MrUrls.RECENT_FEED, page)
                    }
                    shuffledPages = if (finalPage == 1) {
                        listOf(1)
                    } else {
                        (2..finalPage).shuffled(random)
                    }
                }

                appendNextUniquePage()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoadingInitial = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        initialError = if (it.posts.isEmpty()) {
                            e.message ?: "Couldn't explore the archive"
                        } else {
                            it.initialError
                        },
                        loadMoreError = if (it.posts.isNotEmpty()) {
                            e.message ?: "Couldn't load more discoveries"
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }

    private suspend fun appendNextUniquePage() {
        val replacingContent = _state.value.isRefreshing
        val existing = if (replacingContent) {
            mutableSetOf()
        } else {
            _state.value.posts.mapTo(mutableSetOf()) { MrUrls.canonical(it.link) }
        }

        while (pageIndex < shuffledPages.size) {
            val page = shuffledPages[pageIndex]
            val fetched = try {
                feedRepository.fetchFeed(MrUrls.RECENT_FEED, page)
            } catch (e: HttpStatusException) {
                if (e.code == 404) {
                    pageIndex++
                    continue
                }
                throw e
            }

            pageIndex++
            val unique = fetched
                .shuffled(random)
                .filter { existing.add(MrUrls.canonical(it.link)) }
            if (unique.isEmpty()) continue

            _state.update {
                it.copy(
                    posts = if (replacingContent) unique else it.posts + unique,
                    isLoadingInitial = false,
                    isRefreshing = false,
                    isLoadingMore = false,
                    endReached = pageIndex >= shuffledPages.size,
                    initialError = null,
                    loadMoreError = null,
                )
            }
            return
        }

        _state.update {
            it.copy(
                isLoadingInitial = false,
                isRefreshing = false,
                isLoadingMore = false,
                endReached = true,
                initialError = null,
                loadMoreError = null,
            )
        }
    }
}
