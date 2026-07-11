package com.marginalreader.app.ui.conversation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.repository.ConversationRepository
import com.marginalreader.app.domain.model.ConversationEpisode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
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
        val isRefreshing: Boolean = false,
        val error: String? = null,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()
    private var refreshJob: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        refreshJob?.cancel()
        val previousEpisodes = _state.value.episodes
        _state.value = _state.value.copy(
            isLoading = previousEpisodes.isEmpty(),
            isRefreshing = previousEpisodes.isNotEmpty(),
            error = null,
        )
        refreshJob = viewModelScope.launch {
            try {
                _state.value = State(episodes = repository.fetchLatest(), isLoading = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = if (previousEpisodes.isEmpty()) {
                    State(isLoading = false, error = e.message ?: "Couldn't load Conversations")
                } else {
                    State(episodes = previousEpisodes, isLoading = false)
                }
            }
        }
    }
}
