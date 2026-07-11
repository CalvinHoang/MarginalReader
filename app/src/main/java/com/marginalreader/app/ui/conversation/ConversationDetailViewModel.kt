package com.marginalreader.app.ui.conversation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.repository.ConversationRepository
import com.marginalreader.app.domain.model.ConversationEpisode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ConversationDetailViewModel @Inject constructor(
    private val repository: ConversationRepository,
) : ViewModel() {
    sealed interface State {
        data object Loading : State
        data class Ready(val episode: ConversationEpisode) : State
        data class Error(val message: String) : State
    }

    private val _state = MutableStateFlow<State>(State.Loading)
    val state: StateFlow<State> = _state.asStateFlow()
    private var boundUrl: String? = null

    fun bind(url: String) {
        if (boundUrl == url) return
        boundUrl = url
        _state.value = State.Loading
        viewModelScope.launch {
            try {
                _state.value = State.Ready(repository.fetchEpisode(url))
            } catch (e: Exception) {
                _state.value = State.Error(e.message ?: "Couldn't load episode")
            }
        }
    }
}
