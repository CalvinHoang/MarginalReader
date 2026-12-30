package com.marginalreader.app.data.repository

import android.content.Context
import com.marginalreader.app.data.local.FeedCacheDao
import com.marginalreader.app.data.local.toCachedFeedEntity
import com.marginalreader.app.data.local.toPost
import com.marginalreader.app.data.remote.MrClient
import com.marginalreader.app.data.remote.MrUrls
import com.marginalreader.app.data.remote.RssParser
import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.feed.MarginalFeedProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import android.util.LruCache
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FeedRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val client: MrClient,
    private val parser: RssParser,
    private val feedCacheDao: FeedCacheDao,
) {
    // Bounded session cache so the detail screen can show a post without unbounded memory growth.
    private val postCache = LruCache<String, Post>(120)

    suspend fun fetchFeed(feedUrl: String, page: Int = 1): List<Post> {
        val xml = client.fetchString(MrUrls.paged(feedUrl, page))
        // Parsing a full feed page is heavy; keep it off the caller's (main) thread.
        val posts = withContext(Dispatchers.Default) { parser.parse(xml) }
        posts.forEach { postCache.put(it.link, it) }
        return posts
    }

    suspend fun loadCachedRecentFeed(): List<Post> =
        feedCacheDao.getRecentPosts().map { it.toPost() }.also { posts ->
            posts.forEach { if (postCache.get(it.link) == null) postCache.put(it.link, it) }
        }

    suspend fun lastFeedRefreshEpochMs(): Long? = feedCacheDao.lastCachedAt()

    suspend fun persistRecentFeed(posts: List<Post>, notifyFeedProvider: Boolean = true) {
        if (posts.isEmpty()) return
        val now = System.currentTimeMillis()
        val entities = posts
            .distinctBy { it.link }
            .take(MAX_CACHED_FEED_POSTS)
            .mapIndexed { index, post -> post.toCachedFeedEntity(index, now) }
        feedCacheDao.replaceRecentPosts(entities)
        if (notifyFeedProvider) {
            MarginalFeedProvider.notifyChanged(context)
        }
    }

    suspend fun pageExists(feedUrl: String, page: Int): Boolean =
        client.pageExists(MrUrls.paged(feedUrl, page))

    fun cachedPost(link: String): Post? =
        postCache.get(link) ?: postCache.get(MrUrls.canonical(link))

    suspend fun persistedPost(link: String): Post? {
        val cached = feedCacheDao.getPost(link) ?: feedCacheDao.getPost(MrUrls.canonical(link))
        return cached?.toPost()?.also { if (postCache.get(it.link) == null) postCache.put(it.link, it) }
    }

    suspend fun fetchPost(link: String): Post {
        val canonical = MrUrls.canonical(link)
        postCache.get(canonical)?.let { return it }
        val html = client.fetchString(canonical)
        return withContext(Dispatchers.Default) { parsePostPage(canonical, html) }.also {
            postCache.put(it.link, it)
        }
    }

    private fun parsePostPage(link: String, html: String): Post {
        val doc = Jsoup.parse(html, MrUrls.BASE)
        val article = doc.selectFirst("article, main, .post, body") ?: doc.body()
        val content = article.selectFirst(".entry-content, .post-content, .article-content")
            ?: article.selectFirst("article")
            ?: article
        val contentHtml = content.select("p, blockquote, ul, ol, pre, figure").joinToString("\n") { it.outerHtml() }
            .ifBlank { content.html() }
        val title = article.selectFirst("h1.entry-title, h1, .entry-title")
            ?.text()
            ?.trim()
            .orEmpty()
            .ifBlank { doc.title().substringBefore(" - Marginal REVOLUTION") }

        return Post(
            link = link,
            title = title,
            author = article.selectFirst(".author, .byline, [rel=author]")?.text()?.trim().orEmpty(),
            publishedAt = parsePublishedAt(doc.selectFirst("time[datetime], meta[property=article:published_time]")),
            categories = article.select(".cat-links a, a[rel=category tag], .category a")
                .map { it.text().trim() }
                .filter { it.isNotBlank() }
                .distinct(),
            contentHtml = contentHtml,
            excerpt = buildExcerpt(contentHtml),
            commentCount = null,
        )
    }

    private fun parsePublishedAt(element: org.jsoup.nodes.Element?): ZonedDateTime? {
        val raw = element?.attr("datetime")?.ifBlank { element.attr("content") }.orEmpty()
        return runCatching { ZonedDateTime.parse(raw) }
            .getOrElse {
                runCatching { ZonedDateTime.parse(raw, DateTimeFormatter.ISO_OFFSET_DATE_TIME) }.getOrNull()
            }
    }

    private fun buildExcerpt(html: String): String {
        val text = Jsoup.parse(html).text()
        return if (text.length <= 240) text else text.take(240).substringBeforeLast(' ') + "..."
    }

    private companion object {
        const val MAX_CACHED_FEED_POSTS = 100
    }
}
