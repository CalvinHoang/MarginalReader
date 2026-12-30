package com.marginalreader.app.ui.postlist

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.ui.components.OverflowMenu
import com.marginalreader.app.ui.feed.PostActionSheet
import com.marginalreader.app.ui.theme.MrGreen
import com.marginalreader.app.ui.theme.RobotoFlex

/** Generic paginated feed screen: a category's posts or search results. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostListScreen(
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: PostListViewModel = hiltViewModel(),
) {
    val state by viewModel.paginator.state.collectAsStateWithLifecycle()
    val readUrls by viewModel.readUrls.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedIds.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var actionPost by remember { mutableStateOf<Post?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MrGreen,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
                title = {
                    Text(
                        viewModel.title,
                        fontFamily = RobotoFlex,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    OverflowMenu(
                        tint = Color.White,
                        onOpenSettings = onOpenSettings,
                        onOpenAbout = onOpenAbout,
                    )
                },
            )
        },
    ) { innerPadding ->
        PostList(
            state = state,
            listState = listState,
            readUrls = readUrls,
            savedIds = savedIds,
            onOpenPost = { link ->
                viewModel.rememberDeck(link)
                onOpenPost(link)
            },
            onLongClickPost = { post -> actionPost = post },
            onLoadMore = viewModel.paginator::loadNext,
            onRetryInitial = viewModel.paginator::refresh,
            modifier = Modifier.padding(innerPadding),
        )
    }

    actionPost?.let { post ->
        val canonical = MrUrls.canonical(post.link)
        PostActionSheet(
            post = post,
            isSaved = post.link in savedIds || canonical in savedIds,
            isRead = canonical in readUrls,
            onToggleSave = { viewModel.toggleSaved(post) },
            onToggleRead = { viewModel.setRead(post.link, canonical !in readUrls) },
            onDismiss = { actionPost = null },
        )
    }
}
