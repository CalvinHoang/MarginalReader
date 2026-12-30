package com.marginalreader.app

import android.app.Application
import android.content.Context
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.SingletonImageLoader
import com.marginalreader.app.data.repository.SavedRepository
import com.marginalreader.app.feed.MarginalFeedProvider
import com.marginalreader.app.notifications.NewContentScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class MarginalReaderApplication :
    Application(),
    SingletonImageLoader.Factory,
    Configuration.Provider {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Inject
    lateinit var imageLoader: dagger.Lazy<ImageLoader>

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var newContentScheduler: dagger.Lazy<NewContentScheduler>

    @Inject
    lateinit var savedRepository: dagger.Lazy<SavedRepository>

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        // Keep the periodic new-content check aligned with settings.
        newContentScheduler.get().sync()

        // Keep native launcher feeds (e.g. Lunar Home) in sync when bookmarks change.
        appScope.launch {
            savedRepository.get().observeSavedIds()
                .drop(1)
                .collect {
                    MarginalFeedProvider.notifyChanged(this@MarginalReaderApplication)
                }
        }
    }

    override fun newImageLoader(context: Context): ImageLoader = imageLoader.get()
}
