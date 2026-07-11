package com.marginalreader.app.ui.post

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.domain.model.Comment
import com.marginalreader.app.domain.model.toCommentDisplayString
import com.marginalreader.app.domain.model.toDisplayString
import com.marginalreader.app.ui.components.ErrorState
import com.marginalreader.app.ui.components.HtmlContent
import com.marginalreader.app.ui.components.SelectionClearProvider
import com.marginalreader.app.ui.components.SelectableSurface
import com.marginalreader.app.ui.theme.MrGreen
import com.marginalreader.app.ui.theme.OpenSans

/**
 * Hosts the tapped article in a [HorizontalPager] over the deck it came from, so the
 * reader can swipe left/right to the next/previous article — feed, category, search,
 * or saved. Each page is an independent [PostDetailPage] with its own view model.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PostDetailScreen(
    onBack: () -> Unit,
    viewModel: PostPagerViewModel = hiltViewModel(),
) {
    val links = viewModel.links
    val pagerState = rememberPagerState(initialPage = viewModel.startIndex) { links.size }
    HorizontalPager(
        state = pagerState,
        key = { page -> links[page] },
    ) { page ->
        PostDetailPage(link = links[page], onBack = onBack)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostDetailPage(
    link: String,
    onBack: () -> Unit,
    viewModel: PostDetailViewModel = hiltViewModel(key = link),
) {
    LaunchedEffect(link) { viewModel.bind(link) }

    val post by viewModel.post.collectAsStateWithLifecycle()
    val isLoadingPost by viewModel.isLoadingPost.collectAsStateWithLifecycle()
    val isSaved by viewModel.isSaved.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MrGreen,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::toggleSave) {
                        Icon(
                            if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = if (isSaved) "Remove from saved" else "Save post",
                        )
                    }
                    IconButton(onClick = { uriHandler.openUri(link) }) {
                        Icon(Icons.Filled.OpenInBrowser, contentDescription = "Open on the site")
                    }
                },
            )
        },
    ) { innerPadding ->
        val currentPost = post
        if (currentPost == null) {
            if (isLoadingPost) {
                Box(Modifier.padding(innerPadding).fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                ErrorState(
                    message = "This post isn't available right now. Open it from the feed or your saved posts.",
                    modifier = Modifier.padding(innerPadding),
                )
            }
            return@Scaffold
        }

        SelectionClearProvider(clearKey = link) {
            LazyColumn(
                modifier = Modifier.padding(innerPadding).fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
            item {
                SelectableSurface {
                    Column(Modifier.padding(horizontal = 16.dp).padding(top = 16.dp)) {
                    Text(
                        text = currentPost.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = listOfNotNull(
                            currentPost.author.takeIf { it.isNotBlank() }?.let { "by $it" },
                            currentPost.publishedAt?.toDisplayString(),
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (currentPost.categories.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = currentPost.categories.joinToString("  ·  "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    }
                }
            }
            item {
                HtmlContent(
                    html = currentPost.contentHtml,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    selectable = true,
                )
            }
            item {
                HorizontalDivider(Modifier.padding(top = 8.dp))
            }
            item {
                CommentsHeader(
                    state = commentsState,
                    sort = sort,
                    onSortChange = viewModel::setSort,
                )
            }
            when (val cs = commentsState) {
                PostDetailViewModel.CommentsState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is PostDetailViewModel.CommentsState.Error -> item {
                    Column(
                        Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            cs.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = viewModel::loadComments) { Text("Retry") }
                    }
                }
                is PostDetailViewModel.CommentsState.Ready -> {
                    if (cs.comments.isEmpty()) {
                        item {
                            Text(
                                "No comments yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    } else {
                        commentTree(cs.comments, depth = 0)
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = { uriHandler.openUri(MrUrls.respondUrl(link)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp),
                ) {
                    Text("Comment on marginalrevolution.com")
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.height(16.dp),
                    )
                }
            }
        }
    }
}
}

@Composable
private fun CommentsHeader(
    state: PostDetailViewModel.CommentsState,
    sort: PostDetailViewModel.CommentSort,
    onSortChange: (PostDetailViewModel.CommentSort) -> Unit,
) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        val total = (state as? PostDetailViewModel.CommentsState.Ready)?.total
        Text(
            text = if (total != null) "$total Comments" else "Comments",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (state is PostDetailViewModel.CommentsState.Ready && state.comments.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PostDetailViewModel.CommentSort.entries.forEach { option ->
                    FilterChip(
                        selected = option == sort,
                        onClick = { onSortChange(option) },
                        label = { Text(option.label) },
                    )
                }
            }
        }
    }
}

/** Emits the comment tree depth-first so nesting reads like the site's threads. */
private fun androidx.compose.foundation.lazy.LazyListScope.commentTree(
    comments: List<Comment>,
    depth: Int,
) {
    comments.forEach { comment ->
        item(key = "comment-${comment.id}") {
            CommentItem(comment = comment, depth = depth)
        }
        commentTree(comment.children, depth = depth + 1)
    }
}

private const val MAX_INDENT_DEPTH = 8

@Composable
private fun CommentItem(comment: Comment, depth: Int) {
    val indent = (minOf(depth, MAX_INDENT_DEPTH) * 12).dp
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp + indent, end = 16.dp)
            .height(IntrinsicSize.Min),
    ) {
        if (depth > 0) {
            // The site marks each reply level with a thin left border.
            Box(
                Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Spacer(Modifier.width(10.dp))
        }
        SelectableSurface {
            Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = comment.author.ifBlank { "Anonymous" },
                    fontFamily = OpenSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = listOfNotNull(
                        comment.date?.toCommentDisplayString(),
                        "▲ ${comment.upvotes} ▼ ${comment.downvotes}",
                    ).joinToString("  ·  "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            HtmlContent(
                html = comment.contentHtml,
                fontFamily = OpenSans,
                fontSize = 15.sp,
                lineHeight = 22.sp,
            )
            }
        }
    }
}
