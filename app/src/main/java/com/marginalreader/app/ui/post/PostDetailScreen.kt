package com.marginalreader.app.ui.post

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.domain.model.Comment
import com.marginalreader.app.domain.model.conversationSearchQuery
import com.marginalreader.app.domain.model.toCommentDisplayString
import com.marginalreader.app.domain.model.toDisplayString
import com.marginalreader.app.ui.components.ErrorState
import com.marginalreader.app.ui.components.HtmlContent
import com.marginalreader.app.ui.components.OverflowMenu
import com.marginalreader.app.ui.components.ReadingPreferencesSheet
import com.marginalreader.app.ui.components.SelectableSurface
import com.marginalreader.app.ui.components.SelectionClearProvider
import com.marginalreader.app.ui.theme.MrGreen
import com.marginalreader.app.ui.theme.OpenSans
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/**
 * Hosts the tapped article in a [HorizontalPager] over the deck it came from, so the
 * reader can swipe left/right to the next/previous article — feed, category, search,
 * or saved. Each page is an independent [PostDetailPage] with its own view model.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PostDetailScreen(
    onBack: () -> Unit,
    onSearchPosts: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: PostPagerViewModel = hiltViewModel(),
) {
    val links = viewModel.links
    val pagerState = rememberPagerState(initialPage = viewModel.startIndex) { links.size }
    HorizontalPager(
        state = pagerState,
        key = { page -> links[page] },
    ) { page ->
        PostDetailPage(
            link = links[page],
            onBack = onBack,
            onSearchPosts = onSearchPosts,
            onOpenSettings = onOpenSettings,
            onOpenAbout = onOpenAbout,
        )
    }
}

private const val COMMENTS_LIST_OFFSET = 4

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostDetailPage(
    link: String,
    onBack: () -> Unit,
    onSearchPosts: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: PostDetailViewModel = hiltViewModel(key = link),
) {
    LaunchedEffect(link) { viewModel.bind(link) }

    val post by viewModel.post.collectAsStateWithLifecycle()
    val isLoadingPost by viewModel.isLoadingPost.collectAsStateWithLifecycle()
    val isSaved by viewModel.isSaved.collectAsStateWithLifecycle()
    val savedCommentIds by viewModel.savedCommentIds.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val commentSearchQuery by viewModel.commentSearchQuery.collectAsStateWithLifecycle()
    val textScale by viewModel.textScale.collectAsStateWithLifecycle()
    val lineSpacing by viewModel.lineSpacing.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val savedScroll by viewModel.savedScroll.collectAsStateWithLifecycle()

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    var showReadingPrefs by remember { mutableStateOf(false) }
    var showCommentSearch by rememberSaveable(link) { mutableStateOf(false) }
    var scrollRestored by remember(link) { mutableStateOf(false) }

    // Restore reading scroll position once when the article loads.
    LaunchedEffect(post?.link, savedScroll) {
        val target = savedScroll
        if (!scrollRestored && post != null && target != null) {
            listState.scrollToItem(target.index, target.offsetPx)
            scrollRestored = true
        } else if (post != null && target == null) {
            scrollRestored = true
        }
    }

    // Persist scroll position when scrolling settles.
    LaunchedEffect(listState, link, scrollRestored) {
        if (!scrollRestored) return@LaunchedEffect
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .filter { !it }
            .collect {
                if (post != null) {
                    viewModel.saveScrollPosition(
                        listState.firstVisibleItemIndex,
                        listState.firstVisibleItemScrollOffset,
                    )
                }
            }
    }

    val nextTopLevelLazyIndex by remember(commentsState, listState) {
        derivedStateOf {
            val ready = commentsState as? PostDetailViewModel.CommentsState.Ready ?: return@derivedStateOf null
            val firstVisible = listState.firstVisibleItemIndex
            if (firstVisible < COMMENTS_LIST_OFFSET - 1) return@derivedStateOf null
            val commentIndex = (firstVisible - COMMENTS_LIST_OFFSET).coerceAtLeast(-1)
            CommentTreeHelper.nextTopLevelIndex(ready.rows, afterIndex = commentIndex)
                ?.let { it + COMMENTS_LIST_OFFSET }
        }
    }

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
                    IconButton(onClick = { showReadingPrefs = true }) {
                        Icon(Icons.Filled.FormatSize, contentDescription = "Reading preferences")
                    }
                    post?.let { currentPost ->
                        IconButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, currentPost.title)
                                    putExtra(Intent.EXTRA_TEXT, "${currentPost.title}\n${currentPost.link}")
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share post"))
                            },
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share post")
                        }
                    }
                    IconButton(onClick = viewModel::toggleSave) {
                        Icon(
                            if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = if (isSaved) "Remove from saved" else "Save post",
                        )
                    }
                    IconButton(onClick = { uriHandler.openUri(link) }) {
                        Icon(Icons.Filled.OpenInBrowser, contentDescription = "Open on the site")
                    }
                    OverflowMenu(
                        tint = Color.White,
                        onOpenSettings = onOpenSettings,
                        onOpenAbout = onOpenAbout,
                    )
                },
            )
        },
        floatingActionButton = {
            val targetIndex = nextTopLevelLazyIndex
            if (targetIndex != null) {
                SmallFloatingActionButton(
                    onClick = { scope.launch { listState.animateScrollToItem(targetIndex) } },
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Next top-level comment",
                    )
                }
            }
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

        val articleFontSize = (16f * textScale).sp
        val articleLineHeight = (27f * textScale * lineSpacing.multiplier).sp
        val commentFontSize = (15f * textScale).sp
        val commentLineHeight = (22f * textScale * lineSpacing.multiplier).sp

        // Parses the full post HTML; too costly to redo on every recomposition.
        val conversationSearchQuery = remember(currentPost) { currentPost.conversationSearchQuery() }
        SelectionClearProvider(clearKey = link) {
            LazyColumn(
                state = listState,
                modifier = Modifier.padding(innerPadding).fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "post-header") {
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
                    if (conversationSearchQuery != null) {
                        OutlinedButton(
                            onClick = { onSearchPosts(conversationSearchQuery) },
                            modifier = Modifier.padding(horizontal = 16.dp).padding(top = 10.dp),
                        ) {
                            Text("MR posts")
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.height(16.dp),
                            )
                        }
                    }
                }
                item(key = "post-body") {
                    HtmlContent(
                        html = currentPost.contentHtml,
                        fontSize = articleFontSize,
                        lineHeight = articleLineHeight,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        selectable = true,
                    )
                }
                item(key = "comments-divider") {
                    HorizontalDivider(Modifier.padding(top = 8.dp))
                }
                item(key = "comments-header") {
                    // Lazy load comments once the reader approaches the comments section.
                    LaunchedEffect(link) { viewModel.ensureCommentsLoaded() }
                    CommentsHeader(
                        state = commentsState,
                        sort = sort,
                        searchVisible = showCommentSearch,
                        searchQuery = commentSearchQuery,
                        onSortChange = viewModel::setSort,
                        onToggleSearch = {
                            showCommentSearch = !showCommentSearch
                            if (!showCommentSearch) viewModel.setCommentSearchQuery("")
                        },
                        onSearchQueryChange = viewModel::setCommentSearchQuery,
                        onToggleCollapseAll = viewModel::toggleCollapseAll,
                        onRefresh = { viewModel.loadComments(forceRefresh = true) },
                    )
                }
                when (val cs = commentsState) {
                    PostDetailViewModel.CommentsState.Idle -> item(key = "comments-idle") {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            TextButton(onClick = { viewModel.loadComments() }) {
                                Text("Load comments")
                            }
                        }
                    }
                    PostDetailViewModel.CommentsState.Loading -> item(key = "comments-loading") {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is PostDetailViewModel.CommentsState.Error -> item(key = "comments-error") {
                        Column(
                            Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                cs.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = { viewModel.loadComments(forceRefresh = true) }) {
                                Text("Retry")
                            }
                        }
                    }
                    is PostDetailViewModel.CommentsState.Ready -> {
                        if (cs.total == 0) {
                            item(key = "comments-empty") {
                                Text(
                                    "No comments yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                )
                            }
                        } else if (cs.rows.isEmpty()) {
                            item(key = "comments-no-match") {
                                Text(
                                    "No comments match \"$commentSearchQuery\".",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                )
                            }
                        } else {
                            items(cs.rows, key = { "comment-${it.comment.id}" }) { row ->
                                CommentItem(
                                    row = row,
                                    isSaved = row.comment.id in savedCommentIds,
                                    fontSize = commentFontSize,
                                    lineHeight = commentLineHeight,
                                    highlightQuery = commentSearchQuery,
                                    onToggleCollapse = { viewModel.toggleCollapse(row.comment.id) },
                                    onToggleSave = { viewModel.toggleSaveComment(row.comment) },
                                )
                            }
                        }
                    }
                }
                item(key = "comment-on-site") {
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

    if (showReadingPrefs) {
        ReadingPreferencesSheet(
            textScale = textScale,
            lineSpacing = lineSpacing,
            themeMode = themeMode,
            onTextScaleChange = viewModel::setTextScale,
            onLineSpacingChange = viewModel::setLineSpacing,
            onThemeModeChange = viewModel::setThemeMode,
            onDismiss = { showReadingPrefs = false },
        )
    }
}

@Composable
private fun CommentsHeader(
    state: PostDetailViewModel.CommentsState,
    sort: PostDetailViewModel.CommentSort,
    searchVisible: Boolean,
    searchQuery: String,
    onSortChange: (PostDetailViewModel.CommentSort) -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleCollapseAll: () -> Unit,
    onRefresh: () -> Unit,
) {
    val ready = state as? PostDetailViewModel.CommentsState.Ready
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = if (ready != null) "${ready.total} Comments" else "Comments",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (ready != null && ready.total > 0) {
                IconButton(onClick = onToggleSearch) {
                    Icon(
                        if (searchVisible) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = if (searchVisible) "Close comment search" else "Search comments",
                    )
                }
                IconButton(onClick = onToggleCollapseAll) {
                    Icon(
                        if (ready.allTopLevelCollapsed) Icons.Filled.UnfoldMore else Icons.Filled.UnfoldLess,
                        contentDescription = if (ready.allTopLevelCollapsed) "Expand all threads" else "Collapse all threads",
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh comments")
                }
            }
        }
        if (searchVisible) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                singleLine = true,
                placeholder = { Text("Search this discussion") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
            )
        }
        if (ready != null && ready.total > 0) {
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

private const val MAX_INDENT_DEPTH = 8

@Composable
private fun CommentItem(
    row: VisibleCommentRow,
    isSaved: Boolean,
    fontSize: androidx.compose.ui.unit.TextUnit,
    lineHeight: androidx.compose.ui.unit.TextUnit,
    highlightQuery: String,
    onToggleCollapse: () -> Unit,
    onToggleSave: () -> Unit,
) {
    val comment = row.comment
    val depth = row.depth
    val indent = (minOf(depth, MAX_INDENT_DEPTH) * 12).dp
    val canCollapse = comment.children.isNotEmpty() || row.isCollapsed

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
        Column(Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (canCollapse) Modifier.clickable(onClick = onToggleCollapse) else Modifier,
                    ),
            ) {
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
                    modifier = Modifier.weight(1f),
                )
                if (canCollapse) {
                    Icon(
                        if (row.isCollapsed) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                        contentDescription = if (row.isCollapsed) "Expand replies" else "Collapse replies",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onToggleSave) {
                    Icon(
                        if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = if (isSaved) "Remove comment from saved" else "Save comment",
                        tint = if (isSaved) MrGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (row.isCollapsed) {
                val replyLabel = if (row.hiddenDescendantCount == 1) "1 hidden reply" else "${row.hiddenDescendantCount} hidden replies"
                Text(
                    text = "Thread collapsed · $replyLabel — tap to expand",
                    style = MaterialTheme.typography.labelSmall,
                    color = MrGreen,
                    modifier = Modifier
                        .clickable(onClick = onToggleCollapse)
                        .padding(vertical = 4.dp),
                )
            } else {
                Spacer(Modifier.height(4.dp))
                SelectableSurface {
                    HtmlContent(
                        html = comment.contentHtml,
                        fontFamily = OpenSans,
                        fontSize = fontSize,
                        lineHeight = lineHeight,
                        highlightQuery = highlightQuery,
                    )
                }
            }
        }
    }
}
