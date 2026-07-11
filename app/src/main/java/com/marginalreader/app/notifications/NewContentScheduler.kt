package com.marginalreader.app.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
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
        val anyEnabled = notificationPreferences.notifyMrPosts.value ||
            notificationPreferences.notifyCwtEpisodes.value
        if (!anyEnabled) {
            workManager.cancelUniqueWork(PERIODIC_WORK)
            return
        }
        val hours = notificationPreferences.checkIntervalHours.value.toLong()
        val request = PeriodicWorkRequestBuilder<NewContentWorker>(hours, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
            )
            .build()
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            if (rescheduleInterval) ExistingPeriodicWorkPolicy.REPLACE else ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    /**
     * Runs one check now. Called when a toggle is switched on so the "last
     * seen" baseline is recorded immediately instead of at the first cycle.
     */
    fun checkNow() {
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<NewContentWorker>()
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
                )
                .build(),
        )
    }

    private companion object {
        const val PERIODIC_WORK = "new-content-periodic"
        const val IMMEDIATE_WORK = "new-content-now"
    }
}
