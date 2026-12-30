package com.marginalreader.app

import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.feed.MarginalFeedProvider
import com.marginalreader.app.feed.MarginalFeedProviderEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

/** A post tapped on the home screen opens by itself, and one Back leaves the app. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class OpenFromHomeScreenTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val first = post("first-post", "The first post")
    private val second = post("second-post", "The second post")

    private fun post(slug: String, title: String) = Post(
        link = "https://marginalrevolution.com/marginalrevolution/2026/12/$slug.html",
        title = title, author = "Tyler Cowen", publishedAt = null, excerpt = "Words",
        contentHtml = "<p>Words of $title</p>", categories = emptyList(), commentCount = 3,
    )

    private fun intent(id: Long? = null) = Intent(context, MainActivity::class.java)
        .apply { if (id != null) putExtra(MainActivity.EXTRA_OPEN_POST_ID, id) }

    private fun shows(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    private fun frontPageIsThere() = compose.onAllNodesWithContentDescription("Explore").fetchSemanticsNodes().isNotEmpty()

    @Before
    fun storePosts(): Unit = runBlocking {
        EntryPointAccessors.fromApplication(context, MarginalFeedProviderEntryPoint::class.java)
            .feedRepository().persistRecentFeed(listOf(first, second), notifyFeedProvider = false)
    }

    @Test
    fun opensThePostWithoutTheFrontPageAndBackLeaves() {
        ActivityScenario.launch<MainActivity>(intent(MarginalFeedProvider.stablePostId(second.link))).use { scenario ->
            compose.waitUntil(20_000) {
                assertFalse("front page flashed", frontPageIsThere())
                shows("The second post")
            }
            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed(); assertTrue(it.isFinishing) }
        }
    }

    @Test
    fun aTapWhileTheAppIsOpenReplacesWhatWasThere() {
        ActivityScenario.launch<MainActivity>(intent()).use { scenario ->
            compose.waitUntil(20_000) { frontPageIsThere() }
            scenario.onActivity { it.callOnNewIntent(intent(MarginalFeedProvider.stablePostId(first.link))) }
            compose.waitUntil(20_000) { shows("Words of The first post") }
            assertFalse(frontPageIsThere())
            compose.onNodeWithContentDescription("Back").performClick()
            compose.waitForIdle()
            scenario.onActivity { assertTrue(it.isFinishing) }
        }
    }

    @Test
    fun openingTheAppItselfLeavesTheArticle() {
        ActivityScenario.launch<MainActivity>(intent(MarginalFeedProvider.stablePostId(first.link))).use { scenario ->
            compose.waitUntil(20_000) { shows("Words of The first post") }
            scenario.onActivity { it.callOnNewIntent(intent()) }
            compose.waitUntil(20_000) { frontPageIsThere() }
        }
    }

    @Test
    fun saysSoWhenThePostIsGone() {
        ActivityScenario.launch<MainActivity>(intent(42L)).use {
            compose.waitUntil(30_000) { frontPageIsThere() }
            shadowOf(Looper.getMainLooper()).idle()
            assertTrue(ShadowToast.getTextOfLatestToast().startsWith("Couldn't find that post"))
        }
    }
}

private fun MainActivity.callOnNewIntent(intent: Intent) =
    MainActivity::class.java.getDeclaredMethod("onNewIntent", Intent::class.java)
        .apply { isAccessible = true }.invoke(this, intent)
