package com.marginalreader.app.ui.conversation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.domain.model.mrSearchQuery
import com.marginalreader.app.ui.components.ErrorState
import com.marginalreader.app.ui.components.HtmlContent
import com.marginalreader.app.ui.components.LoadingState
import com.marginalreader.app.ui.components.SelectionClearProvider
import com.marginalreader.app.ui.components.SelectableSurface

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
    val uriHandler = LocalUriHandler.current

    Scaffold(
        topBar = {
            CwtHeader(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
            }
    ) { innerPadding ->
        when (val current = state) {
            ConversationDetailViewModel.State.Loading -> LoadingState(Modifier.padding(innerPadding))
            is ConversationDetailViewModel.State.Error -> ErrorState(current.message, Modifier.padding(innerPadding))
            is ConversationDetailViewModel.State.Ready -> {
                val episode = current.episode
                SelectionClearProvider(clearKey = url) {
                    LazyColumn(
                        modifier = Modifier
                            .padding(innerPadding)
                            .fillMaxSize(),
                    ) {
                    item {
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
                    item {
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
                            val searchQuery = episode.mrSearchQuery()
                            OutlinedButton(
                                enabled = searchQuery != null,
                                onClick = { searchQuery?.let(onSearchMr) },
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null)
                                Text("MR Post", Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                    item {
                        Text(
                            "Transcript",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                        )
                    }
                    item {
                        if (episode.transcriptHtml.isBlank()) {
                            Text(
                                "Transcript not found on this episode page.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        } else {
                            HtmlContent(
                                html = episode.transcriptHtml,
                                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp),
                                selectable = true,
                            )
                        }
                    }
                    }
                }
            }
        }
    }
}
