package com.marginalreader.app.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Settings for background new-content checks, plus the worker's "what have I
 * already told the user about" markers. Same SharedPreferences + StateFlow
 * pattern as [ThemePreferences].
 */
@Singleton
class NotificationPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _notifyMrPosts = MutableStateFlow(prefs.getBoolean(KEY_NOTIFY_POSTS, false))
    val notifyMrPosts: StateFlow<Boolean> = _notifyMrPosts.asStateFlow()

    private val _notifyCwtEpisodes = MutableStateFlow(prefs.getBoolean(KEY_NOTIFY_EPISODES, false))
    val notifyCwtEpisodes: StateFlow<Boolean> = _notifyCwtEpisodes.asStateFlow()

    private val _checkIntervalHours =
        MutableStateFlow(prefs.getInt(KEY_INTERVAL_HOURS, DEFAULT_INTERVAL_HOURS))
    val checkIntervalHours: StateFlow<Int> = _checkIntervalHours.asStateFlow()

    fun setNotifyMrPosts(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_NOTIFY_POSTS, enabled) }
        _notifyMrPosts.value = enabled
    }

    fun setNotifyCwtEpisodes(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_NOTIFY_EPISODES, enabled) }
        _notifyCwtEpisodes.value = enabled
    }

    fun setCheckIntervalHours(hours: Int) {
        prefs.edit { putInt(KEY_INTERVAL_HOURS, hours) }
        _checkIntervalHours.value = hours
    }

    /** Newest post link the user has already been notified about (or seen at enable time). */
    var lastSeenPostLink: String?
        get() = prefs.getString(KEY_LAST_POST, null)
        set(value) = prefs.edit { putString(KEY_LAST_POST, value) }

    /** Newest episode URL the user has already been notified about. */
    var lastSeenEpisodeUrl: String?
        get() = prefs.getString(KEY_LAST_EPISODE, null)
        set(value) = prefs.edit { putString(KEY_LAST_EPISODE, value) }

    companion object {
        const val DEFAULT_INTERVAL_HOURS = 4
        val INTERVAL_OPTIONS_HOURS = listOf(1, 4, 12, 24)

        private const val KEY_NOTIFY_POSTS = "notify_mr_posts"
        private const val KEY_NOTIFY_EPISODES = "notify_cwt_episodes"
        private const val KEY_INTERVAL_HOURS = "notify_interval_hours"
        private const val KEY_LAST_POST = "notify_last_post_link"
        private const val KEY_LAST_EPISODE = "notify_last_episode_url"
    }
}
