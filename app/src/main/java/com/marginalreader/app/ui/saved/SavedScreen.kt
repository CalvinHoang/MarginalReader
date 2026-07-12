package com.marginalreader.app.ui.saved

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubbleOutline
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.domain.model.SavedItem
import com.marginalreader.app.domain.model.SavedItemType
import com.marginalreader.app.ui.components.EmptyState
import com.marginalreader.app.ui.components.LoadingState
import com.marginalreader.app.ui.components.OverflowMenu
import com.marginalreader.app.ui.feed.PostRow
import com.marginalreader.app.ui.theme.MrGreen
import com.marginalreader.app.ui.theme.RobotoFlex

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: SavedViewModel = hiltViewModel(),
) {
    val items by viewModel.items.collectAsStateWithLifecycle()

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
                        actionIconContentColor = Color.Black,
                    ),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = {
                        Text(
                            "Saved",
                            fontFamily = RobotoFlex,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp,
                        )
                    },
                    actions = {
                        OverflowMenu(
                            onOpenSettings = onOpenSettings,
                            onOpenAbout = onOpenAbout,
                        )
                    },
                )
                HorizontalDivider(thickness = 12.dp, color = Color.Black)
            }
        },
    ) { innerPadding ->
        val current = items
        when {
            current == null -> LoadingState(Modifier.padding(innerPadding))
            current.isEmpty() -> EmptyState(
                message = "Nothing saved yet.\nTap the bookmark on a post or comment to keep it here.",
                modifier = Modifier.padding(innerPadding),
            )
            else -> LazyColumn(Modifier.padding(innerPadding).fillMaxSize()) {
                items(current, key = { it.id }) { item ->
                    Box(Modifier.fillMaxWidth()) {
                        SavedItemRow(
                            item = item,
                            onOpenPost = { link ->
                                viewModel.rememberDeck()
                                onOpenPost(link)
                            },
                        )
                        IconButton(
                            onClick = { viewModel.unsave(item.id) },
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

@Composable
private fun SavedItemRow(item: SavedItem, onOpenPost: (String) -> Unit) {
    val post = item.post
    if (post != null) {
        PostRow(post = post, onClick = { onOpenPost(item.sourceLink) })
        if (item.type == SavedItemType.CONVERSATION) {
            Text(
                text = "Conversation",
                style = MaterialTheme.typography.labelSmall,
                color = MrGreen,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
            )
        }
        return
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clickable { onOpenPost(item.sourceLink) }
            .padding(start = 16.dp, end = 56.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.ChatBubbleOutline,
                contentDescription = null,
                tint = MrGreen,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = " Comment",
                style = MaterialTheme.typography.labelSmall,
                color = MrGreen,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = item.title.ifBlank { "Anonymous" },
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (item.parentTitle.isNotBlank()) {
            Text(
                text = "On ${item.parentTitle}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = item.excerpt,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
