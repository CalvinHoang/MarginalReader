package com.marginalreader.app.ui.settings

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.preferences.LineSpacingOption
import com.marginalreader.app.data.preferences.NotificationPreferences
import com.marginalreader.app.data.preferences.ReadingPreferences
import com.marginalreader.app.data.preferences.ThemeMode
import com.marginalreader.app.data.preferences.ThemePreferences
import com.marginalreader.app.data.repository.ReadingStateRepository
import com.marginalreader.app.data.repository.SavedImportSummary
import com.marginalreader.app.data.repository.SavedRepository
import com.marginalreader.app.notifications.NewContentScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

sealed interface ImportUiState {
    data object Idle : ImportUiState
    data object Importing : ImportUiState
    data class Success(val summary: SavedImportSummary) : ImportUiState
    data class Error(val message: String) : ImportUiState
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val themePreferences: ThemePreferences,
    private val readingPreferences: ReadingPreferences,
    private val notificationPreferences: NotificationPreferences,
    private val scheduler: NewContentScheduler,
    private val savedRepository: SavedRepository,
    private val readingStateRepository: ReadingStateRepository,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = themePreferences.themeMode
    val textScale: StateFlow<Float> = readingPreferences.textScale
    val lineSpacing: StateFlow<LineSpacingOption> = readingPreferences.lineSpacing
    val notifyMrPosts: StateFlow<Boolean> = notificationPreferences.notifyMrPosts
    val notifyCwtEpisodes: StateFlow<Boolean> = notificationPreferences.notifyCwtEpisodes
    val checkIntervalHours: StateFlow<Int> = notificationPreferences.checkIntervalHours

    val savedItemCount: StateFlow<Int?> = savedRepository.observeSavedItemCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _importState = MutableStateFlow<ImportUiState>(ImportUiState.Idle)
    val importState: StateFlow<ImportUiState> = _importState.asStateFlow()

    fun setThemeMode(mode: ThemeMode) = themePreferences.setThemeMode(mode)

    fun setTextScale(scale: Float) = readingPreferences.setTextScale(scale)

    fun setLineSpacing(option: LineSpacingOption) = readingPreferences.setLineSpacing(option)

    fun setNotifyMrPosts(enabled: Boolean) {
        notificationPreferences.setNotifyMrPosts(enabled)
        scheduler.sync()
        if (enabled) {
            // Treat re-enabling as a new subscription so the current feed is
            // the baseline rather than a backlog of items from while it was off.
            notificationPreferences.lastSeenPostLink = null
            scheduler.checkPostsNow()
        }
    }

    fun setNotifyCwtEpisodes(enabled: Boolean) {
        notificationPreferences.setNotifyCwtEpisodes(enabled)
        scheduler.sync()
        if (enabled) {
            notificationPreferences.lastSeenEpisodeUrl = null
            scheduler.checkEpisodesNow()
        }
    }

    fun setCheckIntervalHours(hours: Int) {
        notificationPreferences.setCheckIntervalHours(hours)
        scheduler.sync(rescheduleInterval = true)
    }

    fun exportToFile(context: Context, onReady: (Uri) -> Unit) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val uri = withContext(Dispatchers.IO) {
                val dir = File(appContext.cacheDir, "exports").apply { mkdirs() }
                val file = File(dir, "marginal-reader-saved.json")
                SavedItemsExporter.write(file) { limit, offset ->
                    savedRepository.getSavedItemsPage(limit, offset)
                }
                FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
            }
            onReady(uri)
        }
    }

    fun importFromUri(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        _importState.value = ImportUiState.Importing
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = appContext.contentResolver.openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: throw IllegalArgumentException("Could not open the selected file.")
                    val parsed = SavedItemsImporter.parse(raw)
                    savedRepository.importItems(parsed.items, parseFailures = parsed.failed)
                }
            }
            _importState.value = result.fold(
                onSuccess = { ImportUiState.Success(it) },
                onFailure = { ImportUiState.Error(it.message ?: "Import failed.") },
            )
        }
    }

    fun dismissImportResult() {
        _importState.value = ImportUiState.Idle
    }

    fun clearReadingHistory(onCleared: () -> Unit = {}) {
        viewModelScope.launch {
            readingStateRepository.clearHistory()
            onCleared()
        }
    }
}
