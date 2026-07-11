package com.marginalreader.app

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import com.marginalreader.app.data.repository.ExploreRepository
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class MarginalReaderApplication : Application(), SingletonImageLoader.Factory {

    @Inject
    lateinit var imageLoader: dagger.Lazy<ImageLoader>

    @Inject
    lateinit var exploreRepository: dagger.Lazy<ExploreRepository>

    override fun onCreate() {
        super.onCreate()
        // Start filling the Explore pools now so the tab is warm by first tap.
        exploreRepository.get().warmUp()
    }

    override fun newImageLoader(context: Context): ImageLoader = imageLoader.get()
}
