package com.marginalreader.app.data.repository

import com.marginalreader.app.data.remote.ConversationParser
import com.marginalreader.app.data.remote.CwtUrls
import com.marginalreader.app.data.remote.MrClient
import com.marginalreader.app.domain.model.ConversationEpisode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConversationRepository @Inject constructor(
    private val client: MrClient,
    private val parser: ConversationParser,
) {
    private val cache = ConcurrentHashMap<String, ConversationEpisode>()

    suspend fun fetchLatest(): List<ConversationEpisode> {
        val html = client.fetchString(CwtUrls.EPISODES)
        val episodes = withContext(Dispatchers.Default) { parser.parseEpisodeList(html) }
        episodes.forEach { cache[it.url] = it }
        return episodes
    }

    suspend fun fetchEpisode(url: String): ConversationEpisode {
        cache[url]?.takeIf { it.transcriptHtml.isNotBlank() }?.let { return it }
        val html = client.fetchString(url)
        return withContext(Dispatchers.Default) { parser.parseEpisode(url, html) }.also {
            cache[it.url] = it
        }
    }
}
