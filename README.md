# Marginal Reader

A native Android reader for [Marginal Revolution](https://marginalrevolution.com), with the
site's green theming and typography (Roboto Flex headings, Open Sans UI, Merriweather post body).

## What it does beyond RSS

- **Native threaded comments** — each post page embeds its full comment tree as JSON
  (`div.comment_thread[data-json]`, rendered on the web by the endless_thread plugin);
  the app parses that directly, so nesting, vote counts, and dates all come through.
  Sortable by Top / Newest / Oldest like the site.
- **Comment on the site** — posting stays on marginalrevolution.com (the form is protected
  by Cloudflare Turnstile); the app deep-links to the post's `#respond` anchor.
- **Save posts** — bookmark posts to Room for offline reading.
- **Saved views** — pin category, author, or search feeds as chips next to the Recent view.

## Data sources (all verified against the live site)

| What | Where |
|------|-------|
| Recent posts | `https://marginalrevolution.com/feed` (full content in `content:encoded`) |
| Category feed | `/marginalrevolution/category/{slug}/feed` |
| Author feed | `/marginalrevolution/author/{slug}/feed` |
| Search feed | `/?s={query}&feed=rss2` |
| Comments | post page HTML → `div.comment_thread[data-json]` |

The site sits behind Cloudflare bot protection; all requests send a browser-like
User-Agent (see `NetworkModule`). The WordPress REST API is disabled for anonymous
users, which is why the app reads feeds and page-embedded JSON instead.

## Stack

Single-module Compose app: Material 3, Hilt, Room, OkHttp, jsoup, kotlinx-serialization,
Coil. Post/comment HTML is rendered natively via a small block parser
(`ui/components/HtmlBlocks.kt`) — no WebViews.

## Build

```
./gradlew assembleDebug
```
