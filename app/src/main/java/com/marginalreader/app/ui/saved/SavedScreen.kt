package com.marginalreader.app.ui.saved

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.domain.model.SavedItem
import com.marginalreader.app.domain.model.SavedItemType
import com.marginalreader.app.ui.components.EmptyState
import com.marginalreader.app.ui.components.HtmlContent
import com.marginalreader.app.ui.components.LoadingState
import com.marginalreader.app.ui.components.MrTopRibbon
import com.marginalreader.app.ui.components.OverflowMenu
import com.marginalreader.app.ui.feed.PostRow
import com.marginalreader.app.ui.theme.MrGreen
import com.marginalreader.app.ui.theme.MrInk
import com.marginalreader.app.ui.theme.Merriweather
import com.marginalreader.app.ui.theme.OpenSans
import com.marginalreader.app.ui.theme.RobotoFlex

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(
    onOpenPost: (String) -> Unit,
    onOpenConversation: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: (() -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    viewModel: SavedViewModel = hiltViewModel(),
) {
    val allItems by viewModel.allItems.collectAsStateWithLifecycle()
    val items by viewModel.items.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val expandedComments = remember { mutableStateMapOf<String, Boolean>() }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            MrTopRibbon(
                containerColor = MrGreen,
                contentColor = MrInk,
                actions = {
                    OverflowMenu(
                        onOpenSettings = onOpenSettings,
                        onOpenAbout = onOpenAbout,
                    )
                },
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
                Text(
                    "Saved",
                    fontFamily = RobotoFlex,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    modifier = Modifier.weight(1f),
                )
            }
        },
    ) { innerPadding ->
        val total = allItems
        val current = items
        when {
            total == null || current == null -> LoadingState(Modifier.padding(innerPadding))
            total.isEmpty() -> EmptyState(
                message = "Nothing saved yet.\nTap the bookmark on a post, comment, or conversation to keep it here.",
                modifier = Modifier.padding(innerPadding),
            )
            else -> Column(
                Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = viewModel::setSearchQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    placeholder = { Text("Search saved items") },
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 6.dp),
                ) {
                    items(SavedFilter.entries) { option ->
                        FilterChip(
                            selected = filter == option,
                            onClick = { viewModel.setFilter(option) },
                            label = { Text(option.label) },
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (current.isEmpty()) {
                    EmptyState(
                        message = "No saved items match your filter.",
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        items(current, key = { it.id }) { item ->
                            Box(Modifier.fillMaxWidth()) {
                                SavedItemRow(
                                    item = item,
                                    isExpanded = expandedComments[item.id] == true,
                                    onToggleExpand = {
                                        expandedComments[item.id] = expandedComments[item.id] != true
                                    },
                                    onOpenPost = { link ->
                                        viewModel.rememberDeck()
                                        onOpenPost(link)
                                    },
                                    onOpenConversation = onOpenConversation,
                                )
                                IconButton(
                                    onClick = { viewModel.unsave(item.id) },
                                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 4.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.Bookmark,
                                        contentDescription = "Remove from saved",
                                        tint = MrGreen,
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedItemRow(
    item: SavedItem,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenConversation: (String) -> Unit,
) {
    if (item.isCwtEpisode) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable { onOpenConversation(item.sourceLink) }
                .padding(start = 16.dp, end = 56.dp, top = 12.dp, bottom = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.PlayCircleOutline,
                    contentDescription = null,
                    tint = MrGreen,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = " Conversation",
                    style = MaterialTheme.typography.labelSmall,
                    color = MrGreen,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (item.parentTitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.parentTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (item.excerpt.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.excerpt,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = Merriweather,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        return
    }

    val post = item.post
    if (post != null) {
        Column {
            PostRow(post = post, onClick = { onOpenPost(item.sourceLink) })
            if (item.type == SavedItemType.CONVERSATION) {
                Text(
                    text = "Conversation",
                    style = MaterialTheme.typography.labelSmall,
                    color = MrGreen,
                    modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
                )
            }
        }
        return
    }

    val hasFullBody = item.contentHtml.isNotBlank()
    Column(
        Modifier
            .fillMaxWidth()
            .clickable {
                if (hasFullBody) onToggleExpand() else onOpenPost(item.sourceLink)
            }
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
        Spacer(Modifier.height(6.dp))
        if (isExpanded && hasFullBody) {
            HtmlContent(
                html = item.contentHtml,
                fontFamily = OpenSans,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                selectable = true,
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = { onOpenPost(item.sourceLink) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Text("Open thread")
                    Spacer(Modifier.size(4.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                }
                TextButton(
                    onClick = onToggleExpand,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Text("Collapse")
                }
            }
        } else {
            Text(
                text = item.excerpt,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                if (hasFullBody) {
                    Text(
                        text = "Tap to read full comment",
                        style = MaterialTheme.typography.labelSmall,
                        color = MrGreen,
                    )
                }
                Text(
                    text = "Open thread",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onOpenPost(item.sourceLink) },
                )
            }
        }
    }
}
