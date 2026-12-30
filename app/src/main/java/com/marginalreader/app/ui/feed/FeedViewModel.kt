package com.marginalreader.app.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.data.repository.FeedRepository
import com.marginalreader.app.data.repository.ReadingStateRepository
import com.marginalreader.app.data.repository.SavedRepository
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.ui.post.PostDeckHolder
import com.marginalreader.app.ui.postlist.PostPaginator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FeedViewModel @Inject constructor(
    feedRepository: FeedRepository,
    private val readingStateRepository: ReadingStateRepository,
    private val savedRepository: SavedRepository,
    private val deckHolder: PostDeckHolder,
) : ViewModel() {

    val paginator = PostPaginator(
        feedUrl = MrUrls.RECENT_FEED,
        feedRepository = feedRepository,
        scope = viewModelScope,
        loadCached = feedRepository::loadCachedRecentFeed,
        loadLastCachedAt = feedRepository::lastFeedRefreshEpochMs,
        persistPosts = feedRepository::persistRecentFeed,
    )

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

    /** Record the current feed order so the detail screen can swipe through it. */
    fun rememberDeck(anchorLink: String) {
        deckHolder.setBounded(paginator.state.value.posts.map { it.link }, anchorLink)
    }
}
