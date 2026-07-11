package com.marginalreader.app

import android.app.Application
import android.content.Context
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.SingletonImageLoader
import com.marginalreader.app.data.repository.ExploreRepository
import com.marginalreader.app.notifications.NewContentScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class MarginalReaderApplication :
    Application(),
    SingletonImageLoader.Factory,
    Configuration.Provider {

    @Inject
    lateinit var imageLoader: dagger.Lazy<ImageLoader>

    @Inject
    lateinit var exploreRepository: dagger.Lazy<ExploreRepository>

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var newContentScheduler: dagger.Lazy<NewContentScheduler>

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        // Start filling the Explore pools now so the tab is warm by first tap.
        exploreRepository.get().warmUp()
        // Keep the periodic new-content check aligned with settings.
        newContentScheduler.get().sync()
    }

    override fun newImageLoader(context: Context): ImageLoader = imageLoader.get()
}
