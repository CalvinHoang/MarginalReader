package com.marginalreader.app.ui.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.repository.SavedRepository
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.ui.post.PostDeckHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SavedViewModel @Inject constructor(
    private val savedRepository: SavedRepository,
    private val deckHolder: PostDeckHolder,
) : ViewModel() {

    val posts: StateFlow<List<Post>?> = savedRepository.observeSavedPosts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun unsave(link: String) {
        viewModelScope.launch { savedRepository.unsave(link) }
    }

    /** Record the current saved order so the detail screen can swipe through it. */
    fun rememberDeck() {
        deckHolder.links = posts.value.orEmpty().map { it.link }
    }
}
