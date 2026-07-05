package com.marginalreader.app.di

import android.content.Context
import androidx.room.Room
import com.marginalreader.app.data.local.MrDatabase
import com.marginalreader.app.data.local.SavedPostDao
import com.marginalreader.app.data.local.SavedViewDao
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
        Room.databaseBuilder(context, MrDatabase::class.java, "marginalreader.db").build()

    @Provides
    fun provideSavedPostDao(db: MrDatabase): SavedPostDao = db.savedPostDao()

    @Provides
    fun provideSavedViewDao(db: MrDatabase): SavedViewDao = db.savedViewDao()
}
