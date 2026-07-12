package com.marginalreader.app.ui.feed

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.domain.model.toShortDisplayString
import com.marginalreader.app.ui.components.MrHeader
import com.marginalreader.app.ui.components.OverflowMenu
import com.marginalreader.app.ui.components.rememberTopOrRefreshAction
import com.marginalreader.app.ui.postlist.PostList

@Composable
fun FeedScreen(
    onOpenPost: (String) -> Unit,
    onOpenSaved: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: FeedViewModel = hiltViewModel(),
) {
    val state by viewModel.paginator.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val onHeaderTap = rememberTopOrRefreshAction(listState, viewModel.paginator::refresh)

    Column(Modifier.fillMaxSize()) {
        MrHeader(
            onTitleClick = onHeaderTap,
            actions = {
                OverflowMenu(
                    onOpenSaved = onOpenSaved,
                    onOpenSettings = onOpenSettings,
                    onOpenAbout = onOpenAbout,
                )
            },
        )
        PostList(
            state = state,
            listState = listState,
            onOpenPost = { link ->
                viewModel.rememberDeck()
                onOpenPost(link)
            },
            onLoadMore = viewModel.paginator::loadNext,
            onRetryInitial = viewModel.paginator::refresh,
        )
    }
}

@Composable
fun PostRow(post: Post, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = post.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = post.excerpt,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = listOfNotNull(
                    post.author.takeIf { it.isNotBlank() }?.let { "by $it" },
                    post.publishedAt?.toShortDisplayString(),
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f, fill = true),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            post.commentCount?.let { count ->
                Icon(
                    Icons.Filled.ChatBubbleOutline,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.size(3.dp))
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
