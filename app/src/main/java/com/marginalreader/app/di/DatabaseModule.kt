package com.marginalreader.app.di

import android.content.Context
import androidx.room.Room
import com.marginalreader.app.data.local.MrDatabase
import com.marginalreader.app.data.local.SavedPostDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MrDatabase =
        Room.databaseBuilder(context, MrDatabase::class.java, "marginalreader.db")
            // Dev installs exist from v1 (which had a saved_views table); saved posts
            // are refetchable, so a destructive rebuild beats writing migrations now.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideSavedPostDao(db: MrDatabase): SavedPostDao = db.savedPostDao()
}
