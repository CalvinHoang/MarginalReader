package com.marginalreader.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Non-2xx response; pagination relies on catching 404 as end-of-feed. */
class HttpStatusException(val code: Int, url: String) : IOException("HTTP $code fetching $url")

@Singleton
class MrClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
) {
    suspend fun fetchString(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw HttpStatusException(response.code, url)
            response.body?.string() ?: throw IOException("Empty body from $url")
        }
    }
}
