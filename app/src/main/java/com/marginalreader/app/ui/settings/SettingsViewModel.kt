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
import com.marginalreader.app.domain.model.SavedItem
import com.marginalreader.app.notifications.NewContentScheduler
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

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val themePreferences: ThemePreferences,
    private val notificationPreferences: NotificationPreferences,
    private val scheduler: NewContentScheduler,
    savedRepository: SavedRepository,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = themePreferences.themeMode
    val notifyMrPosts: StateFlow<Boolean> = notificationPreferences.notifyMrPosts
    val notifyCwtEpisodes: StateFlow<Boolean> = notificationPreferences.notifyCwtEpisodes
    val checkIntervalHours: StateFlow<Int> = notificationPreferences.checkIntervalHours

    val savedItems: StateFlow<List<SavedItem>?> = savedRepository.observeSavedItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setThemeMode(mode: ThemeMode) = themePreferences.setThemeMode(mode)

    fun setNotifyMrPosts(enabled: Boolean) {
        notificationPreferences.setNotifyMrPosts(enabled)
        scheduler.sync()
        if (enabled) {
            // Treat re-enabling as a new subscription so the current feed is
            // the baseline rather than a backlog of items from while it was off.
            notificationPreferences.lastSeenPostLink = null
            scheduler.checkNow()
        }
    }

    fun setNotifyCwtEpisodes(enabled: Boolean) {
        notificationPreferences.setNotifyCwtEpisodes(enabled)
        scheduler.sync()
        if (enabled) {
            notificationPreferences.lastSeenEpisodeUrl = null
            scheduler.checkNow()
        }
    }

    fun setCheckIntervalHours(hours: Int) {
        notificationPreferences.setCheckIntervalHours(hours)
        scheduler.sync(rescheduleInterval = true)
    }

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
