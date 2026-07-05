package com.marginalreader.app.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.marginalreader.app.ui.feed.FeedScreen
import com.marginalreader.app.ui.post.PostDetailScreen
import com.marginalreader.app.ui.saved.SavedScreen
import com.marginalreader.app.ui.views.ManageViewsScreen

object Routes {
    const val FEED = "feed"
    const val SAVED = "saved"
    const val VIEWS = "views"
    const val POST = "post/{link}"
    fun post(link: String) = "post/${Uri.encode(link)}"
}

private data class BottomTab(val route: String, val label: String, val icon: ImageVector)

private val bottomTabs = listOf(
    BottomTab(Routes.FEED, "Feed", Icons.Filled.Home),
    BottomTab(Routes.SAVED, "Saved", Icons.Filled.Bookmark),
)

@Composable
fun MarginalReaderApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            if (currentRoute in bottomTabs.map { it.route }) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.FEED,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.FEED) {
                FeedScreen(
                    onOpenPost = { link -> navController.navigate(Routes.post(link)) },
                    onManageViews = { navController.navigate(Routes.VIEWS) },
                )
            }
            composable(Routes.SAVED) {
                SavedScreen(
                    onOpenPost = { link -> navController.navigate(Routes.post(link)) },
                )
            }
            composable(Routes.VIEWS) {
                ManageViewsScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = Routes.POST,
                arguments = listOf(navArgument("link") { type = NavType.StringType }),
            ) {
                PostDetailScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
