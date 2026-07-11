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
    val mrPostUrl: String? = null,
)
