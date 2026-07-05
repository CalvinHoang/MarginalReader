package com.marginalreader.app.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.repository.FeedRepository
import com.marginalreader.app.data.repository.SavedRepository
import com.marginalreader.app.domain.model.FeedView
import com.marginalreader.app.domain.model.Post
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FeedViewModel @Inject constructor(
    private val feedRepository: FeedRepository,
    savedRepository: SavedRepository,
) : ViewModel() {

    sealed interface UiState {
        data object Loading : UiState
        data class Ready(val posts: List<Post>) : UiState
        data class Error(val message: String) : UiState
    }

    val views: StateFlow<List<FeedView>> = savedRepository.observeViews()
        .map { saved -> listOf(FeedView.Recent) + saved }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), listOf(FeedView.Recent))

    private val _selectedView = MutableStateFlow(FeedView.Recent)
    val selectedView: StateFlow<FeedView> = _selectedView.asStateFlow()

    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun select(view: FeedView) {
        if (_selectedView.value != view) {
            _selectedView.value = view
            refresh()
        }
    }

    fun refresh() {
        val view = _selectedView.value
        _state.value = UiState.Loading
        viewModelScope.launch {
            _state.value = try {
                UiState.Ready(feedRepository.fetchFeed(view.feedUrl))
            } catch (e: Exception) {
                UiState.Error(e.message ?: "Couldn't load the feed")
            }
        }
    }
}
