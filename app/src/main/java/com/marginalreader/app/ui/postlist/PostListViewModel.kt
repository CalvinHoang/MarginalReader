package com.marginalreader.app.ui.postlist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.repository.FeedRepository
import com.marginalreader.app.data.repository.ReadingStateRepository
import com.marginalreader.app.data.repository.SavedRepository
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.ui.post.PostDeckHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Backs the generic post-list route (category feeds and search results). */
@HiltViewModel
class PostListViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    feedRepository: FeedRepository,
    private val readingStateRepository: ReadingStateRepository,
    private val savedRepository: SavedRepository,
    private val deckHolder: PostDeckHolder,
) : ViewModel() {

    val title: String = checkNotNull(savedStateHandle["title"])
    private val feedUrl: String = checkNotNull(savedStateHandle["feed"])

    val paginator = PostPaginator(feedUrl, feedRepository, viewModelScope)

    val readUrls: StateFlow<Set<String>> = readingStateRepository.observeReadUrls()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val savedIds: StateFlow<Set<String>> = savedRepository.observeSavedIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun toggleSaved(post: Post) {
        viewModelScope.launch { savedRepository.toggleSaved(post) }
    }

    fun setRead(link: String, isRead: Boolean) {
        viewModelScope.launch { readingStateRepository.markRead(link, isRead) }
    }

    /** Record the current list order so the detail screen can swipe through it. */
    fun rememberDeck(anchorLink: String) {
        deckHolder.setBounded(paginator.state.value.posts.map { it.link }, anchorLink)
    }
}
