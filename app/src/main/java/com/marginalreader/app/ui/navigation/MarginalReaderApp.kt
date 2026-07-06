package com.marginalreader.app.ui.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.ui.explore.ExploreScreen
import com.marginalreader.app.ui.feed.FeedScreen
import com.marginalreader.app.ui.post.PostDetailScreen
import com.marginalreader.app.ui.postlist.PostListScreen
import com.marginalreader.app.ui.saved.SavedScreen
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val FEED = "feed"
    const val EXPLORE = "explore"
    const val SAVED = "saved"
    const val POST = "post/{link}"
    const val POSTS = "posts?feed={feed}&title={title}"
    fun post(link: String) = "post/${Uri.encode(link)}"
    fun posts(feedUrl: String, title: String) =
        "posts?feed=${Uri.encode(feedUrl)}&title=${Uri.encode(title)}"
}

private data class BottomTab(val route: String, val label: String, val icon: ImageVector)

private val bottomTabs = listOf(
    BottomTab(Routes.FEED, "Feed", Icons.Filled.Home),
    BottomTab(Routes.EXPLORE, "Explore", Icons.Filled.Search),
    BottomTab(Routes.SAVED, "Saved", Icons.Filled.Bookmark),
)

@Composable
fun MarginalReaderApp() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
    ) {
        composable(Routes.HOME) {
            HomeTabs(
                onOpenPost = { link -> navController.navigate(Routes.post(link)) },
                onOpenCategory = { label, slug ->
                    navController.navigate(Routes.posts(MrUrls.categoryFeed(slug), label))
                },
                onSearch = { query ->
                    navController.navigate(Routes.posts(MrUrls.searchFeed(query), "“$query”"))
                },
            )
        }
        composable(
            route = Routes.POSTS,
            arguments = listOf(
                navArgument("feed") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType },
            ),
        ) {
            PostListScreen(
                onBack = { navController.popBackStack() },
                onOpenPost = { link -> navController.navigate(Routes.post(link)) },
            )
        }
        composable(
            route = Routes.POST,
            arguments = listOf(navArgument("link") { type = NavType.StringType }),
        ) {
            PostDetailScreen(onBack = { navController.popBackStack() })
        }
    }
}

/**
 * The three primary tabs as a swipeable [HorizontalPager]: swipe left/right between
 * Feed, Explore, and Saved. The bottom navigation bar reflects and drives the
 * pager, and slides away as the reader scrolls down into content — scrolling back
 * up (or switching tabs) brings it back.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeTabs(
    onOpenPost: (String) -> Unit,
    onOpenCategory: (label: String, slug: String) -> Unit,
    onSearch: (String) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { bottomTabs.size })
    val scope = rememberCoroutineScope()
    var barVisible by remember { mutableStateOf(true) }

    // Landing on a new tab always reveals the bar so it can't get stranded off-screen.
    LaunchedEffect(pagerState.currentPage) { barVisible = true }

    // Reveal the bar when the reader scrolls back up, hide it as they scroll down.
    val hideOnScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -SCROLL_REVEAL_THRESHOLD) barVisible = false
                else if (available.y > SCROLL_REVEAL_THRESHOLD) barVisible = true
                return Offset.Zero
            }
        }
    }

    Scaffold(
        // Top insets are handled per-screen (TopAppBars / MrHeader draw behind the
        // status bar); the Scaffold only reserves space for the bottom bar.
        contentWindowInsets = WindowInsets(0.dp),
        bottomBar = {
            AnimatedVisibility(
                visible = barVisible,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
            ) {
                NavigationBar {
                    bottomTabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = pagerState.currentPage == index,
                            onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .padding(innerPadding)
                .nestedScroll(hideOnScroll),
        ) { page ->
            when (bottomTabs[page].route) {
                Routes.FEED -> FeedScreen(onOpenPost = onOpenPost)
                Routes.EXPLORE -> ExploreScreen(
                    onSearch = onSearch,
                    onOpenCategory = onOpenCategory,
                    onOpenPost = onOpenPost,
                )
                Routes.SAVED -> SavedScreen(onOpenPost = onOpenPost)
            }
        }
    }
}

// Ignore sub-pixel scroll jitter so the bar doesn't flicker while settling.
private const val SCROLL_REVEAL_THRESHOLD = 1f
