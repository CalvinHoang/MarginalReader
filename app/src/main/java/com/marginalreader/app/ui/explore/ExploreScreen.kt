package com.marginalreader.app.ui.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.ui.feed.PostRow
import com.marginalreader.app.ui.postlist.PostPaginator
import com.marginalreader.app.ui.theme.MrGreen
import com.marginalreader.app.ui.theme.MrInk
import com.marginalreader.app.ui.theme.RobotoFlex

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    onSearch: (String) -> Unit,
    onOpenCategory: (label: String, slug: String) -> Unit,
    onOpenPost: (String) -> Unit,
    viewModel: ExploreViewModel = hiltViewModel(),
) {
    val categories by viewModel.categoryState.collectAsStateWithLifecycle()
    val archive by viewModel.archive.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LoadMoreEffect(listState, archive, viewModel.archive::loadNext)

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MrGreen,
                    titleContentColor = MrInk,
                ),
                title = {
                    Text(
                        "Explore",
                        fontFamily = RobotoFlex,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                    )
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            item(key = "search") {
                ExploreSearchField(onSearch = onSearch)
            }

            item(key = "categories") {
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Column(Modifier.padding(vertical = 14.dp)) {
                        Text(
                            "Browse categories",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        if (categories.isLoading) {
                            Box(
                                Modifier.fillMaxWidth().height(56.dp),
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
                                        onClick = {
                                            onOpenCategory(category.label, category.slug)
                                        },
                                        label = { Text(category.label) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "archive-title") {
                Column(
                    Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text(
                        "From the archive",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "A shuffled trip through Marginal Revolution.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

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
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            archive.initialError.orEmpty(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = viewModel.archive::loadNext,
                            modifier = Modifier.padding(top = 12.dp),
                        ) {
                            Text("Retry")
                        }
                    }
                }
                else -> {
                    items(archive.posts, key = { it.link }) { post ->
                        PostRow(
                            post = post,
                            onClick = {
                                viewModel.rememberDeck()
                                onOpenPost(post.link)
                            },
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
        if (nearBottom && !state.endReached && state.loadMoreError == null && !state.isLoadingMore) {
            onLoadMore()
        }
    }
}
