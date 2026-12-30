package com.marginalreader.app.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import com.marginalreader.app.data.local.ConversationCacheDao
import com.marginalreader.app.data.local.ExploreDao
import com.marginalreader.app.data.local.FeedCacheDao
import com.marginalreader.app.data.local.MrDatabase
import com.marginalreader.app.data.local.ReadingStateDao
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

    internal val migration2To3 = object : Migration(2, 3) {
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

    internal val migration3To4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `explore_posts` (
                    `link` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `author` TEXT NOT NULL,
                    `publishedEpochMs` INTEGER,
                    `categoriesCsv` TEXT NOT NULL,
                    `contentHtml` TEXT NOT NULL,
                    `excerpt` TEXT NOT NULL,
                    `commentCount` INTEGER,
                    `commentsMinedAtEpochMs` INTEGER,
                    `addedAtEpochMs` INTEGER NOT NULL,
                    PRIMARY KEY(`link`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `explore_comments` (
                    `id` TEXT NOT NULL,
                    `postLink` TEXT NOT NULL,
                    `postTitle` TEXT NOT NULL,
                    `commentId` INTEGER NOT NULL,
                    `author` TEXT NOT NULL,
                    `dateEpochMs` INTEGER,
                    `contentHtml` TEXT NOT NULL,
                    `upvotes` INTEGER NOT NULL,
                    `downvotes` INTEGER NOT NULL,
                    `voteTotal` INTEGER NOT NULL,
                    `addedAtEpochMs` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `archive_meta` (
                    `id` INTEGER NOT NULL,
                    `pageCount` INTEGER NOT NULL,
                    `updatedAtEpochMs` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
        }
    }

    internal val migration4To5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `cached_feed_posts` (
                    `link` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `author` TEXT NOT NULL,
                    `publishedEpochMs` INTEGER,
                    `categoriesCsv` TEXT NOT NULL,
                    `contentHtml` TEXT NOT NULL,
                    `excerpt` TEXT NOT NULL,
                    `commentCount` INTEGER,
                    `position` INTEGER NOT NULL,
                    `cachedAtEpochMs` INTEGER NOT NULL,
                    PRIMARY KEY(`link`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `cached_conversations` (
                    `url` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `guest` TEXT NOT NULL,
                    `episodeNumber` INTEGER,
                    `dateText` TEXT NOT NULL,
                    `description` TEXT NOT NULL,
                    `transcriptHtml` TEXT NOT NULL,
                    `youtubeUrl` TEXT,
                    `position` INTEGER NOT NULL,
                    `cachedAtEpochMs` INTEGER NOT NULL,
                    PRIMARY KEY(`url`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `reading_state` (
                    `canonicalUrl` TEXT NOT NULL,
                    `isRead` INTEGER NOT NULL,
                    `lastOpenedEpochMs` INTEGER NOT NULL,
                    `scrollIndex` INTEGER NOT NULL,
                    `scrollOffsetPx` INTEGER NOT NULL,
                    PRIMARY KEY(`canonicalUrl`)
                )
                """.trimIndent(),
            )
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MrDatabase =
        Room.databaseBuilder(context, MrDatabase::class.java, "marginalreader.db")
            .addMigrations(migration2To3, migration3To4, migration4To5)
            .build()

    @Provides
    fun provideSavedPostDao(db: MrDatabase): SavedPostDao = db.savedPostDao()

    @Provides
    fun provideExploreDao(db: MrDatabase): ExploreDao = db.exploreDao()

    @Provides
    fun provideFeedCacheDao(db: MrDatabase): FeedCacheDao = db.feedCacheDao()

    @Provides
    fun provideConversationCacheDao(db: MrDatabase): ConversationCacheDao = db.conversationCacheDao()

    @Provides
    fun provideReadingStateDao(db: MrDatabase): ReadingStateDao = db.readingStateDao()
}
