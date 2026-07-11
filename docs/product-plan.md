# Marginal Reader product plan

This is the working product-owner plan for the next major feature set. It is meant to keep design, coding, review, and QA aligned before implementation.

## Product direction

Marginal Reader should feel like a calm, serious reader for the Marginal Revolution universe: current posts, archive serendipity, comments, and Tyler-adjacent long-form conversations. The app should not feel like a generic RSS reader or a noisy social feed.

Updated navigation decision after UI review:

```text
Bottom tabs:
Feed        Explore        Conversations

Overflow menu:
Saved posts
Dark mode toggle
Use system theme
```

Depth is added inside Explore with swipeable sub-tabs:

```text
Explore:
Top Posts   Random Posts   Top Comments
```

Saved moved out of the bottom bar because it is a utility destination rather than a daily reading surface. Conversations moved into the third bottom slot because it deserves its own branding, color, and content model.

## Current UI alignment pass

Requirements for the current implementation pass:

- Bottom navigation should be icon-only.
- Bottom navigation should be tap-driven only; inner screen tabs own horizontal swiping.
- Feed should return to a clean MR-only latest feed.
- Explore should keep search and categories at the top, above `Top Posts`, `Random`, and `Top Comments`.
- Random should not show the `From the archive` explanatory block.
- Explore tab labels should render black.
- Explore, Saved, and Conversations should use the same black separator language as the Feed masthead.
- Saved should be opened from the three-dot menu, with a back arrow.
- Theme settings should be compact: dark/light toggle plus optional system theme reset.
- Conversations should be its own third panel with distinct Conversations with Tyler branding and coloring.
- True pull-to-refresh remains an open implementation item because the currently cached Compose Material3 dependency does not expose a clean pull-to-refresh API.

## Current baseline

- Feed already shows the current Marginal Revolution feed.
- Explore already has search, categories, and random archive posts.
- Saved already exists.
- Post detail already renders posts and threaded comments natively.
- The code already parses MR RSS comment counts and post-page comment JSON.
- Article detail already supports horizontal paging across a post deck.

## Goals

1. Make Feed and Explore richer without crowding the bottom navigation.
2. Turn Explore into a discovery surface for the MR archive.
3. Add Conversations with Tyler as a sibling reader surface, not a separate app.
4. Make post and comment text selectable/copyable where it helps serious reading.
5. Keep implementation incremental, testable, and shippable after each slice.

## Non-goals for the first pass

- No login/account system.
- No write/comment submission inside the app.
- No custom backend unless archive-wide ranking proves too expensive on-device.
- No exact popularity ranking unless MR exposes a reliable source for it.
- No YouTube API dependency for the MVP.

## UX requirements

### Global navigation

- Keep the bottom tabs as Feed, Explore, Saved.
- Do not add more bottom tabs for Conversations or comments.
- Use nested swipe sub-tabs inside Feed and Explore.
- Preserve scroll state independently for each sub-tab.
- Preserve loaded post decks independently for each sub-tab.
- Back behavior:
  - From detail screen, back returns to the originating sub-tab and scroll position.
  - Switching bottom tabs should not reset nested tab selection unless the app process is killed.

### Feed screen

Sub-tabs:

1. MR
   - Existing latest MR feed.
   - Infinite paging.
   - Opens posts into current post detail reader.

2. Conversations
   - Latest Conversations with Tyler episodes.
   - Each row should show guest/title, episode number if available, short description, and date if available.
   - Tapping opens a native detail screen when transcript data is available.
   - Episode detail should expose:
     - transcript
     - source page
     - video link when available
     - audio/podcast link later if easy

MVP cut:

- MR sub-tab plus Conversations list and source-page/video/transcript links.
- Native transcript reader can be second slice if parser work is larger than expected.

### Explore screen

Sub-tabs:

1. Top Posts
   - Randomized selection from high-comment-count MR posts.
   - "Top" means comment-count-ranked for MVP.
   - Should feel like "interesting archive posts," not a leaderboard.
   - Suggested label: "Top Posts" with helper text "Random high-discussion posts from the archive."

2. Random Posts
   - Existing random archive paginator.
   - Keep page-level randomization for now.
   - Add a short explanation that dates may jump because the list is sampled from the archive.

3. Top Comments
   - Randomized high-vote or high-engagement comments.
   - Each card shows comment excerpt, commenter, vote score, and parent post title/date.
   - Tapping a comment opens the parent post detail and scrolls to comments if practical.
   - If exact scroll-to-comment is too costly, open the parent post and show a "Comment from Explore" context card at top.

MVP cut:

- Ship Random Posts first because it exists.
- Add Top Posts using RSS comment counts.
- Gate Top Comments behind parser/index feasibility and performance testing.

### Saved screen

- No major redesign required for this feature set.
- Saved should eventually support saved MR posts and saved CWT episodes separately or with a simple type label.

## Selectable and copyable text

### Requirements

- Post detail title/body should be selectable.
- Comment body text should be selectable.
- Transcript text should be selectable.
- Feed list rows should remain optimized for tapping, not selection.
- Comment cards in Explore should have selectable comment text, but parent-post navigation should be a separate tap target or row action.

### Copy actions

MVP:

- Native Android text selection menu via Compose `SelectionContainer`.

Later:

- Overflow actions:
  - Copy text
  - Copy link
  - Copy citation
  - Open original

### Gesture risk

Selectable text can conflict with clickable cards. The rule should be:

- Detail screens: selection-first.
- List screens: tap-first.
- Comment cards: selectable body plus explicit "Open post" action.

## Data requirements

### MR posts

- Use existing WordPress RSS feed paging.
- Use existing `slash:comments` count as the MVP ranking signal for Top Posts.
- Keep canonical URLs as post identity.

### MR random posts

- Continue using archive page discovery plus shuffled page order.
- Current randomization is pseudo-random per session and sampled without replacement by page.
- Known tradeoff: posts may cluster by time period because each RSS page contains adjacent archive posts.

### MR top posts

Possible MVP algorithm:

1. Sample archive pages across the full page range.
2. Parse posts and comment counts from RSS.
3. Keep a bounded heap/list of highest-comment-count posts.
4. Shuffle the selected top pool before showing.
5. Cache the pool in memory for the session.

Open decision:

- Whether to build a lightweight persistent local index so Top Posts improves over time.

### MR top comments

Possible MVP algorithm:

1. Start from high-comment-count posts.
2. Fetch parent post pages.
3. Parse embedded comment JSON.
4. Flatten comments recursively.
5. Score comments by `voteTotal`, with optional minimum length.
6. Show a random sample from the scored pool.

Risks:

- Fetching many post pages is slower and heavier than RSS.
- Comment HTML/source structure could change.
- High-vote comments may not always be high-quality.
- Need careful caching to avoid re-fetching the same comments repeatedly.

### Conversations with Tyler

The official CWT site has an episodes index and individual episode pages with transcript content. Individual pages also expose a YouTube playlist/video link path. The MVP should parse the official site rather than depending on a third-party API.

Possible MVP:

- Fetch episodes index.
- Parse episode title, guest, description, episode number, and detail URL.
- Fetch detail page on demand.
- Parse transcript blocks from detail page.
- Extract outbound YouTube link when present.

Risks:

- CWT pages are HTML, not the same RSS model as MR.
- Transcript structure may require a dedicated parser.
- YouTube links may sometimes be playlist links rather than exact episode videos.

## Technical solution design

### Navigation

Add a reusable nested-tab component:

- `SwipeTabs`
  - tab labels
  - selected index
  - `HorizontalPager`
  - thin tab indicator
  - preserves per-page composition state

Use it in:

- `FeedScreen`
- `ExploreScreen`

Important implementation note:

- The app already uses a `HorizontalPager` for bottom-level Feed/Explore/Saved swiping. Nested horizontal pagers can create gesture ambiguity. The safest first implementation is either:
  - keep bottom tabs tap-driven and allow inner Feed/Explore swipe tabs, or
  - keep bottom swiping and make inner sub-tabs tap-driven until emulator testing proves nested swipes feel clean.

Recommendation:

- Prefer inner sub-tab swipe behavior because it matches the user's requested Twitter-like model.
- If the nested gestures feel sticky, disable horizontal swipe on the outer bottom pager and keep bottom navigation controlled by taps.

### View models

Feed:

- `FeedViewModel`
  - owns MR paginator
  - owns selected feed sub-tab
- `ConversationsViewModel`
  - loads episode list
  - loads detail/transcript as needed

Explore:

- `ExploreViewModel`
  - owns existing random archive paginator
  - owns top posts provider
  - owns top comments provider
  - owns selected explore sub-tab

### Data/repositories

Add:

- `ConversationsClient`
- `ConversationsParser`
- `ConversationsRepository`
- `TopPostsRepository` or `ArchiveDiscoveryRepository`
- `TopCommentsRepository`

Reuse:

- `FeedRepository`
- `CommentRepository`
- `RssParser`
- `CommentsParser`
- `MrUrls`

### Models

Add:

- `ConversationEpisode`
  - id/url
  - title
  - guest
  - episodeNumber
  - description
  - publishedAt
  - sourceUrl
  - videoUrl
  - transcriptHtml/plain blocks

- `FeaturedComment`
  - comment id
  - parent post link
  - parent post title
  - parent post date
  - author
  - contentHtml
  - voteTotal
  - depth

### Text selection

Use Compose `SelectionContainer` in:

- post title/body area
- comment body area
- transcript body area

Avoid wrapping whole clickable list rows in `SelectionContainer`.

## Implementation slices

### Slice 1: Nested tabs framework

Scope:

- Add reusable swipe tab component.
- Feed has MR and placeholder Conversations.
- Explore has Top Posts, Random Posts, Top Comments placeholders.
- Move current Random Posts into its sub-tab.

Acceptance criteria:

- Bottom nav remains Feed/Explore/Saved.
- Feed swipe tabs work.
- Explore swipe tabs work.
- Random Posts still loads and opens posts.
- Scroll state does not reset when switching tabs.

### Slice 2: Selectable post/comment text

Scope:

- Make post detail title/body selectable.
- Make comment body selectable.
- Verify links still open inside body content.

Acceptance criteria:

- Long press on article text shows Android selection handles.
- Long press on comment text shows Android selection handles.
- Tapping links inside article/comment content still works.
- Feed rows remain easy to tap.

### Slice 3: Top Posts

Scope:

- Build sampled high-comment-count archive pool.
- Display randomized high-comment-count posts.
- Open posts in the normal detail reader.

Acceptance criteria:

- Top Posts is not identical to latest feed.
- Posts shown have visible comment-count basis where available.
- Infinite/paginated loading works or clear "load more" works.
- Network errors are recoverable.

### Slice 4: Conversations list

Scope:

- Parse official CWT episodes index.
- Show latest episodes.
- Link to source page and YouTube when available.

Acceptance criteria:

- Conversations tab loads recent episodes.
- Tapping episode opens a detail/source view.
- YouTube/source links open externally.
- Failures do not break MR feed.

### Slice 5: Conversations transcript reader

Scope:

- Parse transcript from episode pages.
- Render transcript natively.
- Make transcript selectable.

Acceptance criteria:

- Transcript text renders in-app.
- Text is selectable/copyable.
- Source link remains available.

### Slice 6: Top Comments

Scope:

- Discover high-comment posts.
- Fetch and parse comments.
- Build featured comment cards.
- Link cards to parent post.

Acceptance criteria:

- Comments are drawn from multiple posts.
- Comment body is selectable/copyable.
- "Open post" goes to the correct parent post.
- App remains responsive during discovery.
- Cached results prevent repeated heavy fetching during one session.

## QA plan

For each implementation slice:

- Unit tests for parsers and URL builders.
- Build verification:
  - `.\gradlew.bat --no-daemon test lint assembleDebug --console=plain`
- Emulator verification:
  - install debug APK
  - launch app
  - verify Feed/Explore/Saved navigation
  - verify nested swipes
  - verify detail opening
  - verify text selection on detail screens
  - verify links open externally

## Release strategy

Recommended order:

1. Merge/preserve current Explore branch if acceptable.
2. Create a new branch for nested tabs and selection.
3. Ship Slice 1 and Slice 2 together if small.
4. Add Top Posts.
5. Add Conversations.
6. Add Top Comments last.

Top Comments should not block the cleaner navigation and selectable text work.

## Open product decisions

1. Should Explore keep Search and Categories?
   - Recommendation: yes, but put them under a small search/categories area above nested tabs or add a fourth Explore tab later.

2. Should "Top Posts" mean most comments?
   - Recommendation: yes for MVP, because MR RSS exposes comment counts.

3. Should Top Comments be vote-ranked or discussion-ranked?
   - Recommendation: vote-ranked first, with a minimum length filter.

4. Should CWT live under Feed or Explore?
   - Recommendation: Feed, because it is latest/current content and complements MR latest.

5. Should CWT be branded inside Marginal Reader?
   - Recommendation: yes, lightly: "Conversations" as a Feed sub-tab, with clear source links.

## Visibility and alignment checkpoints

Before coding each slice, confirm:

- exact tab labels
- whether placeholders are acceptable
- whether search/categories move, stay, or become their own Explore tab
- whether a branch should be pushed as draft PR after each slice

During coding:

- report which requirements are implemented
- report which requirements are deferred
- run build/test/lint before push
- install APK on emulator for interactive review when requested

After coding:

- provide APK path
- provide pushed branch/PR link if pushed
- list acceptance criteria passed/failed
- list open risks for the next slice
