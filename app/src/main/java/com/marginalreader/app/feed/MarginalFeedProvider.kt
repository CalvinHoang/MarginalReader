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
import com.marginalreader.app.R
import com.marginalreader.app.data.preferences.ThemeMode
import com.marginalreader.app.data.preferences.ThemePreferences
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.data.repository.FeedRepository
import com.marginalreader.app.data.repository.ReadingStateRepository
import com.marginalreader.app.data.repository.SavedRepository
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.domain.model.toShortDisplayString
import org.jsoup.Jsoup
import android.os.ParcelFileDescriptor
import java.io.FileNotFoundException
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
    fun readingStateRepository(): ReadingStateRepository
    fun themePreferences(): ThemePreferences
}

/**
 * Read-only ContentProvider implementing the Lunar Home native reader feed contract.
 * Exposes masthead metadata and the page's look (/meta), the latest Marginal Revolution
 * posts (/posts) and the fonts the look uses (/font/<file>). The look is decided here,
 * not in the launcher; the contract is in lunar-home's docs/reader-feeds.md.
 */
class MarginalFeedProvider : ContentProvider() {

    private val matcher = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(AUTHORITY, PATH_META, CODE_META)
        addURI(AUTHORITY, PATH_POSTS, CODE_POSTS)
        addURI(AUTHORITY, "$PATH_FONT/*", CODE_FONT)
    }

    override fun onCreate(): Boolean = true

    private val bulletsCache = android.util.LruCache<String, String>(64)

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        val ctx = context?.applicationContext ?: return null
        FeedCallerAuth.requireAuthorizedCaller(ctx)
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
        val cursor = MatrixCursor(arrayOf("title", "subtitle", "accent_color", "accent_on_color", "style"))
        val subtitle = runCatching {
            runBlocking {
                val lastRefresh = ep.feedRepository().lastFeedRefreshEpochMs()
                formatMetaSubtitle(lastRefresh)
            }
        }.getOrDefault("Latest posts")
        cursor.addRow(arrayOf<Any?>(MASTHEAD_TITLE, subtitle, ACCENT_COLOR, ACCENT_ON_COLOR, style(ep.themePreferences().themeMode.value)))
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
                "is_read",
                "section",
                "bullets",
                "comment_count",
                "open_extra_key",
            ),
        )
        val savedIds = runCatching {
            runBlocking { ep.savedRepository().observeSavedIds().first() }
        }.getOrDefault(emptySet())
        val readUrls = runCatching {
            runBlocking { ep.readingStateRepository().observeReadUrls().first() }
        }.getOrDefault(emptySet())
        val posts = runCatching {
            runBlocking { loadRecentPosts(ep.feedRepository()) }
        }.getOrDefault(emptyList())

        val page = posts.drop(offset).take(limit)
        for (post in page) {
            val canonical = MrUrls.canonical(post.link)
            val isSaved = post.link in savedIds || canonical in savedIds
            val cacheKey = "$canonical#${post.contentHtml.hashCode()}"
            val bullets = bulletsCache.get(cacheKey)
                ?: numberedLinks(Jsoup.parse(post.contentHtml).text()).joinToString("\n").also {
                    bulletsCache.put(cacheKey, it)
                }
            cursor.addRow(
                arrayOf<Any?>(
                    stablePostId(post.link),
                    post.title,
                    post.excerpt,
                    post.author,
                    post.categories.firstOrNull { it != "Uncategorized" }.orEmpty(),
                    post.publishedAt?.toShortDisplayString().orEmpty(),
                    if (isSaved) 1 else 0,
                    if (canonical in readUrls) 1 else 0,
                    post.publishedAt?.format(sectionFormatter).orEmpty(),
                    bullets,
                    post.commentCount,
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

    /** Serves the fonts [style] names, and nothing else. */
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val ctx = context?.applicationContext ?: throw FileNotFoundException(uri.toString())
        FeedCallerAuth.requireAuthorizedCaller(ctx)
        val font = FONTS[uri.lastPathSegment]
        if (matcher.match(uri) != CODE_FONT || mode != "r" || font == null) throw FileNotFoundException(uri.toString())
        val resources = context!!.resources
        return openPipeHelper(uri, "font/ttf", null, font) { output, _, _, _, id ->
            runCatching {
                ParcelFileDescriptor.AutoCloseOutputStream(output).use { out ->
                    resources.openRawResource(id!!).use { it.copyTo(out) }
                }
            }
        }
    }

    override fun getType(uri: Uri): String? = when (matcher.match(uri)) {
        CODE_META -> "vnd.android.cursor.item/vnd.$AUTHORITY.meta"
        CODE_POSTS -> "vnd.android.cursor.dir/vnd.$AUTHORITY.posts"
        CODE_FONT -> "font/ttf"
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
        const val PATH_FONT = "font"
        val POSTS_URI: Uri
            get() = Uri.parse("content://$AUTHORITY/$PATH_POSTS")

        private const val CODE_META = 1
        private const val CODE_POSTS = 2
        private const val CODE_FONT = 3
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

        private val sectionFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM")

        private val FONTS = mapOf(
            "roboto_flex_regular.ttf" to R.font.roboto_flex_regular,
            "roboto_flex_semibold.ttf" to R.font.roboto_flex_semibold,
            "roboto_flex_extrabold.ttf" to R.font.roboto_flex_extrabold,
            "merriweather_regular.ttf" to R.font.merriweather_regular,
        )

        // The theme's palettes. The light accent is a darker green, since the brand green is too pale to read on white.
        private const val LIGHT =
            """"background": "#FFFFFF", "text": "#111111", "muted": "#666666", "accent": "#007A62", "divider": "#E7E7E7""""
        private const val DARK =
            """"background": "#101312", "text": "#E8E6E1", "muted": "#A9AFAB", "accent": "#00C79F", "divider": "#2A2F2D""""

        /** The app's own look: MrHeader's masthead, the theme's type, and light unless the app is set to dark. */
        internal fun style(theme: ThemeMode): String = """{
            ${if (theme == ThemeMode.DARK) DARK else LIGHT},
            "title_size": 19, "lead_title_size": 27, "body_size": 14, "hide_read": false,
            "fonts": {
                "masthead": [{"file": "roboto_flex_regular.ttf"}, {"file": "roboto_flex_extrabold.ttf", "weight": 800}],
                "title": [{"file": "roboto_flex_semibold.ttf", "weight": 600}],
                "body": [{"file": "merriweather_regular.ttf"}],
                "meta": [{"file": "roboto_flex_regular.ttf"}, {"file": "roboto_flex_semibold.ttf", "weight": 600}]
            },
            "masthead": {
                "background": "#00C79F", "content": "#111111", "band": "#000000", "pinned": true, "show_subtitle": false,
                "parts": [{"text": "MARGINAL"}, {"text": "REVOLUTION", "weight": 800}]
            }
        }"""

        /**
         * The first few items of an "assorted links" post ("1. First 2. Second 3. ..."). Empty
         * unless the text opens with 1 and has at least three.
         */
        internal fun numberedLinks(postText: String): List<String> {
            val text = postText.replace(feedFooter, "")
            if (!text.startsWith("1. ")) return emptyList()
            val starts = mutableListOf<IntRange>()
            for (match in linkNumber.findAll(text)) {
                if (match.groupValues[1].toInt() == starts.size + 1) starts += match.range
            }
            if (starts.size < 3) return emptyList()
            return starts.mapIndexed { i, range ->
                text.substring(range.last + 1, starts.getOrNull(i + 1)?.first ?: text.length).trim().take(MAX_LINK_CHARS)
            }.take(MAX_LINKS)
        }

        private val linkNumber = Regex("""(?:^|\s)(\d{1,2})\.\s+""")
        /** WordPress ends every post in the feed with "The post <title> appeared first on <site>." */
        private val feedFooter = Regex("""\s*The post .{1,200} appeared first on [^.]{1,60}\.?\s*$""")
        private const val MAX_LINKS = 6
        private const val MAX_LINK_CHARS = 160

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
