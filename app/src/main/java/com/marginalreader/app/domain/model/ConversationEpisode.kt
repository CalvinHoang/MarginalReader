package com.marginalreader.app.domain.model

data class ConversationEpisode(
    val url: String,
    val title: String,
    val guest: String,
    val episodeNumber: Int?,
    val dateText: String,
    val description: String,
    val transcriptHtml: String = "",
    val youtubeUrl: String? = null,
)

/** In-app MR search for this episode's announcement post; null when there's nothing to search. */
fun ConversationEpisode.mrSearchQuery(): String? =
    mrConversationSearchQuery(guest.ifBlank { title })
