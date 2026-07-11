package com.marginalreader.app.ui.settings

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marginalreader.app.data.preferences.NotificationPreferences
import com.marginalreader.app.data.preferences.ThemeMode
import com.marginalreader.app.data.preferences.ThemePreferences
import com.marginalreader.app.data.repository.SavedRepository
import com.marginalreader.app.notifications.NewContentScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val themePreferences: ThemePreferences,
    private val notificationPreferences: NotificationPreferences,
    private val scheduler: NewContentScheduler,
    private val savedRepository: SavedRepository,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = themePreferences.themeMode
    val notifyMrPosts: StateFlow<Boolean> = notificationPreferences.notifyMrPosts
    val notifyCwtEpisodes: StateFlow<Boolean> = notificationPreferences.notifyCwtEpisodes
    val checkIntervalHours: StateFlow<Int> = notificationPreferences.checkIntervalHours

    val savedItemCount: StateFlow<Int?> = savedRepository.observeSavedItemCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setThemeMode(mode: ThemeMode) = themePreferences.setThemeMode(mode)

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
}
