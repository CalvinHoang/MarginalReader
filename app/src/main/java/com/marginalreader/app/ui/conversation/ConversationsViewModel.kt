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
class ConversationsViewModel @Inject constructor(
    private val repository: ConversationRepository,
) : ViewModel() {
    data class State(
        val episodes: List<ConversationEpisode> = emptyList(),
        val isLoading: Boolean = true,
        val error: String? = null,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = State()
        viewModelScope.launch {
            try {
                _state.value = State(episodes = repository.fetchLatest(), isLoading = false)
            } catch (e: Exception) {
                _state.value = State(isLoading = false, error = e.message ?: "Couldn't load Conversations")
            }
        }
    }
}
