package com.marginalreader.app.data.repository

import com.marginalreader.app.data.local.ConversationCacheDao
import com.marginalreader.app.data.local.toCachedEntity
import com.marginalreader.app.data.local.toEpisode
import com.marginalreader.app.data.remote.ConversationParser
import com.marginalreader.app.data.remote.CwtUrls
import com.marginalreader.app.data.remote.MrClient
import com.marginalreader.app.domain.model.ConversationEpisode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.util.LruCache
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConversationRepository @Inject constructor(
    private val client: MrClient,
    private val parser: ConversationParser,
    private val cacheDao: ConversationCacheDao,
    private val savedRepository: SavedRepository,
) {
    private val cache = LruCache<String, ConversationEpisode>(MAX_CACHED_EPISODES)

    suspend fun loadCachedLatest(): List<ConversationEpisode> =
        cacheDao.getEpisodes().map { it.toEpisode() }.also { episodes ->
            episodes.forEach { if (cache.get(it.url) == null) cache.put(it.url, it) }
        }

    suspend fun fetchLatest(): List<ConversationEpisode> {
        val html = client.fetchString(CwtUrls.EPISODES)
        val episodes = withContext(Dispatchers.Default) { parser.parseEpisodeList(html) }
        val existingByUrl = cacheDao.getEpisodes().associateBy { it.url }
        val now = System.currentTimeMillis()
        val merged = episodes.map { ep ->
            val prior = existingByUrl[ep.url]
            if (prior != null && prior.transcriptHtml.isNotBlank()) {
                ep.copy(
                    transcriptHtml = prior.transcriptHtml,
                    youtubeUrl = ep.youtubeUrl ?: prior.youtubeUrl,
                )
            } else {
                ep
            }
        }
        merged.forEach { cache.put(it.url, it) }
        cacheDao.replaceEpisodes(
            merged.take(MAX_CACHED_EPISODES).mapIndexed { index, ep ->
                ep.toCachedEntity(position = index, cachedAtEpochMs = now)
            },
        )
        return merged
    }

    suspend fun fetchEpisode(url: String): ConversationEpisode {
        cache.get(url)?.takeIf { it.transcriptHtml.isNotBlank() }?.let { return it }
        savedRepository.getSavedConversation(url)
            ?.takeIf { it.transcriptHtml.isNotBlank() }
            ?.let { saved ->
                cache.put(saved.url, saved)
                return saved
            }
        return try {
            val html = client.fetchString(url)
            val parsed = withContext(Dispatchers.Default) { parser.parseEpisode(url, html) }
            cache.put(parsed.url, parsed)
            val existing = cacheDao.getEpisode(parsed.url)
            cacheDao.upsert(
                parsed.toCachedEntity(
                    position = existing?.position ?: MAX_CACHED_EPISODES,
                    cachedAtEpochMs = System.currentTimeMillis(),
                ),
            )
            parsed
        } catch (e: Exception) {
            cacheDao.getEpisode(url)?.toEpisode()?.takeIf { it.transcriptHtml.isNotBlank() }
                ?: savedRepository.getSavedConversation(url)
                ?: throw e
        }
    }

    private companion object {
        const val MAX_CACHED_EPISODES = 60
    }
}
