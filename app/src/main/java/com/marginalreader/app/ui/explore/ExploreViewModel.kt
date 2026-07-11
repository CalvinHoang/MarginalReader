package com.marginalreader.app.ui.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.repository.CategoryRepository
import com.marginalreader.app.data.repository.CommentRepository
import com.marginalreader.app.data.repository.FeedRepository
import com.marginalreader.app.domain.model.Category
import com.marginalreader.app.ui.post.PostDeckHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ExploreViewModel @Inject constructor(
    categoryRepository: CategoryRepository,
    feedRepository: FeedRepository,
    commentRepository: CommentRepository,
    private val deckHolder: PostDeckHolder,
) : ViewModel() {
    data class CategoryState(
        val categories: List<Category> = emptyList(),
        val isLoading: Boolean = true,
    )

    private val _categoryState = MutableStateFlow(CategoryState())
    val categoryState: StateFlow<CategoryState> = _categoryState.asStateFlow()

    val archive = RandomArchivePaginator(feedRepository, viewModelScope)
    val topPosts = TopPostsPaginator(feedRepository, viewModelScope)
    val topComments = TopCommentsPaginator(feedRepository, commentRepository, viewModelScope)

    init {
        viewModelScope.launch {
            _categoryState.value = CategoryState(
                categories = categoryRepository.fetchCategories(),
                isLoading = false,
            )
        }
    }

    fun rememberArchiveDeck() {
        deckHolder.links = archive.state.value.posts.map { it.link }
    }

    fun rememberTopPostsDeck() {
        deckHolder.links = topPosts.state.value.posts.map { it.link }
    }

    fun rememberTopCommentsDeck() {
        deckHolder.links = topComments.state.value.comments.map { it.post.link }.distinct()
    }
}
