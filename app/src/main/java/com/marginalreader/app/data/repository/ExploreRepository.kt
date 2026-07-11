package com.marginalreader.app.data.repository

import com.marginalreader.app.data.local.ExploreDao
import com.marginalreader.app.data.local.toEntity
import com.marginalreader.app.data.local.toExploreEntity
import com.marginalreader.app.data.local.toFeaturedComment
import com.marginalreader.app.data.local.toPost
import com.marginalreader.app.data.remote.HttpStatusException
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.domain.model.Comment
import com.marginalreader.app.domain.model.FeaturedComment
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.ui.postlist.PostPaginator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlin.random.Random

/** State for the Top Comments tab; same shape as the post tabs' state. */
data class TopCommentsState(
    val comments: List<FeaturedComment> = emptyList(),
    val isLoadingInitial: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val endReached: Boolean = false,
    val initialError: String? = null,
    val loadMoreError: String? = null,
)

/**
 * App-scoped engine behind the Explore tabs.
 *
 * The old design rebuilt everything per ViewModel: three independent archive
 * probes, serial page crawling, and nothing persisted, so Explore took tens of
 * seconds and dragged the main thread. This design keeps durable pools of
 * high-discussion posts and comments in Room, renders them instantly (shuffled
 * once per session), and tops the pools up in the background with bounded
 * concurrency. [warmUp] is called from Application.onCreate so the first tap
 * on Explore usually finds everything already loaded.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class ExploreRepository @Inject constructor(
    private val feedRepository: FeedRepository,
    private val commentRepository: CommentRepository,
    private val archiveIndex: ArchiveIndexRepository,
    private val exploreDao: ExploreDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** All state mutation runs on this single lane; fetches fan out from it. */
    private val serial = Dispatchers.Default.limitedParallelism(1)

    /** Cap concurrent archive-page fetches so pools don't starve the feed tab. */
    private val fetchSemaphore = Semaphore(3)

    private val random = Random.Default

    val topPosts = TopPostsFeed()
    val topComments = TopCommentsFeed()
    val archive = RandomArchiveFeed()

    private val warmedUp = AtomicBoolean(false)

    fun warmUp() {
        if (!warmedUp.compareAndSet(false, true)) return
        topPosts.ensureStarted()
        topComments.ensureStarted()
        archive.ensureStarted()
        scope.launch { runCatching { archiveIndex.refreshedPageCount() } }
    }

    /** Fetches one random archive page's qualifying posts; empty on a 404 race. */
    private suspend fun fetchCandidatePage(): List<Post> {
        val page = 1 + random.nextInt(archiveIndex.knownPageCount())
        return try {
            fetchSemaphore.withPermit { feedRepository.fetchFeed(MrUrls.RECENT_FEED, page) }
                .filter { (it.commentCount ?: 0) >= MIN_COMMENTS }
        } catch (e: HttpStatusException) {
            if (e.code == 404) emptyList() else throw e
        }
    }

    inner class TopPostsFeed {
        private val _state = MutableStateFlow(PostPaginator.State())
        val state: StateFlow<PostPaginator.State> = _state.asStateFlow()

        private val started = AtomicBoolean(false)
        private val fillMutex = Mutex()
        private var sessionOrder: List<Post> = emptyList()
        private var revealed = 0

        fun ensureStarted() {
            if (started.compareAndSet(false, true)) {
                scope.launch(serial) {
                    val pool = exploreDao.allPosts().map { it.toPost() }
                    if (pool.isNotEmpty()) {
                        sessionOrder = pool.shuffled(random)
                        revealed = min(REVEAL_STEP, sessionOrder.size)
                        publish()
                    }
                    if (pool.size < POOL_TARGET) fill()
                }
            }
        }

        fun refresh() {
            scope.launch(serial) {
                _state.update { it.copy(isRefreshing = it.posts.isNotEmpty()) }
                sessionOrder = sessionOrder.shuffled(random)
                revealed = min(REVEAL_STEP, sessionOrder.size)
                publish()
                fill()
            }
        }

        fun loadNext() {
            scope.launch(serial) {
                if (revealed < sessionOrder.size) {
                    revealed = min(revealed + REVEAL_STEP, sessionOrder.size)
                    publish()
                }
                if (sessionOrder.size - revealed < REVEAL_STEP) fill()
            }
        }

        /** Appends fresh archive finds to the pool; publishes progressively. */
        suspend fun fill() {
            if (!fillMutex.tryLock()) return
            try {
                var rounds = 0
                while (sessionOrder.size - revealed < REVEAL_STEP * 2 && rounds < MAX_FILL_ROUNDS) {
                    rounds++
                    _state.update {
                        it.copy(isLoadingMore = it.posts.isNotEmpty() && !it.isRefreshing)
                    }
                    val batches = coroutineScope {
                        (1..PAGES_PER_ROUND).map { async { fetchCandidatePage() } }.awaitAll()
                    }
                    val candidates = batches.flatten().distinctBy { it.link }
                    if (candidates.isEmpty()) continue
                    val inserted = exploreDao.insertPosts(candidates.map { it.toExploreEntity() })
                    val fresh = candidates.filterIndexed { index, _ -> inserted[index] != -1L }
                    if (fresh.isEmpty()) continue
                    sessionOrder = sessionOrder + fresh.shuffled(random)
                    if (revealed == 0) revealed = min(REVEAL_STEP, sessionOrder.size)
                    publish()
                }
                _state.update {
                    it.copy(isLoadingInitial = false, isLoadingMore = false, isRefreshing = false)
                }
                prunePool()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoadingInitial = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        initialError = if (it.posts.isEmpty()) e.message ?: "Couldn't load top posts" else it.initialError,
                        loadMoreError = if (it.posts.isNotEmpty()) e.message ?: "Couldn't load more top posts" else null,
                    )
                }
            } finally {
                fillMutex.unlock()
            }
        }

        private fun publish() {
            _state.update {
                it.copy(
                    posts = sessionOrder.take(revealed),
                    isLoadingInitial = false,
                    isRefreshing = false,
                    endReached = false,
                    initialError = null,
                    loadMoreError = null,
                )
            }
        }
    }

    inner class TopCommentsFeed {
        private val _state = MutableStateFlow(TopCommentsState())
        val state: StateFlow<TopCommentsState> = _state.asStateFlow()

        private val started = AtomicBoolean(false)
        private val fillMutex = Mutex()
        private var sessionOrder: List<FeaturedComment> = emptyList()
        private var revealed = 0

        fun ensureStarted() {
            if (started.compareAndSet(false, true)) {
                scope.launch(serial) {
                    val pool = exploreDao.allComments().map { it.toFeaturedComment() }
                    if (pool.isNotEmpty()) {
                        sessionOrder = pool.shuffled(random)
                        revealed = min(REVEAL_STEP, sessionOrder.size)
                        publish()
                    }
                    if (pool.size < COMMENT_POOL_TARGET) fill()
                }
            }
        }

        fun refresh() {
            scope.launch(serial) {
                _state.update { it.copy(isRefreshing = it.comments.isNotEmpty()) }
                sessionOrder = sessionOrder.shuffled(random)
                revealed = min(REVEAL_STEP, sessionOrder.size)
                publish()
                fill()
            }
        }

        fun loadNext() {
            scope.launch(serial) {
                if (revealed < sessionOrder.size) {
                    revealed = min(revealed + REVEAL_STEP, sessionOrder.size)
                    publish()
                }
                if (sessionOrder.size - revealed < REVEAL_STEP) fill()
            }
        }

        /** Mines top comments from not-yet-mined posts in the posts pool. */
        private suspend fun fill() {
            if (!fillMutex.tryLock()) return
            try {
                var rounds = 0
                while (sessionOrder.size - revealed < REVEAL_STEP && rounds < MAX_FILL_ROUNDS) {
                    rounds++
                    _state.update {
                        it.copy(isLoadingMore = it.comments.isNotEmpty() && !it.isRefreshing)
                    }
                    var sources = exploreDao.unminedPosts(POSTS_PER_ROUND)
                    if (sources.isEmpty()) {
                        // Fresh install: the posts pool is still filling. Help it
                        // along, then retry once.
                        topPosts.fill()
                        sources = exploreDao.unminedPosts(POSTS_PER_ROUND)
                        if (sources.isEmpty()) break
                    }
                    val now = System.currentTimeMillis()
                    val mined = coroutineScope {
                        sources.map { source ->
                            async {
                                val post = source.toPost()
                                val top = fetchSemaphore.withPermit {
                                    commentRepository.fetchComments(post.link)
                                }
                                    .flattenThread()
                                    .filter { it.contentHtml.isNotBlank() }
                                    .sortedWith(
                                        compareByDescending<Comment> { it.voteTotal }
                                            .thenByDescending { it.upvotes - it.downvotes },
                                    )
                                    .take(COMMENTS_PER_POST)
                                exploreDao.markMined(source.link, now)
                                top.map { FeaturedComment(post, it) }
                            }
                        }.awaitAll()
                    }.flatten()
                    if (mined.isEmpty()) continue
                    val inserted = exploreDao.insertComments(mined.map { it.toEntity(now) })
                    val fresh = mined.filterIndexed { index, _ -> inserted[index] != -1L }
                    if (fresh.isEmpty()) continue
                    sessionOrder = sessionOrder + fresh.shuffled(random)
                    if (revealed == 0) revealed = min(REVEAL_STEP, sessionOrder.size)
                    publish()
                }
                _state.update {
                    it.copy(isLoadingInitial = false, isLoadingMore = false, isRefreshing = false)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoadingInitial = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        initialError = if (it.comments.isEmpty()) e.message ?: "Couldn't load top comments" else it.initialError,
                        loadMoreError = if (it.comments.isNotEmpty()) e.message ?: "Couldn't load more top comments" else null,
                    )
                }
            } finally {
                fillMutex.unlock()
            }
        }

        private fun publish() {
            _state.update {
                it.copy(
                    comments = sessionOrder.take(revealed),
                    isLoadingInitial = false,
                    isRefreshing = false,
                    endReached = false,
                    initialError = null,
                    loadMoreError = null,
                )
            }
        }

        private fun List<Comment>.flattenThread(): List<Comment> = flatMap { comment ->
            listOf(comment) + comment.children.flattenThread()
        }
    }

    /**
     * Serendipity feed: archive pages in session-random order. Lives in the
     * app scope so tab switches never restart it, and uses the persisted
     * archive index instead of probing, so the first page is one fetch away.
     */
    inner class RandomArchiveFeed {
        private val _state = MutableStateFlow(PostPaginator.State())
        val state: StateFlow<PostPaginator.State> = _state.asStateFlow()

        private val started = AtomicBoolean(false)
        private val loadMutex = Mutex()
        private var shuffledPages: List<Int> = emptyList()
        private var pageIndex = 0

        fun ensureStarted() {
            if (started.compareAndSet(false, true)) loadNext()
        }

        fun refresh() {
            scope.launch(serial) {
                _state.update { it.copy(isRefreshing = it.posts.isNotEmpty()) }
                shuffledPages = emptyList()
                pageIndex = 0
                appendNext(replacing = true)
            }
        }

        fun loadNext() {
            scope.launch(serial) { appendNext(replacing = false) }
        }

        private suspend fun appendNext(replacing: Boolean) {
            if (!loadMutex.tryLock()) return
            try {
                if (shuffledPages.isEmpty()) {
                    val pageCount = archiveIndex.knownPageCount()
                    shuffledPages = if (pageCount <= 1) listOf(1) else (2..pageCount).shuffled(random)
                    pageIndex = 0
                }
                val existing = if (replacing) {
                    mutableSetOf()
                } else {
                    _state.value.posts.mapTo(mutableSetOf()) { MrUrls.canonical(it.link) }
                }
                _state.update {
                    it.copy(isLoadingMore = it.posts.isNotEmpty() && !it.isRefreshing)
                }
                while (pageIndex < shuffledPages.size) {
                    val page = shuffledPages[pageIndex]
                    val fetched = try {
                        fetchSemaphore.withPermit {
                            feedRepository.fetchFeed(MrUrls.RECENT_FEED, page)
                        }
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
                            posts = if (replacing) unique else it.posts + unique,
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
                        initialError = if (it.posts.isEmpty()) e.message ?: "Couldn't explore the archive" else it.initialError,
                        loadMoreError = if (it.posts.isNotEmpty()) e.message ?: "Couldn't load more discoveries" else null,
                    )
                }
            } finally {
                loadMutex.unlock()
            }
        }
    }

    private suspend fun prunePool() {
        val count = exploreDao.postCount()
        if (count > MAX_POOL_ROWS) exploreDao.pruneOldestPosts(count - MAX_POOL_ROWS)
    }

    private companion object {
        const val MIN_COMMENTS = 25
        const val REVEAL_STEP = 15
        const val POOL_TARGET = 80
        const val COMMENT_POOL_TARGET = 40
        const val PAGES_PER_ROUND = 4
        const val POSTS_PER_ROUND = 3
        const val COMMENTS_PER_POST = 2
        const val MAX_FILL_ROUNDS = 4
        const val MAX_POOL_ROWS = 400
    }
}
