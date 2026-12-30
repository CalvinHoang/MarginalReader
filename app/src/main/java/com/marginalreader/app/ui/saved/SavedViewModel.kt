package com.marginalreader.app.ui.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.repository.SavedRepository
import com.marginalreader.app.domain.model.SavedItem
import com.marginalreader.app.domain.model.SavedItemType
import com.marginalreader.app.ui.post.PostDeckHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SavedFilter(val label: String) {
    ALL("All"),
    POSTS("Posts"),
    COMMENTS("Comments"),
    CONVERSATIONS("Conversations"),
}

@HiltViewModel
class SavedViewModel @Inject constructor(
    private val savedRepository: SavedRepository,
    private val deckHolder: PostDeckHolder,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filter = MutableStateFlow(SavedFilter.ALL)
    val filter: StateFlow<SavedFilter> = _filter.asStateFlow()

    val allItems: StateFlow<List<SavedItem>?> = savedRepository.observeSavedItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val items: StateFlow<List<SavedItem>?> = combine(
        allItems,
        _searchQuery,
        _filter,
    ) { saved, query, filter ->
        if (saved == null) return@combine null
        val byType = when (filter) {
            SavedFilter.ALL -> saved
            SavedFilter.POSTS -> saved.filter { it.type == SavedItemType.POST }
            SavedFilter.COMMENTS -> saved.filter { it.type == SavedItemType.COMMENT }
            SavedFilter.CONVERSATIONS -> saved.filter { it.type == SavedItemType.CONVERSATION }
        }
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) {
            byType
        } else {
            byType.filter { item ->
                item.title.lowercase().contains(needle) ||
                    item.author.lowercase().contains(needle) ||
                    item.parentTitle.lowercase().contains(needle) ||
                    item.excerpt.lowercase().contains(needle) ||
                    item.contentHtml.lowercase().contains(needle)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: SavedFilter) {
        _filter.value = filter
    }

    fun unsave(id: String) {
        viewModelScope.launch { savedRepository.unsave(id) }
    }

    /** Record the current filtered saved post order so the detail screen can swipe through it. */
    fun rememberDeck() {
        deckHolder.links = items.value.orEmpty()
            .filter { !it.isCwtEpisode }
            .mapNotNull { it.post?.link }
    }
}
