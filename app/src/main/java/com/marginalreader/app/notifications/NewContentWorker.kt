package com.marginalreader.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.annotation.SuppressLint
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.marginalreader.app.MainActivity
import com.marginalreader.app.R
import com.marginalreader.app.data.preferences.NotificationPreferences
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.data.repository.ConversationRepository
import com.marginalreader.app.data.repository.FeedRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Periodic check for new MR posts and CWT episodes. RSS has no push channel
 * and the app deliberately has no server, so polling on the user's chosen
 * interval is the only mechanism available. The first run after enabling only
 * records the newest items so users aren't spammed with old content.
 */
@HiltWorker
class NewContentWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val feedRepository: FeedRepository,
    private val conversationRepository: ConversationRepository,
    private val notificationPreferences: NotificationPreferences,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val (enabled, check) = when (inputData.getString(KEY_SOURCE)) {
            SOURCE_POSTS -> notificationPreferences.notifyMrPosts.value to ::checkPosts
            SOURCE_EPISODES -> notificationPreferences.notifyCwtEpisodes.value to ::checkEpisodes
            else -> return Result.failure()
        }
        if (!enabled || !canNotify()) return Result.success()

        return runCatching { check() }
            .fold(onSuccess = { Result.success() }, onFailure = { Result.retry() })
    }

    private suspend fun checkPosts() {
        val posts = feedRepository.fetchFeed(MrUrls.RECENT_FEED, 1)
        if (posts.isEmpty()) return
        val lastSeen = notificationPreferences.lastSeenPostLink
        notificationPreferences.lastSeenPostLink = posts.first().link
        if (lastSeen == null) return // Baseline run; nothing is "new" yet.

        val fresh = posts.takeWhile { it.link != lastSeen }.take(MAX_NOTIFICATIONS)
        fresh.asReversed().forEach { post ->
            notify(
                channelId = CHANNEL_POSTS,
                channelName = "New Marginal Revolution posts",
                notificationId = post.link.hashCode(),
                title = post.title,
                text = post.excerpt,
                openType = MainActivity.OPEN_TYPE_POST,
                openUrl = post.link,
            )
        }
    }

    private suspend fun checkEpisodes() {
        val episodes = conversationRepository.fetchLatest()
        if (episodes.isEmpty()) return
        val lastSeen = notificationPreferences.lastSeenEpisodeUrl
        notificationPreferences.lastSeenEpisodeUrl = episodes.first().url
        if (lastSeen == null) return

        val fresh = episodes.takeWhile { it.url != lastSeen }.take(MAX_NOTIFICATIONS)
        fresh.asReversed().forEach { episode ->
            notify(
                channelId = CHANNEL_EPISODES,
                channelName = "New Conversations with Tyler episodes",
                notificationId = episode.url.hashCode(),
                title = episode.title,
                text = episode.description,
                openType = MainActivity.OPEN_TYPE_EPISODE,
                openUrl = episode.url,
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun notify(
        channelId: String,
        channelName: String,
        notificationId: Int,
        title: String,
        text: String,
        openType: String,
        openUrl: String,
    ) {
        val manager = NotificationManagerCompat.from(applicationContext)
        manager.createNotificationChannel(
            NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_DEFAULT),
        )
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TYPE, openType)
            putExtra(MainActivity.EXTRA_OPEN_URL, openUrl)
        }
        val pending = PendingIntent.getActivity(
            applicationContext,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        if (canNotify()) {
            runCatching { manager.notify(notificationId, notification) }
        }
    }

    private fun canNotify(): Boolean {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            applicationContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()
    }

    companion object {
        const val KEY_SOURCE = "notification_source"
        const val SOURCE_POSTS = "posts"
        const val SOURCE_EPISODES = "episodes"

        private const val CHANNEL_POSTS = "new_posts"
        private const val CHANNEL_EPISODES = "new_episodes"
        private const val MAX_NOTIFICATIONS = 5
    }
}
