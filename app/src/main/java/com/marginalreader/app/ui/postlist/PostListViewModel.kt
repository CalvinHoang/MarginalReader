package com.marginalreader.app.ui.postlist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.repository.FeedRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Backs the generic post-list route (category feeds and search results). */
@HiltViewModel
class PostListViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    feedRepository: FeedRepository,
) : ViewModel() {

    val title: String = checkNotNull(savedStateHandle["title"])
    private val feedUrl: String = checkNotNull(savedStateHandle["feed"])

    val paginator = PostPaginator(feedUrl, feedRepository, viewModelScope)
}
