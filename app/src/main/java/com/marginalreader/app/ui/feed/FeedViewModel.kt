package com.marginalreader.app.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.data.repository.FeedRepository
import com.marginalreader.app.ui.post.PostDeckHolder
import com.marginalreader.app.ui.postlist.PostPaginator
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class FeedViewModel @Inject constructor(
    feedRepository: FeedRepository,
    private val deckHolder: PostDeckHolder,
) : ViewModel() {

    val paginator = PostPaginator(MrUrls.RECENT_FEED, feedRepository, viewModelScope)

    /** Record the current feed order so the detail screen can swipe through it. */
    fun rememberDeck() {
        deckHolder.links = paginator.state.value.posts.map { it.link }
    }
}
