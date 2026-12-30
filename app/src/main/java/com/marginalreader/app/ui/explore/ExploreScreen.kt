package com.marginalreader.app.ui.explore

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.domain.model.FeaturedComment
import com.marginalreader.app.ui.explore.ExploreViewModel.CategoryState
import com.marginalreader.app.domain.model.toCommentDisplayString
import com.marginalreader.app.ui.components.EmptyState
import com.marginalreader.app.ui.components.ErrorState
import com.marginalreader.app.ui.components.LoadingState
import com.marginalreader.app.ui.components.RefreshableBox
import com.marginalreader.app.ui.components.rememberTopOrRefreshAction
import com.marginalreader.app.ui.components.OverflowMenu
import com.marginalreader.app.ui.components.MrTopRibbon
import com.marginalreader.app.ui.feed.PostRow
import com.marginalreader.app.ui.postlist.PostList
import com.marginalreader.app.data.repository.TopCommentsState
import com.marginalreader.app.ui.postlist.PostPaginator
import com.marginalreader.app.ui.theme.MrGreen
import com.marginalreader.app.ui.theme.MrInk
import com.marginalreader.app.ui.theme.RobotoFlex
import kotlinx.coroutines.launch
import org.jsoup.Jsoup

import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.ui.feed.PostActionSheet

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ExploreScreen(
    onSearch: (String) -> Unit,
    onOpenCategory: (label: String, slug: String) -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    scrollToTopSignal: Int = 0,
    viewModel: ExploreViewModel = hiltViewModel(),
) {
    val categories by viewModel.categoryState.collectAsStateWithLifecycle()
    val readUrls by viewModel.readUrls.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedIds.collectAsStateWithLifecycle()
    val topPostsListState = rememberLazyListState()
    val randomListState = rememberLazyListState()
    val commentsListState = rememberLazyListState()
    val tabs = listOf("Top Posts", "Random", "Comments")
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    var actionPost by remember { mutableStateOf<Post?>(null) }

    LaunchedEffect(scrollToTopSignal) {
        if (scrollToTopSignal > 0) {
            when (pagerState.currentPage) {
                0 -> topPostsListState.animateScrollToItem(0)
                1 -> randomListState.animateScrollToItem(0)
                2 -> commentsListState.animateScrollToItem(0)
            }
        }
    }

    val tabActions = listOf(
        rememberTopOrRefreshAction(topPostsListState, viewModel.topPosts::refresh),
        rememberTopOrRefreshAction(randomListState, viewModel.archive::refresh),
        rememberTopOrRefreshAction(commentsListState, viewModel.topComments::refresh),
    )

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
                Text(
                    "Explore",
                    fontFamily = RobotoFlex,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    modifier = Modifier.weight(1f),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            ExploreSearchField(onSearch = onSearch)
            CategoryCard(
                categories = categories,
                onOpenCategory = onOpenCategory,
            )
            PrimaryTabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                tabs.forEachIndexed { index, label ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = {
                            if (pagerState.currentPage == index) {
                                tabActions[index]()
                            } else {
                                scope.launch { pagerState.animateScrollToPage(index) }
                            }
                        },
                        selectedContentColor = MaterialTheme.colorScheme.onSurface,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        text = { Text(label, maxLines = 1) },
                    )
                }
            }
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                when (page) {
                    0 -> TopPostsPage(
                        viewModel = viewModel,
                        listState = topPostsListState,
                        readUrls = readUrls,
                        savedIds = savedIds,
                        onOpenPost = onOpenPost,
                        onLongClickPost = { actionPost = it },
                    )
                    1 -> RandomPostsPage(
                        viewModel = viewModel,
                        listState = randomListState,
                        readUrls = readUrls,
                        savedIds = savedIds,
                        onOpenPost = onOpenPost,
                        onLongClickPost = { actionPost = it },
                    )
                    2 -> TopCommentsPage(
                        viewModel = viewModel,
                        listState = commentsListState,
                        onOpenPost = onOpenPost,
                    )
                }
            }
        }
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

@Composable
private fun TopPostsPage(
    viewModel: ExploreViewModel,
    listState: LazyListState,
    readUrls: Set<String>,
    savedIds: Set<String>,
    onOpenPost: (String) -> Unit,
    onLongClickPost: (Post) -> Unit,
) {
    val topPosts by viewModel.topPosts.state.collectAsStateWithLifecycle()
    PostList(
        state = topPosts,
        listState = listState,
        readUrls = readUrls,
        savedIds = savedIds,
        onOpenPost = { link ->
            viewModel.rememberTopPostsDeck(link)
            onOpenPost(link)
        },
        onLongClickPost = onLongClickPost,
        onLoadMore = viewModel.topPosts::loadNext,
        onRetryInitial = viewModel.topPosts::refresh,
        emptyMessage = "No high-comment posts found yet.",
    )
}

@Composable
private fun CategoryCard(
    categories: CategoryState,
    onOpenCategory: (label: String, slug: String) -> Unit,
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column(Modifier.padding(vertical = 10.dp)) {
            Text(
                "Browse categories",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            if (categories.isLoading) {
                Box(
                    Modifier.fillMaxWidth().height(52.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(categories.categories, key = { it.slug }) { category ->
                        AssistChip(
                            onClick = { onOpenCategory(category.label, category.slug) },
                            label = { Text(category.label) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RandomPostsPage(
    viewModel: ExploreViewModel,
    listState: LazyListState,
    readUrls: Set<String>,
    savedIds: Set<String>,
    onOpenPost: (String) -> Unit,
    onLongClickPost: (Post) -> Unit,
) {
    val archive by viewModel.archive.state.collectAsStateWithLifecycle()

    LoadMoreEffect(listState, archive, viewModel.archive::loadNext)

    RefreshableBox(
        isRefreshing = archive.isRefreshing,
        onRefresh = viewModel.archive::refresh,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                archive.isLoadingInitial -> item(key = "archive-loading") {
                    Box(
                        Modifier.fillMaxWidth().height(220.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
                archive.initialError != null -> item(key = "archive-error") {
                    ErrorState(
                        message = archive.initialError.orEmpty(),
                        modifier = Modifier.fillParentMaxHeight(),
                        onRetry = viewModel.archive::refresh,
                    )
                }
                else -> {
                    items(archive.posts, key = { it.link }) { post ->
                        val canonical = MrUrls.canonical(post.link)
                        PostRow(
                            post = post,
                            isRead = canonical in readUrls,
                            isSaved = post.link in savedIds || canonical in savedIds,
                            onClick = {
                                viewModel.rememberArchiveDeck(post.link)
                                onOpenPost(post.link)
                            },
                            onLongClick = { onLongClickPost(post) },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    item(key = "archive-footer") {
                        ArchiveFooter(archive, viewModel.archive::loadNext)
                    }
                }
            }
        }
    }
}

@Composable
private fun TopCommentsPage(
    viewModel: ExploreViewModel,
    listState: LazyListState,
    onOpenPost: (String) -> Unit,
) {
    val state by viewModel.topComments.state.collectAsStateWithLifecycle()
    when {
        state.isLoadingInitial -> LoadingState()
        state.initialError != null -> ErrorState(state.initialError.orEmpty(), onRetry = viewModel.topComments::refresh)
        state.comments.isEmpty() -> EmptyState("No random comments found yet.")
        else -> {
            LoadMoreEffect(listState, state, viewModel.topComments::loadNext)
            RefreshableBox(
                isRefreshing = state.isRefreshing,
                onRefresh = viewModel.topComments::refresh,
            ) {
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    items(state.comments, key = { "${it.post.link}#${it.comment.id}" }) { item ->
                        FeaturedCommentRow(
                            item = item,
                            onClick = {
                                viewModel.rememberTopCommentsDeck(item.post.link)
                                onOpenPost(item.post.link)
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    item(key = "top-comments-footer") {
                        TopCommentsFooter(state, viewModel.topComments::loadNext)
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedCommentRow(
    item: FeaturedComment,
    onClick: () -> Unit,
) {
    val excerpt = remember(item.comment.contentHtml) {
        Jsoup.parse(item.comment.contentHtml).text().let {
            if (it.length <= 280) it else it.take(280).substringBeforeLast(' ') + "…"
        }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            excerpt,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 5,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            listOfNotNull(
                item.comment.author.ifBlank { "Anonymous" },
                item.comment.date?.toCommentDisplayString(),
                "▲ ${item.comment.upvotes} ▼ ${item.comment.downvotes}",
            ).joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "on ${item.post.title}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun ExploreSearchField(onSearch: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    fun submit() {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) onSearch(trimmed)
        focusManager.clearFocus()
    }

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        placeholder = { Text("Search Marginal Revolution") },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { submit() }),
    )
}

@Composable
private fun ArchiveFooter(
    state: PostPaginator.State,
    onLoadMore: () -> Unit,
) {
    when {
        state.isLoadingMore -> Box(
            Modifier.fillMaxWidth().padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        state.loadMoreError != null -> Column(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(state.loadMoreError.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onLoadMore) { Text("Retry") }
        }
        state.endReached -> Text(
            "You've explored the archive",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(20.dp),
        )
    }
}

@Composable
private fun TopCommentsFooter(
    state: TopCommentsState,
    onLoadMore: () -> Unit,
) {
    when {
        state.isLoadingMore -> Box(
            Modifier.fillMaxWidth().padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        state.loadMoreError != null -> Column(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(state.loadMoreError.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onLoadMore) { Text("Retry") }
        }
        state.endReached -> Text(
            "End of random comments",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(20.dp),
        )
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
            lastVisible >= info.totalItemsCount - 5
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
private fun LoadMoreEffect(
    listState: LazyListState,
    state: TopCommentsState,
    onLoadMore: () -> Unit,
) {
    val nearBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= info.totalItemsCount - 5
        }
    }
    LaunchedEffect(nearBottom, state.comments.size, state.endReached, state.loadMoreError) {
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
