package com.marginalreader.app.data.remote

object CwtUrls {
    const val BASE = "https://conversationswithtyler.com"
    const val EPISODES = "$BASE/episodes/"

    fun absolute(url: String): String = when {
        url.startsWith("//") -> "https:$url"
        url.startsWith("/") -> "$BASE$url"
        else -> url
    }.substringBefore('#')
}
