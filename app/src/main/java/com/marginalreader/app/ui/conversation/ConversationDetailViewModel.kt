package com.marginalreader.app.ui.conversation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.preferences.LineSpacingOption
import com.marginalreader.app.data.preferences.ReadingPreferences
import com.marginalreader.app.data.preferences.ThemeMode
import com.marginalreader.app.data.preferences.ThemePreferences
import com.marginalreader.app.data.repository.ConversationRepository
import com.marginalreader.app.data.repository.ReadingStateRepository
import com.marginalreader.app.data.repository.SavedRepository
import com.marginalreader.app.domain.model.ConversationEpisode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ConversationDetailViewModel @Inject constructor(
    private val repository: ConversationRepository,
    private val savedRepository: SavedRepository,
    private val readingStateRepository: ReadingStateRepository,
    private val readingPreferences: ReadingPreferences,
    private val themePreferences: ThemePreferences,
) : ViewModel() {
    sealed interface State {
        data object Loading : State
        data class Ready(val episode: ConversationEpisode) : State
        data class Error(val message: String) : State
    }

    data class SavedScrollPosition(val index: Int, val offsetPx: Int)

    private val _url = MutableStateFlow<String?>(null)
    private val _state = MutableStateFlow<State>(State.Loading)
    val state: StateFlow<State> = _state.asStateFlow()

    private val _savedScroll = MutableStateFlow<SavedScrollPosition?>(null)
    val savedScroll: StateFlow<SavedScrollPosition?> = _savedScroll.asStateFlow()

    val isSaved: StateFlow<Boolean> = _url.filterNotNull()
        .flatMapLatest { savedRepository.observeIsSaved(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val textScale: StateFlow<Float> = readingPreferences.textScale
    val lineSpacing: StateFlow<LineSpacingOption> = readingPreferences.lineSpacing
    val themeMode: StateFlow<ThemeMode> = themePreferences.themeMode

    fun bind(url: String) {
        if (_url.value == url) return
        _url.value = url
        _state.value = State.Loading
        viewModelScope.launch {
            val savedState = runCatching { readingStateRepository.getState(url) }.getOrNull()
            if (savedState != null && (savedState.scrollIndex > 0 || savedState.scrollOffsetPx > 0)) {
                _savedScroll.value = SavedScrollPosition(savedState.scrollIndex, savedState.scrollOffsetPx)
            }
            try {
                val episode = repository.fetchEpisode(url)
                _state.value = State.Ready(episode)
                readingStateRepository.markRead(url, isRead = true)
            } catch (e: Exception) {
                _state.value = State.Error(e.message ?: "Couldn't load episode")
            }
        }
    }

    fun toggleSave() {
        val episode = (_state.value as? State.Ready)?.episode ?: return
        viewModelScope.launch { savedRepository.toggleSavedConversation(episode) }
    }

    fun saveScrollPosition(index: Int, offsetPx: Int) {
        val url = _url.value ?: return
        viewModelScope.launch {
            readingStateRepository.saveScrollPosition(url, index, offsetPx)
        }
    }

    fun setTextScale(scale: Float) = readingPreferences.setTextScale(scale)

    fun setLineSpacing(option: LineSpacingOption) = readingPreferences.setLineSpacing(option)

    fun setThemeMode(mode: ThemeMode) = themePreferences.setThemeMode(mode)
}
