package com.marginalreader.app.ui.post

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.repository.CommentRepository
import com.marginalreader.app.data.repository.FeedRepository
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
) : ViewModel() {

    private val _link = MutableStateFlow<String?>(null)

    /** Sort orders matching the site's comment controls. */
    enum class CommentSort(val label: String) { TOP("Top"), NEWEST("Newest"), OLDEST("Oldest") }

    sealed interface CommentsState {
        data object Loading : CommentsState
        data class Ready(val comments: List<Comment>, val total: Int) : CommentsState
        data class Error(val message: String) : CommentsState
    }

    private val _post = MutableStateFlow<Post?>(null)
    val post: StateFlow<Post?> = _post.asStateFlow()
    private val _isLoadingPost = MutableStateFlow(false)
    val isLoadingPost: StateFlow<Boolean> = _isLoadingPost.asStateFlow()

    val isSaved: StateFlow<Boolean> = _link.filterNotNull()
        .flatMapLatest { savedRepository.observeIsSaved(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val savedCommentIds: StateFlow<Set<Long>> = _link.filterNotNull()
        .flatMapLatest { savedRepository.observeSavedCommentIds(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _sort = MutableStateFlow(CommentSort.TOP)
    val sort: StateFlow<CommentSort> = _sort.asStateFlow()

    private val _rawComments = MutableStateFlow<List<Comment>?>(null)
    private val _commentsError = MutableStateFlow<String?>(null)

    val commentsState: StateFlow<CommentsState> =
        combine(_rawComments, _commentsError, _sort) { raw, error, sort ->
            when {
                error != null -> CommentsState.Error(error)
                raw == null -> CommentsState.Loading
                else -> CommentsState.Ready(raw.sortedForUi(sort), raw.countRecursive())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CommentsState.Loading)

    /** Attaches this view model to an article. Idempotent; safe to call on recomposition. */
    fun bind(link: String) {
        if (_link.value == link) return
        _link.value = link
        _post.value = null
        _isLoadingPost.value = true
        viewModelScope.launch {
            _post.value = feedRepository.cachedPost(link)
                ?: savedRepository.getSavedPost(link)
                ?: runCatching { feedRepository.fetchPost(link) }.getOrNull()
            _isLoadingPost.value = false
        }
        loadComments()
    }

    fun loadComments() {
        val link = _link.value ?: return
        _commentsError.value = null
        _rawComments.value = null
        viewModelScope.launch {
            try {
                _rawComments.value = commentRepository.fetchComments(link)
            } catch (e: Exception) {
                _commentsError.value = e.message ?: "Couldn't load comments"
            }
        }
    }

    fun setSort(sort: CommentSort) {
        _sort.value = sort
    }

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
