package com.marginalreader.app.ui.components

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.preferences.ThemeMode
import com.marginalreader.app.data.repository.SavedRepository
import com.marginalreader.app.domain.model.SavedItem
import com.marginalreader.app.ui.theme.ThemeViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import javax.inject.Inject

private const val MR_URL = "https://marginalrevolution.com"
private const val CWT_URL = "https://conversationswithtyler.com"

/**
 * Overflow action for app-level destinations and display preferences.
 */
@Composable
fun ThemeMenu(
    tint: Color = Color.Black,
    onOpenSaved: (() -> Unit)? = null,
    onOpenAbout: (() -> Unit)? = null,
    themeViewModel: ThemeViewModel = hiltViewModel(),
    exportViewModel: SavedExportViewModel = hiltViewModel(),
) {
    val mode by themeViewModel.themeMode.collectAsStateWithLifecycle()
    val savedItems by exportViewModel.savedItems.collectAsStateWithLifecycle()
    val currentItems = savedItems.orEmpty()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                Icons.Filled.MoreVert,
                contentDescription = "Settings",
                tint = tint,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (onOpenSaved != null) {
                DropdownMenuItem(
                    text = { Text("Saved") },
                    onClick = {
                        expanded = false
                        onOpenSaved()
                    },
                    leadingIcon = { Icon(Icons.Filled.Bookmark, contentDescription = null) },
                )
            }
            DropdownMenuItem(
                text = { Text("Dark mode") },
                onClick = { themeViewModel.toggleDarkMode() },
                leadingIcon = { Icon(Icons.Filled.DarkMode, contentDescription = null) },
                trailingIcon = {
                    Switch(
                        checked = mode == ThemeMode.DARK,
                        onCheckedChange = { themeViewModel.toggleDarkMode() },
                    )
                },
            )
            DropdownMenuItem(
                text = { Text("Use system theme") },
                onClick = {
                    themeViewModel.setThemeMode(ThemeMode.SYSTEM)
                    expanded = false
                },
                enabled = mode != ThemeMode.SYSTEM,
            )
            DropdownMenuItem(
                text = { Text("Export saved items") },
                enabled = currentItems.isNotEmpty(),
                onClick = {
                    expanded = false
                    // Shared as a file stream: the full export (post HTML included) can
                    // exceed the binder transaction limit if passed inline as EXTRA_TEXT.
                    exportViewModel.exportToFile(context, currentItems) { uri ->
                        val exportIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "Marginal Reader saved items")
                            putExtra(Intent.EXTRA_STREAM, uri)
                            clipData = ClipData.newRawUri(null, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(exportIntent, "Export saved items"))
                    }
                },
                leadingIcon = { Icon(Icons.Filled.FileDownload, contentDescription = null) },
            )
            DropdownMenuItem(
                text = { Text("Marginal Revolution") },
                onClick = {
                    expanded = false
                    uriHandler.openUri(MR_URL)
                },
                leadingIcon = { Icon(Icons.Filled.OpenInBrowser, contentDescription = null) },
            )
            DropdownMenuItem(
                text = { Text("Conversations with Tyler") },
                onClick = {
                    expanded = false
                    uriHandler.openUri(CWT_URL)
                },
                leadingIcon = { Icon(Icons.Filled.OpenInBrowser, contentDescription = null) },
            )
            if (onOpenAbout != null) {
                DropdownMenuItem(
                    text = { Text("About") },
                    onClick = {
                        expanded = false
                        onOpenAbout()
                    },
                    leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
                )
            }
        }
    }
}

@HiltViewModel
class SavedExportViewModel @Inject constructor(
    savedRepository: SavedRepository,
) : ViewModel() {

    val savedItems: StateFlow<List<SavedItem>?> = savedRepository.observeSavedItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun exportToFile(context: Context, items: List<SavedItem>, onReady: (Uri) -> Unit) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val uri = withContext(Dispatchers.IO) {
                val dir = File(appContext.cacheDir, "exports").apply { mkdirs() }
                val file = File(dir, "marginal-reader-saved.json")
                file.writeText(exportJson(items))
                FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
            }
            onReady(uri)
        }
    }

    fun exportJson(items: List<SavedItem>): String {
        val payload = buildJsonObject {
            put("app", "Marginal Reader")
            put("exportedAtEpochMs", System.currentTimeMillis())
            put("itemCount", items.size)
            put(
                "items",
                buildJsonArray {
                    items.forEach { item ->
                        add(
                            buildJsonObject {
                                put("id", item.id)
                                put("type", item.type.name)
                                put("sourceLink", item.sourceLink)
                                put("title", item.title)
                                put("author", item.author)
                                put("parentTitle", item.parentTitle)
                                put("excerpt", item.excerpt)
                                put("savedAtEpochMs", item.savedAtEpochMs)
                                put("contentHtml", item.post?.contentHtml.orEmpty())
                                put("publishedAt", item.post?.publishedAt?.toString())
                                put("categories", item.post?.categories?.joinToString("|").orEmpty())
                                put("commentCount", item.post?.commentCount)
                            },
                        )
                    }
                },
            )
        }
        return Json { prettyPrint = true }.encodeToString(JsonObject.serializer(), payload)
    }
}
