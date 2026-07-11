package com.marginalreader.app.ui.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.repository.SavedRepository
import com.marginalreader.app.domain.model.SavedItem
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

    val items: StateFlow<List<SavedItem>?> = savedRepository.observeSavedItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun unsave(id: String) {
        viewModelScope.launch { savedRepository.unsave(id) }
    }

    /** Record the current saved post order so the detail screen can swipe through it. */
    fun rememberDeck() {
        deckHolder.links = items.value.orEmpty().mapNotNull { it.post?.link }
    }
}
