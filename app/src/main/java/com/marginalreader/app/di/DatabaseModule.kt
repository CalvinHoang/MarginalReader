package com.marginalreader.app.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import com.marginalreader.app.data.local.MrDatabase
import com.marginalreader.app.data.local.SavedPostDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import androidx.sqlite.db.SupportSQLiteDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val migration2To3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `saved_items` (
                    `id` TEXT NOT NULL,
                    `type` TEXT NOT NULL,
                    `sourceLink` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `author` TEXT NOT NULL,
                    `publishedEpochMs` INTEGER,
                    `categoriesCsv` TEXT NOT NULL,
                    `contentHtml` TEXT NOT NULL,
                    `excerpt` TEXT NOT NULL,
                    `commentCount` INTEGER,
                    `parentTitle` TEXT NOT NULL,
                    `savedAtEpochMs` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO saved_items (
                    id, type, sourceLink, title, author, publishedEpochMs,
                    categoriesCsv, contentHtml, excerpt, commentCount, parentTitle, savedAtEpochMs
                )
                SELECT
                    link, 'POST', link, title, author, publishedEpochMs,
                    categoriesCsv, contentHtml, excerpt, commentCount, '', savedAtEpochMs
                FROM saved_posts
                """.trimIndent(),
            )
            db.execSQL("DROP TABLE saved_posts")
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MrDatabase =
        Room.databaseBuilder(context, MrDatabase::class.java, "marginalreader.db")
            .addMigrations(migration2To3)
            // Dev installs exist from v1 (which had a saved_views table); saved posts
            // are refetchable, so a destructive rebuild beats writing migrations now.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideSavedPostDao(db: MrDatabase): SavedPostDao = db.savedPostDao()
}
