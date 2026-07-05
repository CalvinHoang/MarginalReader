package com.marginalreader.app.ui.post

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Resolves the deck of articles the detail pager swipes through. The route carries
 * the tapped post's [startLink]; the [PostDeckHolder] carries the full list it came
 * from. If the deck doesn't contain the tapped link (e.g. the post was opened from
 * a deep link with no browsing context), fall back to a single-article deck.
 */
@HiltViewModel
class PostPagerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    deckHolder: PostDeckHolder,
) : ViewModel() {

    private val startLink: String = checkNotNull(savedStateHandle["link"])

    val links: List<String> =
        deckHolder.links.takeIf { startLink in it } ?: listOf(startLink)

    val startIndex: Int = links.indexOf(startLink).coerceAtLeast(0)
}
