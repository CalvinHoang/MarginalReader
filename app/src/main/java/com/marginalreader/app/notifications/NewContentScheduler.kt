package com.marginalreader.app.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.marginalreader.app.data.preferences.NotificationPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Schedules or cancels the periodic new-content check to match settings. */
@Singleton
class NewContentScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val notificationPreferences: NotificationPreferences,
) {
    /**
     * Aligns scheduled work with the current settings. [rescheduleInterval]
     * replaces the existing cycle (used when the user changes frequency);
     * otherwise an already-running cycle is left untouched.
     */
    fun sync(rescheduleInterval: Boolean = false) {
        val workManager = WorkManager.getInstance(context)
        // Remove the pre-source-splitting schedule so it can't duplicate fetches.
        workManager.cancelUniqueWork(LEGACY_PERIODIC_WORK)

        val hours = notificationPreferences.checkIntervalHours.value.toLong()
        val policy = if (rescheduleInterval) {
            ExistingPeriodicWorkPolicy.REPLACE
        } else {
            ExistingPeriodicWorkPolicy.KEEP
        }
        syncSource(
            workManager = workManager,
            enabled = notificationPreferences.notifyMrPosts.value,
            uniqueName = POSTS_PERIODIC_WORK,
            source = NewContentWorker.SOURCE_POSTS,
            hours = hours,
            policy = policy,
        )
        syncSource(
            workManager = workManager,
            enabled = notificationPreferences.notifyCwtEpisodes.value,
            uniqueName = EPISODES_PERIODIC_WORK,
            source = NewContentWorker.SOURCE_EPISODES,
            hours = hours,
            policy = policy,
        )
    }

    private fun syncSource(
        workManager: WorkManager,
        enabled: Boolean,
        uniqueName: String,
        source: String,
        hours: Long,
        policy: ExistingPeriodicWorkPolicy,
    ) {
        if (!enabled) {
            workManager.cancelUniqueWork(uniqueName)
            return
        }
        val request = PeriodicWorkRequestBuilder<NewContentWorker>(hours, TimeUnit.HOURS)
            .setConstraints(networkConstraints())
            .setInputData(workDataOf(NewContentWorker.KEY_SOURCE to source))
            .build()
        workManager.enqueueUniquePeriodicWork(
            uniqueName,
            policy,
            request,
        )
    }

    /**
     * Runs one check now. Called when a toggle is switched on so the "last
     * seen" baseline is recorded immediately instead of at the first cycle.
     */
    fun checkPostsNow() = checkNow(POSTS_IMMEDIATE_WORK, NewContentWorker.SOURCE_POSTS)

    fun checkEpisodesNow() = checkNow(EPISODES_IMMEDIATE_WORK, NewContentWorker.SOURCE_EPISODES)

    private fun checkNow(uniqueName: String, source: String) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueName,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<NewContentWorker>()
                .setConstraints(networkConstraints())
                .setInputData(workDataOf(NewContentWorker.KEY_SOURCE to source))
                .build(),
        )
    }

    private fun networkConstraints(): Constraints =
        Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

    private companion object {
        const val LEGACY_PERIODIC_WORK = "new-content-periodic"
        const val POSTS_PERIODIC_WORK = "new-content-posts-periodic"
        const val EPISODES_PERIODIC_WORK = "new-content-episodes-periodic"
        const val POSTS_IMMEDIATE_WORK = "new-content-posts-now"
        const val EPISODES_IMMEDIATE_WORK = "new-content-episodes-now"
    }
}
