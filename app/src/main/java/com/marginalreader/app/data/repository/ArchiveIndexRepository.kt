package com.marginalreader.app.data.repository

import com.marginalreader.app.data.local.ArchiveMetaEntity
import com.marginalreader.app.data.local.ExploreDao
import com.marginalreader.app.data.remote.MrUrls
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for how many RSS pages the archive has. The old
 * design ran a ~22-request binary search per Explore tab per session; this
 * one answers instantly from a compiled-in floor or the persisted count, and
 * re-verifies with a short upward probe at most once a day.
 */
@Singleton
class ArchiveIndexRepository @Inject constructor(
    private val feedRepository: FeedRepository,
    private val exploreDao: ExploreDao,
) {
    private val mutex = Mutex()

    @Volatile
    private var memo: Int? = null

    /**
     * Best known page count without touching the network. Safe to use for
     * random-page selection immediately: every page up to the real count
     * exists, so an understated count only narrows the pool, never 404s.
     */
    suspend fun knownPageCount(): Int =
        memo ?: exploreDao.archiveMeta()?.pageCount?.also { memo = it } ?: PAGE_FLOOR

    /**
     * Verified page count. Probes upward from the last known page when the
     * persisted value is older than [maxAgeMs]; the archive grows by roughly
     * a page a week, so the probe is normally two or three requests.
     */
    suspend fun refreshedPageCount(maxAgeMs: Long = DEFAULT_MAX_AGE_MS): Int = mutex.withLock {
        val meta = exploreDao.archiveMeta()
        val now = System.currentTimeMillis()
        if (meta != null && now - meta.updatedAtEpochMs < maxAgeMs) {
            memo = meta.pageCount
            return meta.pageCount
        }
        val start = maxOf(meta?.pageCount ?: 0, PAGE_FLOOR)
        val count = findLastArchivePageFrom(start) { page ->
            feedRepository.pageExists(MrUrls.RECENT_FEED, page)
        }
        memo = count
        exploreDao.upsertArchiveMeta(ArchiveMetaEntity(pageCount = count, updatedAtEpochMs = now))
        return count
    }

    private companion object {
        /**
         * Verified live 2026-07-11: page 2500 exists, page 2700 does not.
         * Must stay a lower bound — overstating it would make random picks 404.
         */
        const val PAGE_FLOOR = 2400
        const val DEFAULT_MAX_AGE_MS = 24L * 60 * 60 * 1000
    }
}
