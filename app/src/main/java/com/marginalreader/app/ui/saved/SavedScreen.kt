package com.marginalreader.app.ui.saved

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.ui.components.EmptyState
import com.marginalreader.app.ui.components.LoadingState
import com.marginalreader.app.ui.feed.PostRow
import com.marginalreader.app.ui.theme.MrGreen
import com.marginalreader.app.ui.theme.RobotoFlex

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    viewModel: SavedViewModel = hiltViewModel(),
) {
    val posts by viewModel.posts.collectAsStateWithLifecycle()

    Scaffold(
        // Bottom inset is already absorbed by the app-level NavigationBar; the
        // TopAppBar handles the top inset itself.
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MrGreen,
                        titleContentColor = Color.Black,
                        navigationIconContentColor = Color.Black,
                    ),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = {
                        Text(
                            "Saved posts",
                            fontFamily = RobotoFlex,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                        )
                    },
                )
                HorizontalDivider(thickness = 12.dp, color = Color.Black)
            }
        },
    ) { innerPadding ->
        val current = posts
        when {
            current == null -> LoadingState(Modifier.padding(innerPadding))
            current.isEmpty() -> EmptyState(
                message = "Nothing saved yet.\nTap the bookmark on any post to keep it here for offline reading.",
                modifier = Modifier.padding(innerPadding),
            )
            else -> LazyColumn(Modifier.padding(innerPadding).fillMaxSize()) {
                items(current, key = { it.link }) { post ->
                    Box(Modifier.fillMaxWidth()) {
                        PostRow(
                            post = post,
                            onClick = {
                                viewModel.rememberDeck()
                                onOpenPost(post.link)
                            },
                        )
                        IconButton(
                            onClick = { viewModel.unsave(post.link) },
                            modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 4.dp),
                        ) {
                            Icon(
                                Icons.Filled.Bookmark,
                                contentDescription = "Remove from saved",
                                tint = MrGreen,
                                modifier = Modifier.padding(0.dp),
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}
