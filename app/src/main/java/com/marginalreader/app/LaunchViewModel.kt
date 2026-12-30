package com.marginalreader.app

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.data.repository.FeedRepository
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.feed.MarginalFeedProvider
import com.marginalreader.app.ui.navigation.Routes
import com.marginalreader.app.ui.post.PostDeckHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Where the app starts. Something opened from outside (the home screen, a notification) is
 * the start itself rather than a screen on top of the front page, so one Back returns to
 * where the reader came from.
 */
@HiltViewModel
class LaunchViewModel @Inject constructor(
    private val saved: SavedStateHandle,
    private val feedRepository: FeedRepository,
    private val deckHolder: PostDeckHolder,
) : ViewModel() {

    /**
     * [route] is null for the front page. A new [serial] means a new back stack.
     * [missed] is set when the front page stands in for a post that couldn't be found.
     */
    data class Launch(val serial: Int, val route: String?, val missed: Boolean = false)

    private val _launch = MutableStateFlow<Launch?>(Launch(saved[KEY_SERIAL] ?: 0, saved[KEY_ROUTE]))

    /** Null while a post is being looked up. */
    val launch: StateFlow<Launch?> = _launch.asStateFlow()

    private var serial = saved[KEY_SERIAL] ?: 0
    private var lookup: Job? = null

    fun openPost(link: String) {
        lookup?.cancel()
        start(Routes.post(link))
    }

    fun openConversation(url: String) {
        lookup?.cancel()
        start(Routes.conversation(url))
    }

    /** The app was opened as an app: leave an article behind, but not the reader's own place. */
    fun openFrontPage() {
        val current = _launch.value
        if (current != null && current.route == null) return
        lookup?.cancel()
        start(null)
    }

    /** The home screen only knows a post by its number, so find the post it stands for. */
    fun openPostId(id: Long) {
        lookup?.cancel()
        _launch.value = null
        lookup = viewModelScope.launch {
            val posts = find(id)
            val target = posts.firstOrNull { MarginalFeedProvider.stablePostId(it.link) == id }
            if (target == null) {
                start(null, missed = true)
            } else {
                deckHolder.setBounded(posts.map { it.link }, target.link)
                start(Routes.post(target.link))
            }
        }
    }

    /** The stored posts if they include [id], otherwise the site's latest pages. */
    private suspend fun find(id: Long): List<Post> {
        fun List<Post>.hasTarget() = any { MarginalFeedProvider.stablePostId(it.link) == id }
        val cached = runCatching { feedRepository.loadCachedRecentFeed() }.getOrDefault(emptyList())
        if (cached.hasTarget()) return cached
        var fetched = emptyList<Post>()
        for (page in 1..LOOKUP_PAGES) {
            val next = try {
                feedRepository.fetchFeed(MrUrls.RECENT_FEED, page)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                break
            }
            fetched = (fetched + next).distinctBy { it.link }
            if (fetched.hasTarget()) return fetched
        }
        return emptyList()
    }

    private fun start(route: String?, missed: Boolean = false) {
        serial++
        saved[KEY_SERIAL] = serial
        saved[KEY_ROUTE] = route
        _launch.value = Launch(serial, route, missed)
    }

    private companion object {
        const val KEY_SERIAL = "launch_serial"
        const val KEY_ROUTE = "launch_route"
        const val LOOKUP_PAGES = 4
    }
}
