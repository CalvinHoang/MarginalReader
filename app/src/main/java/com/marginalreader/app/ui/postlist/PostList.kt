package com.marginalreader.app.ui.postlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.ui.components.EmptyState
import com.marginalreader.app.ui.components.ErrorState
import com.marginalreader.app.ui.components.LoadingState
import com.marginalreader.app.ui.components.RefreshableBox
import com.marginalreader.app.ui.feed.PostRow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Infinite-scrolling post list over a [PostPaginator.State]: renders rows, requests
 * the next page as the reader nears the bottom, and shows footer loading/error/end states.
 */
@Composable
fun PostList(
    state: PostPaginator.State,
    listState: LazyListState,
    onOpenPost: (String) -> Unit,
    onLoadMore: () -> Unit,
    onRetryInitial: () -> Unit,
    modifier: Modifier = Modifier,
    emptyMessage: String = "No posts found.",
    readUrls: Set<String> = emptySet(),
    savedIds: Set<String> = emptySet(),
    onLongClickPost: ((Post) -> Unit)? = null,
) {
    when {
        state.isLoadingInitial -> LoadingState(modifier)
        state.initialError != null -> ErrorState(state.initialError, modifier, onRetry = onRetryInitial)
        state.posts.isEmpty() -> EmptyState(emptyMessage, modifier)
        else -> {
            LoadMoreEffect(listState, state, onLoadMore)
            RefreshableBox(
                isRefreshing = state.isRefreshing,
                onRefresh = onRetryInitial,
                modifier = modifier,
            ) {
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    state.offlineSinceEpochMs?.let { cachedAt ->
                        item(key = "offline-banner") {
                            OfflineBanner(cachedAtEpochMs = cachedAt, onRetry = onRetryInitial)
                        }
                    }
                    items(state.posts, key = { it.link }) { post ->
                        val canonical = MrUrls.canonical(post.link)
                        PostRow(
                            post = post,
                            isRead = canonical in readUrls,
                            isSaved = post.link in savedIds || canonical in savedIds,
                            onClick = { onOpenPost(post.link) },
                            onLongClick = onLongClickPost?.let { handler -> { handler(post) } },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    item(key = "footer") {
                        ListFooter(state, onLoadMore)
                    }
                }
            }
        }
    }
}

private val offlineTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, h:mm a")

@Composable
private fun OfflineBanner(cachedAtEpochMs: Long, onRetry: () -> Unit) {
    val label = remember(cachedAtEpochMs) {
        val time = Instant.ofEpochMilli(cachedAtEpochMs)
            .atZone(ZoneId.systemDefault())
            .format(offlineTimeFormatter)
        "Offline · last updated $time"
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Icon(
            Icons.Filled.CloudOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.size(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onRetry) { Text("Retry") }
    }
}

@Composable
private fun LoadMoreEffect(
    listState: LazyListState,
    state: PostPaginator.State,
    onLoadMore: () -> Unit,
) {
    val nearBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= info.totalItemsCount - 6
        }
    }
    LaunchedEffect(nearBottom, state.posts.size, state.endReached, state.loadMoreError) {
        if (
            nearBottom &&
            !state.endReached &&
            state.loadMoreError == null &&
            !state.isLoadingMore &&
            !state.isRefreshing
        ) {
            onLoadMore()
        }
    }
}

@Composable
private fun ListFooter(state: PostPaginator.State, onLoadMore: () -> Unit) {
    when {
        state.isLoadingMore -> Box(
            Modifier.fillMaxWidth().padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(Modifier.padding(4.dp))
        }
        state.loadMoreError != null -> Column(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                state.loadMoreError,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onLoadMore) { Text("Retry") }
        }
        state.endReached -> Text(
            "End of the archive",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}
