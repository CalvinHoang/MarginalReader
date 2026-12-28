package com.marginalreader.app.ui.conversation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.domain.model.ConversationEpisode
import com.marginalreader.app.ui.components.EmptyState
import com.marginalreader.app.ui.components.ErrorState
import com.marginalreader.app.ui.components.LoadingState
import com.marginalreader.app.ui.components.OverflowMenu
import com.marginalreader.app.ui.components.RefreshableBox
import com.marginalreader.app.ui.components.rememberTopOrRefreshAction
import com.marginalreader.app.ui.theme.MrGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsScreen(
    onOpenEpisode: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    viewModel: ConversationsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val readUrls by viewModel.readUrls.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedIds.collectAsStateWithLifecycle()
    val onHeaderTap = rememberTopOrRefreshAction(listState, viewModel::refresh)
    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            CwtHeader(
                onTitleClick = onHeaderTap,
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
        when {
            state.isLoading -> LoadingState(Modifier.padding(innerPadding))
            state.error != null -> ErrorState(
                state.error.orEmpty(),
                Modifier.padding(innerPadding),
                onRetry = viewModel::refresh,
            )
            state.episodes.isEmpty() -> EmptyState(
                "No Conversations episodes found.",
                Modifier.padding(innerPadding),
            )
            else -> RefreshableBox(
                isRefreshing = state.isRefreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier.padding(innerPadding),
            ) {
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    items(state.episodes, key = { it.url }) { episode ->
                        val canonical = MrUrls.canonical(episode.url)
                        ConversationRow(
                            episode = episode,
                            isRead = canonical in readUrls,
                            isSaved = episode.url in savedIds || canonical in savedIds,
                            onClick = { onOpenEpisode(episode.url) },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(
    episode: ConversationEpisode,
    isRead: Boolean,
    isSaved: Boolean,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            episode.title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isRead) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
        if (episode.description.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                episode.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.PlayCircleOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                listOfNotNull(
                    episode.episodeNumber?.let { "Episode $it" },
                    episode.dateText.takeIf { it.isNotBlank() },
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(start = 6.dp),
            )
            if (isSaved) {
                Icon(
                    Icons.Filled.Bookmark,
                    contentDescription = "Saved",
                    tint = MrGreen,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}
