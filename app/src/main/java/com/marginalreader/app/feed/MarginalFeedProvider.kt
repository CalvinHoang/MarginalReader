package com.marginalreader.app.feed

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.marginalreader.app.BuildConfig
import com.marginalreader.app.MainActivity
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.data.repository.FeedRepository
import com.marginalreader.app.data.repository.SavedRepository
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.domain.model.toShortDisplayString
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@EntryPoint
@InstallIn(SingletonComponent::class)
interface MarginalFeedProviderEntryPoint {
    fun feedRepository(): FeedRepository
    fun savedRepository(): SavedRepository
}

/**
 * Read-only ContentProvider implementing the Lunar Home native reader feed contract.
 * Exposes masthead metadata (/meta) and latest Marginal Revolution posts (/posts)
 * without changing any in-app UI or behavior.
 */
class MarginalFeedProvider : ContentProvider() {

    private val matcher = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(AUTHORITY, PATH_META, CODE_META)
        addURI(AUTHORITY, PATH_POSTS, CODE_POSTS)
    }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        val ctx = context?.applicationContext ?: return null
        val ep = EntryPointAccessors.fromApplication(ctx, MarginalFeedProviderEntryPoint::class.java)
        return when (matcher.match(uri)) {
            CODE_META -> queryMeta(ep)
            CODE_POSTS -> {
                val limit = uri.getQueryParameter("limit")?.toIntOrNull()?.coerceIn(1, 100) ?: DEFAULT_LIMIT
                val offset = uri.getQueryParameter("offset")?.toIntOrNull()?.coerceAtLeast(0) ?: 0
                queryPosts(ep, offset, limit)
            }
            else -> null
        }
    }

    private fun queryMeta(ep: MarginalFeedProviderEntryPoint): Cursor {
        val cursor = MatrixCursor(arrayOf("title", "subtitle", "accent_color", "accent_on_color"))
        val subtitle = runCatching {
            runBlocking {
                val lastRefresh = ep.feedRepository().lastFeedRefreshEpochMs()
                formatMetaSubtitle(lastRefresh)
            }
        }.getOrDefault("Latest posts")
        cursor.addRow(arrayOf<Any?>(MASTHEAD_TITLE, subtitle, ACCENT_COLOR, ACCENT_ON_COLOR))
        return cursor
    }

    private fun queryPosts(ep: MarginalFeedProviderEntryPoint, offset: Int, limit: Int): Cursor {
        val cursor = MatrixCursor(
            arrayOf(
                "id",
                "title",
                "excerpt",
                "author",
                "source",
                "published_label",
                "is_saved",
                "open_extra_key",
            ),
        )
        val savedIds = runCatching {
            runBlocking { ep.savedRepository().observeSavedIds().first() }
        }.getOrDefault(emptySet())
        val posts = runCatching {
            runBlocking { loadRecentPosts(ep.feedRepository()) }
        }.getOrDefault(emptyList())

        val page = posts.drop(offset).take(limit)
        for (post in page) {
            val canonical = MrUrls.canonical(post.link)
            val isSaved = post.link in savedIds || canonical in savedIds
            cursor.addRow(
                arrayOf<Any?>(
                    stablePostId(post.link),
                    post.title,
                    post.excerpt,
                    post.author,
                    formatPostSource(post),
                    post.publishedAt?.toShortDisplayString().orEmpty(),
                    if (isSaved) 1 else 0,
                    MainActivity.EXTRA_OPEN_POST_ID,
                ),
            )
        }
        return cursor
    }

    private suspend fun loadRecentPosts(feedRepository: FeedRepository): List<Post> {
        val cached = feedRepository.loadCachedRecentFeed()
        val lastRefresh = feedRepository.lastFeedRefreshEpochMs() ?: 0L
        val now = System.currentTimeMillis()
        val isStale = cached.isEmpty() || (now - lastRefresh) >= REFRESH_STALE_MS
        if (!isStale) return cached

        val fetched = runCatching { feedRepository.fetchFeed(MrUrls.RECENT_FEED, page = 1) }.getOrNull()
        if (!fetched.isNullOrEmpty()) {
            val merged = (fetched + cached).distinctBy { it.link }
            runCatching { feedRepository.persistRecentFeed(merged, notifyFeedProvider = false) }
            return merged
        }
        return cached
    }

    override fun getType(uri: Uri): String? = when (matcher.match(uri)) {
        CODE_META -> "vnd.android.cursor.item/vnd.$AUTHORITY.meta"
        CODE_POSTS -> "vnd.android.cursor.dir/vnd.$AUTHORITY.posts"
        else -> null
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? =
        throw UnsupportedOperationException("MarginalFeedProvider is read-only")

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("MarginalFeedProvider is read-only")

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException("MarginalFeedProvider is read-only")

    companion object {
        const val AUTHORITY = "${BuildConfig.APPLICATION_ID}.lunarfeed"
        const val PATH_META = "meta"
        const val PATH_POSTS = "posts"
        val POSTS_URI: Uri
            get() = Uri.parse("content://$AUTHORITY/$PATH_POSTS")

        private const val CODE_META = 1
        private const val CODE_POSTS = 2
        private const val DEFAULT_LIMIT = 30
        private const val REFRESH_STALE_MS = 10L * 60L * 1000L

        private const val MASTHEAD_TITLE = "Marginal Revolution"
        private const val ACCENT_COLOR = 0xFF00C79F.toInt()
        private const val ACCENT_ON_COLOR = 0xFF111111.toInt()

        private val metaTimeFormatter: DateTimeFormatter =
            DateTimeFormatter.ofPattern("MMM d, h:mm a")

        /**
         * Deterministic non-negative 63-bit ID for a post's canonical URL so Lunar Home's
         * Long-based ReaderFeedClient.FeedPost.id can round-trip back to [MainActivity].
         */
        fun stablePostId(link: String): Long {
            val canonical = MrUrls.canonical(link)
            val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
            val raw = ByteBuffer.wrap(digest, 0, Long.SIZE_BYTES).long
            return raw and Long.MAX_VALUE
        }

        internal fun formatPostSource(post: Post): String {
            val count = post.commentCount
            return when {
                count != null && count > 0 -> if (count == 1) "1 comment" else "$count comments"
                post.categories.isNotEmpty() -> post.categories.first()
                else -> ""
            }
        }

        internal fun formatMetaSubtitle(lastRefreshEpochMs: Long?): String {
            if (lastRefreshEpochMs == null || lastRefreshEpochMs <= 0L) return "Latest posts"
            val formatted = Instant.ofEpochMilli(lastRefreshEpochMs)
                .atZone(ZoneId.systemDefault())
                .format(metaTimeFormatter)
            return "Updated $formatted"
        }

        fun notifyChanged(context: Context) {
            runCatching { context.contentResolver.notifyChange(POSTS_URI, null) }
        }
    }
}
