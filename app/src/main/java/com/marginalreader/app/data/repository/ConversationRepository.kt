package com.marginalreader.app.data.repository

import com.marginalreader.app.data.remote.ConversationParser
import com.marginalreader.app.data.remote.CwtUrls
import com.marginalreader.app.data.remote.MrClient
import com.marginalreader.app.domain.model.ConversationEpisode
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
        val episodes = parser.parseEpisodeList(client.fetchString(CwtUrls.EPISODES))
        episodes.forEach { cache[it.url] = it }
        return episodes
    }

    suspend fun fetchEpisode(url: String): ConversationEpisode {
        cache[url]?.takeIf { it.transcriptHtml.isNotBlank() }?.let { return it }
        return parser.parseEpisode(url, client.fetchString(url)).also { cache[it.url] = it }
    }
}
