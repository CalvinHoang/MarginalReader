package com.marginalreader.app.ui.navigation

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.ui.about.AboutScreen
import com.marginalreader.app.ui.conversation.ConversationDetailScreen
import com.marginalreader.app.ui.conversation.ConversationsScreen
import com.marginalreader.app.ui.explore.ExploreScreen
import com.marginalreader.app.ui.feed.FeedScreen
import com.marginalreader.app.ui.post.PostDetailScreen
import com.marginalreader.app.ui.postlist.PostListScreen
import com.marginalreader.app.ui.saved.SavedScreen
import com.marginalreader.app.ui.settings.SettingsScreen
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val FEED = "feed"
    const val EXPLORE = "explore"
    const val CONVERSATIONS = "conversations"
    const val SAVED = "saved"
    const val POST = "post/{link}"
    const val CONVERSATION = "conversation/{url}"
    const val POSTS = "posts?feed={feed}&title={title}"
    const val ABOUT = "about"
    const val SETTINGS = "settings"
    fun post(link: String) = "post/${Uri.encode(link)}"
    fun conversation(url: String) = "conversation/${Uri.encode(url)}"
    fun posts(feedUrl: String, title: String) =
        "posts?feed=${Uri.encode(feedUrl)}&title=${Uri.encode(title)}"
}

private fun searchPostsRoute(query: String): String =
    Routes.posts(MrUrls.searchFeed(query), MrUrls.searchTitle(query))

private data class BottomTab(val route: String, val label: String, val icon: ImageVector)

private val bottomTabs = listOf(
    BottomTab(Routes.FEED, "Feed", Icons.Filled.Home),
    BottomTab(Routes.EXPLORE, "Explore", Icons.Filled.Search),
    BottomTab(Routes.CONVERSATIONS, "Conversations", Icons.Filled.PlayCircleOutline),
    BottomTab(Routes.SAVED, "Saved", Icons.Filled.Bookmark),
)

/**
 * [startRoute] is the article or episode the app was opened to show, or null for the front
 * page. Leaving a start route calls [onExit]: there is nothing of ours to go back to.
 */
@Composable
fun MarginalReaderApp(startRoute: String?, onExit: () -> Unit) {
    val navController = rememberNavController()
    val onBack: () -> Unit = {
        // Ignores a second tap while the first is still animating.
        if (navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
            if (navController.previousBackStackEntry == null) onExit() else navController.popBackStack()
        }
    }

    // Android would only move a finished article to the background, and the app icon would
    // then keep coming back to it. The NavHost's own handler runs first while it has a stack.
    BackHandler(enabled = startRoute != null, onBack = onExit)

    NavHost(
        navController = navController,
        startDestination = startRoute ?: Routes.HOME,
    ) {
        composable(Routes.HOME) {
            HomeTabs(
                onOpenPost = { link -> navController.navigate(Routes.post(link)) },
                onOpenConversation = { url -> navController.navigate(Routes.conversation(url)) },
                onOpenCategory = { label, slug ->
                    navController.navigate(Routes.posts(MrUrls.categoryFeed(slug), label))
                },
                onSearch = { query -> navController.navigate(searchPostsRoute(query)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenAbout = { navController.navigate(Routes.ABOUT) },
            )
        }
        composable(Routes.ABOUT) {
            AboutScreen(onBack = onBack)
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = onBack,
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
                onBack = onBack,
                onOpenPost = { link -> navController.navigate(Routes.post(link)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenAbout = { navController.navigate(Routes.ABOUT) },
            )
        }
        composable(
            route = Routes.POST,
            arguments = listOf(navArgument("link") { type = NavType.StringType }),
        ) {
            PostDetailScreen(
                onBack = onBack,
                onSearchPosts = { query -> navController.navigate(searchPostsRoute(query)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenAbout = { navController.navigate(Routes.ABOUT) },
            )
        }
        composable(
            route = Routes.CONVERSATION,
            arguments = listOf(navArgument("url") { type = NavType.StringType }),
        ) { entry ->
            ConversationDetailScreen(
                url = Uri.decode(entry.arguments?.getString("url").orEmpty()),
                onBack = onBack,
                onSearchMr = { query -> navController.navigate(searchPostsRoute(query)) },
            )
        }
    }
}

/**
 * Bottom navigation is tap-driven so inner Feed/Explore/Conversations/Saved surfaces can
 * own horizontal swipes without gesture conflict. Re-tapping an active destination
 * scrolls it back to the top.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeTabs(
    onOpenPost: (String) -> Unit,
    onOpenConversation: (String) -> Unit,
    onOpenCategory: (label: String, slug: String) -> Unit,
    onSearch: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { bottomTabs.size })
    val feedListState = rememberLazyListState()
    val conversationsListState = rememberLazyListState()
    val savedListState = rememberLazyListState()
    var exploreScrollToTopSignal by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    var barVisible by remember { mutableStateOf(true) }

    LaunchedEffect(pagerState.currentPage) { barVisible = true }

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
                            onClick = {
                                if (pagerState.currentPage == index) {
                                    when (tab.route) {
                                        Routes.FEED -> scope.launch { feedListState.animateScrollToItem(0) }
                                        Routes.EXPLORE -> exploreScrollToTopSignal++
                                        Routes.CONVERSATIONS -> scope.launch { conversationsListState.animateScrollToItem(0) }
                                        Routes.SAVED -> scope.launch { savedListState.animateScrollToItem(0) }
                                    }
                                } else {
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = null,
                            alwaysShowLabel = false,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            modifier = Modifier
                .padding(innerPadding)
                .nestedScroll(hideOnScroll),
        ) { page ->
            when (bottomTabs[page].route) {
                Routes.FEED -> FeedScreen(
                    onOpenPost = onOpenPost,
                    onOpenSettings = onOpenSettings,
                    onOpenAbout = onOpenAbout,
                    listState = feedListState,
                )
                Routes.EXPLORE -> ExploreScreen(
                    onSearch = onSearch,
                    onOpenCategory = onOpenCategory,
                    onOpenPost = onOpenPost,
                    onOpenSettings = onOpenSettings,
                    onOpenAbout = onOpenAbout,
                    scrollToTopSignal = exploreScrollToTopSignal,
                )
                Routes.CONVERSATIONS -> ConversationsScreen(
                    onOpenEpisode = onOpenConversation,
                    onOpenSettings = onOpenSettings,
                    onOpenAbout = onOpenAbout,
                    listState = conversationsListState,
                )
                Routes.SAVED -> SavedScreen(
                    onOpenPost = onOpenPost,
                    onOpenConversation = onOpenConversation,
                    onOpenSettings = onOpenSettings,
                    onOpenAbout = onOpenAbout,
                    listState = savedListState,
                )
            }
        }
    }
}

private const val SCROLL_REVEAL_THRESHOLD = 1f
