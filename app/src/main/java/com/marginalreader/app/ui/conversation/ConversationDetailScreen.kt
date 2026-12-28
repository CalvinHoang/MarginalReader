package com.marginalreader.app.ui.conversation

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.domain.model.mrSearchQuery
import com.marginalreader.app.ui.components.ErrorState
import com.marginalreader.app.ui.components.LoadingState
import com.marginalreader.app.ui.components.ReadingPreferencesSheet
import com.marginalreader.app.ui.components.RenderHtmlBlock
import com.marginalreader.app.ui.components.SelectableSurface
import com.marginalreader.app.ui.components.SelectionClearProvider
import com.marginalreader.app.ui.components.parseHtmlBlocks
import com.marginalreader.app.ui.components.plainText
import com.marginalreader.app.ui.theme.Merriweather
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

private const val TRANSCRIPT_LIST_OFFSET = 3

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationDetailScreen(
    url: String,
    onBack: () -> Unit,
    onSearchMr: (String) -> Unit,
    viewModel: ConversationDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(url) { viewModel.bind(url) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isSaved by viewModel.isSaved.collectAsStateWithLifecycle()
    val textScale by viewModel.textScale.collectAsStateWithLifecycle()
    val lineSpacing by viewModel.lineSpacing.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val savedScroll by viewModel.savedScroll.collectAsStateWithLifecycle()

    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var showReadingPrefs by remember { mutableStateOf(false) }
    var searchVisible by rememberSaveable(url) { mutableStateOf(false) }
    var searchQuery by rememberSaveable(url) { mutableStateOf("") }
    var activeMatchPos by rememberSaveable(url) { mutableIntStateOf(0) }
    var scrollRestored by remember(url) { mutableStateOf(false) }

    val readyEpisode = (state as? ConversationDetailViewModel.State.Ready)?.episode
    val linkColor = MaterialTheme.colorScheme.tertiary
    val transcriptBlocks = remember(readyEpisode?.transcriptHtml, linkColor) {
        val html = readyEpisode?.transcriptHtml.orEmpty()
        if (html.isBlank()) emptyList() else parseHtmlBlocks(html, linkColor)
    }
    val matchingBlockIndices = remember(transcriptBlocks, searchQuery) {
        val needle = searchQuery.trim()
        if (needle.isEmpty()) {
            emptyList()
        } else {
            transcriptBlocks.mapIndexedNotNull { idx, block ->
                if (block.plainText().contains(needle, ignoreCase = true)) idx else null
            }
        }
    }

    LaunchedEffect(matchingBlockIndices) {
        activeMatchPos = 0
        val firstMatch = matchingBlockIndices.firstOrNull()
        if (firstMatch != null) {
            listState.animateScrollToItem(TRANSCRIPT_LIST_OFFSET + firstMatch)
        }
    }

    LaunchedEffect(readyEpisode?.url, savedScroll) {
        val target = savedScroll
        if (!scrollRestored && readyEpisode != null && target != null) {
            listState.scrollToItem(target.index, target.offsetPx)
            scrollRestored = true
        } else if (readyEpisode != null && target == null) {
            scrollRestored = true
        }
    }

    LaunchedEffect(listState, url, scrollRestored) {
        if (!scrollRestored) return@LaunchedEffect
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .filter { !it }
            .collect {
                if (readyEpisode != null) {
                    viewModel.saveScrollPosition(
                        listState.firstVisibleItemIndex,
                        listState.firstVisibleItemScrollOffset,
                    )
                }
            }
    }

    Scaffold(
        topBar = {
            CwtHeader(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (readyEpisode != null && transcriptBlocks.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                searchVisible = !searchVisible
                                if (!searchVisible) searchQuery = ""
                            },
                        ) {
                            Icon(
                                if (searchVisible) Icons.Filled.Close else Icons.Filled.Search,
                                contentDescription = if (searchVisible) "Close transcript search" else "Search transcript",
                            )
                        }
                    }
                    IconButton(onClick = { showReadingPrefs = true }) {
                        Icon(Icons.Filled.FormatSize, contentDescription = "Reading preferences")
                    }
                    readyEpisode?.let { episode ->
                        IconButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, episode.title)
                                    putExtra(Intent.EXTRA_TEXT, "${episode.title}\n${episode.url}")
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share episode"))
                            },
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share episode")
                        }
                        IconButton(onClick = viewModel::toggleSave) {
                            Icon(
                                if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = if (isSaved) "Remove from saved" else "Save episode",
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        when (val current = state) {
            ConversationDetailViewModel.State.Loading -> LoadingState(Modifier.padding(innerPadding))
            is ConversationDetailViewModel.State.Error -> ErrorState(current.message, Modifier.padding(innerPadding))
            is ConversationDetailViewModel.State.Ready -> {
                val episode = current.episode
                val bodyStyle = TextStyle(
                    fontFamily = Merriweather,
                    fontSize = (16f * textScale).sp,
                    lineHeight = (27f * textScale * lineSpacing.multiplier).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Column(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                ) {
                    if (searchVisible) {
                        TranscriptSearchBar(
                            query = searchQuery,
                            matchCount = matchingBlockIndices.size,
                            activeMatch = activeMatchPos,
                            onQueryChange = { searchQuery = it },
                            onPrev = {
                                if (matchingBlockIndices.isNotEmpty()) {
                                    activeMatchPos = (activeMatchPos - 1 + matchingBlockIndices.size) % matchingBlockIndices.size
                                    scope.launch {
                                        listState.animateScrollToItem(TRANSCRIPT_LIST_OFFSET + matchingBlockIndices[activeMatchPos])
                                    }
                                }
                            },
                            onNext = {
                                if (matchingBlockIndices.isNotEmpty()) {
                                    activeMatchPos = (activeMatchPos + 1) % matchingBlockIndices.size
                                    scope.launch {
                                        listState.animateScrollToItem(TRANSCRIPT_LIST_OFFSET + matchingBlockIndices[activeMatchPos])
                                    }
                                }
                            },
                            onClear = { searchQuery = "" },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }

                    SelectionClearProvider(clearKey = url) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            item(key = "cwt-header") {
                                SelectableSurface {
                                    Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                                        Text(
                                            episode.title,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        if (episode.dateText.isNotBlank()) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                episode.dateText,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (episode.description.isNotBlank()) {
                                            Spacer(Modifier.height(12.dp))
                                            Text(
                                                episode.description,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                            item(key = "cwt-actions") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    episode.youtubeUrl?.let { youtube ->
                                        OutlinedButton(onClick = { uriHandler.openUri(youtube) }) {
                                            Icon(Icons.Filled.PlayCircleOutline, contentDescription = null)
                                            Text("YouTube", Modifier.padding(start = 8.dp))
                                        }
                                    }
                                    OutlinedButton(onClick = { uriHandler.openUri(episode.url) }) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                                        Text("Original", Modifier.padding(start = 8.dp))
                                    }
                                    val searchQueryMr = episode.mrSearchQuery()
                                    OutlinedButton(
                                        enabled = searchQueryMr != null,
                                        onClick = { searchQueryMr?.let(onSearchMr) },
                                    ) {
                                        Icon(Icons.Filled.Search, contentDescription = null)
                                        Text("MR Post", Modifier.padding(start = 8.dp))
                                    }
                                }
                            }
                            item(key = "cwt-transcript-title") {
                                Text(
                                    "Transcript",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                )
                            }
                            if (transcriptBlocks.isEmpty()) {
                                item(key = "cwt-transcript-empty") {
                                    Text(
                                        "Transcript not found on this episode page.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    )
                                }
                            } else {
                                itemsIndexed(transcriptBlocks, key = { index, _ -> "block-$index" }) { _, block ->
                                    SelectableSurface(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        RenderHtmlBlock(
                                            block = block,
                                            bodyStyle = bodyStyle,
                                            highlightQuery = searchQuery,
                                        )
                                    }
                                }
                                item(key = "cwt-footer-spacer") {
                                    Spacer(Modifier.height(24.dp))
                                }
                            }
                        }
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
private fun TranscriptSearchBar(
    query: String,
    matchCount: Int,
    activeMatch: Int,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClear: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            placeholder = { Text("Search transcript") },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
        )
        if (query.isNotBlank()) {
            Box(Modifier.padding(horizontal = 6.dp)) {
                Text(
                    text = if (matchCount == 0) "0" else "${activeMatch + 1}/$matchCount",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onPrev, enabled = matchCount > 0) {
                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Previous match")
            }
            IconButton(onClick = onNext, enabled = matchCount > 0) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Next match")
            }
        }
    }
}
