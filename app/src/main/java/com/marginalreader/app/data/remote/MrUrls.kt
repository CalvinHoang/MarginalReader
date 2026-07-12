package com.marginalreader.app.data.remote

import java.net.URLEncoder

object MrUrls {
    const val BASE = "https://marginalrevolution.com"
    const val RECENT_FEED = "$BASE/feed"

    // Verified URL shapes (the site's permalink base for archives is /marginalrevolution/):
    //   category feed: /marginalrevolution/category/{slug}/feed
    //   author feed:   /marginalrevolution/author/{slug}/feed   (e.g. tyler-cowen, alex-tabarrok)
    //   search feed:   /?s={query}&feed=rss2
    fun categoryFeed(slug: String) = "$BASE/marginalrevolution/category/${slugify(slug)}/feed"
    fun authorFeed(slug: String) = "$BASE/marginalrevolution/author/${slugify(slug)}/feed"
    fun searchFeed(query: String) = "$BASE/?s=${URLEncoder.encode(query.trim(), "UTF-8")}&feed=rss2"
    fun searchTitle(query: String) = "\"${query.trim()}\""

    /** Where "comment on the site" should land: the post's comment form anchor. */
    fun respondUrl(postLink: String) = "$postLink#respond"

    /**
     * WordPress paginates every feed with ?paged=N (page 1 is the bare URL);
     * requesting past the last page returns HTTP 404, which callers treat as end-of-feed.
     */
    fun paged(feedUrl: String, page: Int): String = when {
        page <= 1 -> feedUrl
        '?' in feedUrl -> "$feedUrl&paged=$page"
        else -> "$feedUrl?paged=$page"
    }

    /** Strips query string/fragment so feed links and page links compare equal. */
    fun canonical(link: String) = link.substringBefore('?').substringBefore('#').trimEnd('/')

    /** Resolves protocol-relative and site-relative URLs found in post HTML. */
    fun absolute(url: String): String = when {
        url.startsWith("//") -> "https:$url"
        url.startsWith("/") -> "$BASE$url"
        else -> url
    }

    /** Converts embeds and short links to URLs Android can hand to the YouTube app/browser. */
    fun browsableUrl(url: String): String {
        val absoluteUrl = absolute(url)
        youtubeVideoId(absoluteUrl)?.let { id ->
            return "https://www.youtube.com/watch?v=$id"
        }
        return absoluteUrl
    }

    /** Thumbnail for a YouTube embed so post bodies can show an inline video card. */
    fun youtubeThumbnail(url: String): String? =
        youtubeVideoId(absolute(url))?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }

    fun isSearchUrl(url: String): Boolean {
        val normalized = absolute(url)
        return normalized.startsWith(BASE) && Regex("[?&]s=").containsMatchIn(normalized)
    }

    private fun slugify(raw: String) = raw.trim().lowercase().replace(Regex("\\s+"), "-")

    // Hoisted: youtubeVideoId runs for every anchor href during post parsing.
    // The watch form must be matched too — browsableUrl normalizes embeds to it,
    // and thumbnails are looked up after that normalization.
    private val youtubeIdPatterns = listOf(
        Regex("^https?://(?:www\\.)?youtube(?:-nocookie)?\\.com/embed/([^/?#&]+)", RegexOption.IGNORE_CASE),
        Regex("^https?://(?:www\\.)?youtube\\.com/shorts/([^/?#&]+)", RegexOption.IGNORE_CASE),
        Regex("^https?://(?:www\\.)?youtu\\.be/([^/?#&]+)", RegexOption.IGNORE_CASE),
        Regex("^https?://(?:www\\.)?youtube\\.com/watch\\?(?:[^#]*&)?v=([^&#]+)", RegexOption.IGNORE_CASE),
    )

    private fun youtubeVideoId(url: String): String? =
        youtubeIdPatterns.firstNotNullOfOrNull { it.find(url)?.groupValues?.getOrNull(1) }
}
