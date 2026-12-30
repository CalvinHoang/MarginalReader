package com.marginalreader.app.ui.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.repository.CategoryRepository
import com.marginalreader.app.data.repository.ExploreRepository
import com.marginalreader.app.data.repository.ReadingStateRepository
import com.marginalreader.app.data.repository.SavedRepository
import com.marginalreader.app.domain.model.Category
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.ui.post.PostDeckHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ExploreViewModel @Inject constructor(
    categoryRepository: CategoryRepository,
    exploreRepository: ExploreRepository,
    private val readingStateRepository: ReadingStateRepository,
    private val savedRepository: SavedRepository,
    private val deckHolder: PostDeckHolder,
) : ViewModel() {
    data class CategoryState(
        val categories: List<Category> = emptyList(),
        val isLoading: Boolean = true,
    )

    private val _categoryState = MutableStateFlow(CategoryState())
    val categoryState: StateFlow<CategoryState> = _categoryState.asStateFlow()

    val readUrls: StateFlow<Set<String>> = readingStateRepository.observeReadUrls()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val savedIds: StateFlow<Set<String>> = savedRepository.observeSavedIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    // Explore content lives in the app-scoped repository so it survives tab
    // switches and loads on demand when the reader opens Explore.
    val archive = exploreRepository.archive
    val topPosts = exploreRepository.topPosts
    val topComments = exploreRepository.topComments

    init {
        exploreRepository.warmUp()
        viewModelScope.launch {
            _categoryState.value = CategoryState(
                categories = categoryRepository.fetchCategories(),
                isLoading = false,
            )
        }
    }

    fun toggleSaved(post: Post) {
        viewModelScope.launch { savedRepository.toggleSaved(post) }
    }

    fun setRead(link: String, isRead: Boolean) {
        viewModelScope.launch { readingStateRepository.markRead(link, isRead) }
    }

    fun rememberArchiveDeck(anchorLink: String) {
        deckHolder.setBounded(archive.state.value.posts.map { it.link }, anchorLink)
    }

    fun rememberTopPostsDeck(anchorLink: String) {
        deckHolder.setBounded(topPosts.state.value.posts.map { it.link }, anchorLink)
    }

    fun rememberTopCommentsDeck(anchorLink: String) {
        deckHolder.setBounded(topComments.state.value.comments.map { it.post.link }.distinct(), anchorLink)
    }
}
