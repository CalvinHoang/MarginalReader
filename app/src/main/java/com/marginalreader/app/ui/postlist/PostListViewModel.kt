package com.marginalreader.app.ui.postlist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.repository.FeedRepository
import com.marginalreader.app.ui.post.PostDeckHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Backs the generic post-list route (category feeds and search results). */
@HiltViewModel
class PostListViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    feedRepository: FeedRepository,
    private val deckHolder: PostDeckHolder,
) : ViewModel() {

    val title: String = checkNotNull(savedStateHandle["title"])
    private val feedUrl: String = checkNotNull(savedStateHandle["feed"])

    val paginator = PostPaginator(feedUrl, feedRepository, viewModelScope)

    /** Record the current list order so the detail screen can swipe through it. */
    fun rememberDeck() {
        deckHolder.links = paginator.state.value.posts.map { it.link }
    }
}
