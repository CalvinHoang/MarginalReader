package com.marginalreader.app.data.repository

import android.content.Context
import com.marginalreader.app.data.local.ReadingStateDao
import com.marginalreader.app.data.local.ReadingStateEntity
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.feed.MarginalFeedProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Stores per-article/episode read status and scroll position locally in Room. */
@Singleton
class ReadingStateRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: ReadingStateDao,
) {
    fun observeReadUrls(): Flow<Set<String>> =
        dao.observeReadUrls().map { it.toSet() }

    suspend fun getState(url: String): ReadingStateEntity? =
        dao.get(canonical(url))

    suspend fun markRead(url: String, isRead: Boolean = true) {
        val key = canonical(url)
        val existing = dao.get(key)
        val now = System.currentTimeMillis()
        dao.upsert(
            ReadingStateEntity(
                canonicalUrl = key,
                isRead = isRead,
                lastOpenedEpochMs = existing?.lastOpenedEpochMs ?: now,
                scrollIndex = existing?.scrollIndex ?: 0,
                scrollOffsetPx = existing?.scrollOffsetPx ?: 0,
            ),
        )
        MarginalFeedProvider.notifyChanged(context)
    }

    suspend fun saveScrollPosition(url: String, scrollIndex: Int, scrollOffsetPx: Int) {
        val key = canonical(url)
        val existing = dao.get(key)
        val now = System.currentTimeMillis()
        dao.upsert(
            ReadingStateEntity(
                canonicalUrl = key,
                isRead = existing?.isRead ?: true,
                lastOpenedEpochMs = now,
                scrollIndex = scrollIndex.coerceAtLeast(0),
                scrollOffsetPx = scrollOffsetPx.coerceAtLeast(0),
            ),
        )
    }

    suspend fun clearHistory() {
        dao.clearAll()
        MarginalFeedProvider.notifyChanged(context)
    }

    private fun canonical(url: String): String = MrUrls.canonical(url)
}
