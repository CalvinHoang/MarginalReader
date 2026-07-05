package com.marginalreader.app.ui.views

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.data.repository.SavedRepository
import com.marginalreader.app.domain.model.FeedView
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ManageViewsViewModel @Inject constructor(
    private val savedRepository: SavedRepository,
) : ViewModel() {

    /** The kinds of saved views the site's feed URLs support. */
    enum class ViewType(val label: String, val hint: String) {
        CATEGORY("Category", "Category slug, e.g. economics"),
        AUTHOR("Author", "Author slug, e.g. tyler-cowen"),
        SEARCH("Search", "Search terms"),
    }

    val views: StateFlow<List<FeedView>> = savedRepository.observeViews()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(type: ViewType, term: String, label: String) {
        val cleanTerm = term.trim()
        if (cleanTerm.isEmpty()) return
        val feedUrl = when (type) {
            ViewType.CATEGORY -> MrUrls.categoryFeed(cleanTerm)
            ViewType.AUTHOR -> MrUrls.authorFeed(cleanTerm)
            ViewType.SEARCH -> MrUrls.searchFeed(cleanTerm)
        }
        val finalLabel = label.trim().ifEmpty { defaultLabel(type, cleanTerm) }
        viewModelScope.launch { savedRepository.addView(finalLabel, feedUrl) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { savedRepository.deleteView(id) }
    }

    private fun defaultLabel(type: ViewType, term: String): String = when (type) {
        ViewType.SEARCH -> "“$term”"
        else -> term
            .replace('-', ' ')
            .split(' ')
            .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
    }
}
