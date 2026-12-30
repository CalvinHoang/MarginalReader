package com.marginalreader.app.ui.feed

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.domain.model.toShortDisplayString
import com.marginalreader.app.ui.components.MrHeader
import com.marginalreader.app.ui.components.OverflowMenu
import com.marginalreader.app.ui.components.rememberTopOrRefreshAction
import com.marginalreader.app.ui.postlist.PostList
import com.marginalreader.app.ui.theme.Merriweather
import com.marginalreader.app.ui.theme.MrGreen

@Composable
fun FeedScreen(
    onOpenPost: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    viewModel: FeedViewModel = hiltViewModel(),
) {
    val state by viewModel.paginator.state.collectAsStateWithLifecycle()
    val readUrls by viewModel.readUrls.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedIds.collectAsStateWithLifecycle()
    val onHeaderTap = rememberTopOrRefreshAction(listState, viewModel.paginator::refresh)
    var actionPost by remember { mutableStateOf<Post?>(null) }

    Column(Modifier.fillMaxSize()) {
        MrHeader(
            onTitleClick = onHeaderTap,
            actions = {
                OverflowMenu(
                    onOpenSettings = onOpenSettings,
                    onOpenAbout = onOpenAbout,
                )
            },
        )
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PostRow(
    post: Post,
    onClick: () -> Unit,
    isRead: Boolean = false,
    isSaved: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = post.title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isRead) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = post.excerpt,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = Merriweather,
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
            if (isSaved) {
                Icon(
                    Icons.Filled.Bookmark,
                    contentDescription = "Saved",
                    modifier = Modifier.size(15.dp),
                    tint = MrGreen,
                )
                Spacer(Modifier.size(8.dp))
            }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostActionSheet(
    post: Post,
    isSaved: Boolean,
    isRead: Boolean,
    onToggleSave: () -> Unit,
    onToggleRead: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(bottom = 24.dp)) {
            Text(
                text = post.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            SheetActionRow(
                icon = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                label = if (isSaved) "Remove from saved" else "Save post",
                onClick = {
                    onToggleSave()
                    onDismiss()
                },
            )
            SheetActionRow(
                icon = if (isRead) Icons.Filled.MarkEmailUnread else Icons.Filled.MarkEmailRead,
                label = if (isRead) "Mark as unread" else "Mark as read",
                onClick = {
                    onToggleRead()
                    onDismiss()
                },
            )
            SheetActionRow(
                icon = Icons.Filled.Share,
                label = "Share",
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, post.title)
                        putExtra(Intent.EXTRA_TEXT, "${post.title}\n${post.link}")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share post"))
                    onDismiss()
                },
            )
            SheetActionRow(
                icon = Icons.Filled.ContentCopy,
                label = "Copy link",
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText(post.title, post.link))
                    onDismiss()
                },
            )
            SheetActionRow(
                icon = Icons.Filled.OpenInBrowser,
                label = "Open on marginalrevolution.com",
                onClick = {
                    uriHandler.openUri(post.link)
                    onDismiss()
                },
            )
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
