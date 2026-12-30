package com.marginalreader.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.charset.Charset
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Non-2xx response; pagination relies on catching 404 as end-of-feed. */
class HttpStatusException(val code: Int, url: String) : IOException("HTTP $code fetching $url")

@Singleton
class MrClient @Inject constructor(
    okHttpClient: OkHttpClient,
) {
    // Disable automatic redirects so every redirect hop is checked against ApprovedUrls.
    private val safeClient: OkHttpClient = okHttpClient.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    suspend fun fetchString(url: String): String = withContext(Dispatchers.IO) {
        executeWithApprovedRedirects(
            initialUrl = ApprovedUrls.requireApproved(url),
            buildRequest = { target ->
                Request.Builder()
                    .url(target)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .build()
            },
        ) { response, finalUrl ->
            if (!response.isSuccessful) throw HttpStatusException(response.code, finalUrl.toString())
            val body = response.body
            val declaredLength = body.contentLength()
            if (declaredLength > MAX_RESPONSE_BYTES) {
                throw IOException("HTTP response exceeds max size ($MAX_RESPONSE_BYTES bytes)")
            }
            val charset = body.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
            readBoundedString(body.byteStream(), MAX_RESPONSE_BYTES, charset)
        }
    }

    /** Lightweight existence check used to discover the final RSS archive page. */
    suspend fun pageExists(url: String): Boolean = withContext(Dispatchers.IO) {
        val approved = ApprovedUrls.requireApproved(url)
        val headResult = executeWithApprovedRedirects(
            initialUrl = approved,
            buildRequest = { target -> Request.Builder().url(target).head().build() },
        ) { response, finalUrl ->
            when {
                response.isSuccessful -> true
                response.code == 404 -> false
                response.code == 405 || response.code == 501 -> null
                else -> throw HttpStatusException(response.code, finalUrl.toString())
            }
        }
        headResult ?: pageExistsWithGet(approved)
    }

    private suspend fun pageExistsWithGet(url: HttpUrl): Boolean =
        executeWithApprovedRedirects(
            initialUrl = url,
            buildRequest = { target ->
                Request.Builder()
                    .url(target)
                    .header("Range", "bytes=0-0")
                    .get()
                    .build()
            },
        ) { response, finalUrl ->
            when {
                response.isSuccessful -> true
                response.code == 404 -> false
                else -> throw HttpStatusException(response.code, finalUrl.toString())
            }
        }

    private suspend fun <T> executeWithApprovedRedirects(
        initialUrl: HttpUrl,
        buildRequest: (HttpUrl) -> Request,
        handleResponse: (Response, HttpUrl) -> T,
    ): T {
        var currentUrl = initialUrl
        for (hop in 0..MAX_REDIRECTS) {
            val response = safeClient.newCall(buildRequest(currentUrl)).awaitCancellable()
            val location = response.header("Location")
            if (response.code in REDIRECT_CODES && !location.isNullOrBlank()) {
                response.close()
                if (hop == MAX_REDIRECTS) throw IOException("Too many redirects fetching $initialUrl")
                val nextUrl = currentUrl.resolve(location)
                    ?: throw SecurityException("Invalid redirect target: $location")
                if (!ApprovedUrls.isApproved(nextUrl)) {
                    throw SecurityException("Redirect to unapproved host rejected: ${nextUrl.scheme}://${nextUrl.host}")
                }
                currentUrl = nextUrl
                continue
            }
            return response.use { handleResponse(it, currentUrl) }
        }
        throw IOException("Too many redirects fetching $initialUrl")
    }

    private suspend fun Call.awaitCancellable(): Response = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                if (cont.isActive) {
                    cont.resume(response)
                } else {
                    response.close()
                }
            }
        })
    }

    companion object {
        internal const val MAX_RESPONSE_BYTES = 8 * 1024 * 1024
        private const val MAX_REDIRECTS = 5
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

        internal fun readBoundedString(
            input: InputStream,
            maxBytes: Int = MAX_RESPONSE_BYTES,
            charset: Charset = Charsets.UTF_8,
        ): String {
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                total += n
                if (total > maxBytes) {
                    throw IOException("HTTP response exceeds max size ($maxBytes bytes)")
                }
                out.write(buf, 0, n)
            }
            return out.toString(charset.name())
        }
    }
}
