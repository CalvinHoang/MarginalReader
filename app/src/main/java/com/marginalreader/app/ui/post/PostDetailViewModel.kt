package com.marginalreader.app.ui.post

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.preferences.LineSpacingOption
import com.marginalreader.app.data.preferences.ReadingPreferences
import com.marginalreader.app.data.preferences.ThemeMode
import com.marginalreader.app.data.preferences.ThemePreferences
import com.marginalreader.app.data.repository.CommentRepository
import com.marginalreader.app.data.repository.FeedRepository
import com.marginalreader.app.data.repository.ReadingStateRepository
import com.marginalreader.app.data.repository.SavedRepository
import com.marginalreader.app.domain.model.Comment
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.domain.model.countRecursive
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * One instance backs one article in the detail pager (keyed by link). The link
 * isn't known at construction — the pager [bind]s it once the page is composed —
 * so all post-dependent flows hang off [_link] rather than a constructor arg.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PostDetailViewModel @Inject constructor(
    private val feedRepository: FeedRepository,
    private val savedRepository: SavedRepository,
    private val commentRepository: CommentRepository,
    private val readingStateRepository: ReadingStateRepository,
    private val readingPreferences: ReadingPreferences,
    private val themePreferences: ThemePreferences,
) : ViewModel() {

    private val _link = MutableStateFlow<String?>(null)

    /** Sort orders matching the site's comment controls. */
    enum class CommentSort(val label: String) { TOP("Top"), NEWEST("Newest"), OLDEST("Oldest") }

    sealed interface CommentsState {
        data object Idle : CommentsState
        data object Loading : CommentsState
        data class Ready(
            val rows: List<VisibleCommentRow>,
            val total: Int,
            val allTopLevelCollapsed: Boolean,
        ) : CommentsState
        data class Error(val message: String) : CommentsState
    }

    data class SavedScrollPosition(val index: Int, val offsetPx: Int)

    private val _post = MutableStateFlow<Post?>(null)
    val post: StateFlow<Post?> = _post.asStateFlow()
    private val _isLoadingPost = MutableStateFlow(false)
    val isLoadingPost: StateFlow<Boolean> = _isLoadingPost.asStateFlow()

    private val _savedScroll = MutableStateFlow<SavedScrollPosition?>(null)
    val savedScroll: StateFlow<SavedScrollPosition?> = _savedScroll.asStateFlow()

    val textScale: StateFlow<Float> = readingPreferences.textScale
    val lineSpacing: StateFlow<LineSpacingOption> = readingPreferences.lineSpacing
    val themeMode: StateFlow<ThemeMode> = themePreferences.themeMode

    val isSaved: StateFlow<Boolean> = _link.filterNotNull()
        .flatMapLatest { savedRepository.observeIsSaved(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val savedCommentIds: StateFlow<Set<Long>> = _link.filterNotNull()
        .flatMapLatest { savedRepository.observeSavedCommentIds(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _sort = MutableStateFlow(CommentSort.TOP)
    val sort: StateFlow<CommentSort> = _sort.asStateFlow()

    private val _collapsedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _commentSearchQuery = MutableStateFlow("")
    val commentSearchQuery: StateFlow<String> = _commentSearchQuery.asStateFlow()

    private val _commentsStarted = MutableStateFlow(false)
    private val _rawComments = MutableStateFlow<List<Comment>?>(null)
    private val _commentsError = MutableStateFlow<String?>(null)

    val commentsState: StateFlow<CommentsState> =
        combine(
            _commentsStarted,
            _rawComments,
            _commentsError,
            _sort,
            combine(_collapsedIds, _commentSearchQuery, ::Pair),
        ) { started, raw, error, sort, (collapsed, query) ->
            when {
                !started -> CommentsState.Idle
                error != null -> CommentsState.Error(error)
                raw == null -> CommentsState.Loading
                else -> {
                    val sorted = raw.sortedForUi(sort)
                    val rows = CommentTreeHelper.flattenVisible(sorted, collapsed, query)
                    val topIdsWithReplies = sorted.filter { it.children.isNotEmpty() }.map { it.id }
                    val allCollapsed = topIdsWithReplies.isNotEmpty() && topIdsWithReplies.all { it in collapsed }
                    CommentsState.Ready(
                        rows = rows,
                        total = raw.countRecursive(),
                        allTopLevelCollapsed = allCollapsed,
                    )
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CommentsState.Idle)

    /** Attaches this view model to an article. Idempotent; safe to call on recomposition. */
    fun bind(link: String) {
        if (_link.value == link) return
        _link.value = link
        _post.value = null
        _isLoadingPost.value = true
        _commentsStarted.value = false
        _rawComments.value = null
        _commentsError.value = null
        _collapsedIds.value = emptySet()
        _commentSearchQuery.value = ""
        viewModelScope.launch {
            val savedState = runCatching { readingStateRepository.getState(link) }.getOrNull()
            if (savedState != null && (savedState.scrollIndex > 0 || savedState.scrollOffsetPx > 0)) {
                _savedScroll.value = SavedScrollPosition(savedState.scrollIndex, savedState.scrollOffsetPx)
            }
            _post.value = feedRepository.cachedPost(link)
                ?: feedRepository.persistedPost(link)
                ?: savedRepository.getSavedPost(link)
                ?: runCatching { feedRepository.fetchPost(link) }.getOrNull()
            _isLoadingPost.value = false
            if (_post.value != null) {
                readingStateRepository.markRead(link, isRead = true)
            }
        }
    }

    /** Loads comments lazily the first time the reader scrolls near or requests them. */
    fun ensureCommentsLoaded() {
        if (_commentsStarted.value) return
        loadComments(forceRefresh = false)
    }

    fun loadComments(forceRefresh: Boolean = false) {
        val link = _link.value ?: return
        _commentsStarted.value = true
        _commentsError.value = null
        _rawComments.value = null
        viewModelScope.launch {
            try {
                _rawComments.value = commentRepository.fetchComments(link, forceRefresh = forceRefresh)
            } catch (e: Exception) {
                _commentsError.value = e.message ?: "Couldn't load comments"
            }
        }
    }

    fun setSort(sort: CommentSort) {
        _sort.value = sort
    }

    fun setCommentSearchQuery(query: String) {
        _commentSearchQuery.value = query
    }

    fun toggleCollapse(commentId: Long) {
        _collapsedIds.update { current ->
            if (commentId in current) current - commentId else current + commentId
        }
    }

    fun toggleCollapseAll() {
        val topWithReplies = _rawComments.value.orEmpty()
            .filter { it.children.isNotEmpty() }
            .map { it.id }
            .toSet()
        if (topWithReplies.isEmpty()) return
        _collapsedIds.update { current ->
            if (topWithReplies.all { it in current }) current - topWithReplies else current + topWithReplies
        }
    }

    fun saveScrollPosition(index: Int, offsetPx: Int) {
        val link = _link.value ?: return
        viewModelScope.launch {
            readingStateRepository.saveScrollPosition(link, index, offsetPx)
        }
    }

    fun setTextScale(scale: Float) = readingPreferences.setTextScale(scale)

    fun setLineSpacing(option: LineSpacingOption) = readingPreferences.setLineSpacing(option)

    fun setThemeMode(mode: ThemeMode) = themePreferences.setThemeMode(mode)

    fun toggleSave() {
        viewModelScope.launch {
            _post.value?.let { savedRepository.toggleSaved(it) }
        }
    }

    fun toggleSaveComment(comment: Comment) {
        viewModelScope.launch {
            _post.value?.let { savedRepository.toggleSavedComment(it, comment) }
        }
    }

    private fun List<Comment>.sortedForUi(sort: CommentSort): List<Comment> {
        val comparator = when (sort) {
            CommentSort.TOP -> compareByDescending<Comment> { it.voteTotal }
            CommentSort.NEWEST -> compareByDescending { it.date ?: LocalDateTime.MIN }
            CommentSort.OLDEST -> compareBy { it.date ?: LocalDateTime.MAX }
        }
        fun sortLevel(comments: List<Comment>): List<Comment> =
            comments.sortedWith(comparator).map { it.copy(children = sortLevel(it.children)) }
        return sortLevel(this)
    }
}
