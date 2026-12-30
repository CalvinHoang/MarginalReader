package com.marginalreader.app.data.remote

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Enforces that all internal HTTP fetches and intent-provided URLs stay within
 * Marginal Revolution and Conversations with Tyler over HTTPS.
 */
object ApprovedUrls {

    private val approvedSuffixes = listOf(
        "marginalrevolution.com",
        "conversationswithtyler.com",
    )

    fun isApproved(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        val parsed = rawUrl.trim().toHttpUrlOrNull() ?: return false
        return isApproved(parsed)
    }

    fun isApproved(url: HttpUrl): Boolean {
        if (!url.isHttps) return false
        if (url.username.isNotEmpty() || url.password.isNotEmpty()) return false
        val host = url.host.lowercase().trimEnd('.')
        return approvedSuffixes.any { domain ->
            host == domain || host.endsWith(".$domain")
        }
    }

    fun requireApproved(rawUrl: String): HttpUrl {
        val parsed = rawUrl.trim().toHttpUrlOrNull()
            ?: throw SecurityException("Malformed URL rejected: $rawUrl")
        if (!isApproved(parsed)) {
            throw SecurityException("Unapproved URL host or scheme rejected: ${parsed.scheme}://${parsed.host}")
        }
        return parsed
    }
}
