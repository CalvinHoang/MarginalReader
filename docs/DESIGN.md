# Marginal Reader design notes

This document records the visual and interaction rules the app follows. It describes the current implementation and the reasoning behind it, so that new features can be judged against the same rules rather than styled case by case.

## Product position

Marginal Reader is a quality-of-life layer over Marginal Revolution, not a redesign of it. The website sorts by latest only; the app adds saving, search, categories, and archive discovery. Conversations with Tyler is included because it serves the same reader but lives on a separate website. The app should feel like a calm, serious reader — not a generic RSS client and not a social feed.

## Brand rule

The app carries two brand systems, and every screen belongs to exactly one of them.

1. **Marginal Revolution styling is the app default.** Any surface that is not specifically Conversations with Tyler content uses the MR palette. This includes the surfaces that have no website equivalent: Explore, Saved, the export flow, the overflow menu, and the About screen. These borrow the MR palette; there is no third "app identity."
2. **Conversations with Tyler styling is scoped to CWT content screens only** — the Conversations tab and episode detail. These use the CWT header gradient, not the MR green.
3. **Provenance decides the theme for mixed content.** The Saved screen lists posts, comments, and conversation episodes together; it is an MR-styled screen, and non-post items carry a small type label ("Comment", "Conversation") instead of bringing their own theme.

### Trademark boundary

The app imitates the sites' styling but never reproduces their logo artwork. The site's logo vector, its "small steps" slogan, and the Conversations with Tyler logo mark are not present anywhere in the app. Source names appear as printed text in the app's own type — the feed masthead prints "Marginal Revolution" and the CWT header prints "Conversations with Tyler" — which is nominative use of the names, not a copy of the marks. This boundary is what keeps the app publishable; a new feature that wants a source's actual logo or slogan should print the source's name in plain text instead.

## Marginal Revolution palette

Defined in `ui/theme/Theme.kt`. The palette mirrors the website: white paper, near-black ink, the brand green for chrome, and the site's blue for links.

| Token | Value | Use |
|---|---|---|
| `MrGreen` | `#00C79F` | Masthead, top bars, brand accents, bookmark icons |
| `MrGreenSoft` | `#3BC8A4` | Buttons, blockquote borders |
| `MrGreenDark` | `#00543F` | On-container text in light theme |
| `MrLinkBlue` | `#0039D8` | Links in light theme (`#8FA8FF` in dark) |
| `MrPaper` / `MrInk` | `#FFFFFF` / `#111111` | Background and text |
| `MrGray` / `MrBorder` | `#777777` / `#CCCCCC` | Secondary text and rules |

A recurring MR-surface signature is the thick black divider under the masthead (`HorizontalDivider(thickness = 12.dp, color = Color.Black)`), taken from the website's masthead treatment. MR-styled screens with their own top bar (Saved, About, post lists) reuse the green bar with this separator language.

## Conversations with Tyler palette

Defined locally in `ui/conversation/CwtHeader.kt` and applied only there and in the episode screens.

| Token | Value | Use |
|---|---|---|
| `CwtPurple` | `#5A2D83` | Header gradient start |
| `CwtTeal` | `#00A7B5` | Header gradient end |
| `CwtInk` | `#FFFFFF` | Text and icons on the header |
| `CwtAccent` | `#26325E` | Header underline band |

## Typography

Fonts are defined in `ui/theme/Fonts.kt` and follow the two source websites.

- **RobotoFlex** — mastheads and screen titles (the masthead prints the site name in this face rather than using logo artwork).
- **OpenSans** — post body text, comments, and general reading surfaces.
- **Merriweather** — available for long-form serif rendering where the source site uses a serif.

## Dark theme

Both light and dark color schemes are defined against the MR palette; the brand green is constant across themes while paper, ink, and link colors invert. The user can choose dark, light, or follow-system from the overflow menu. CWT header colors do not change with the theme because they are brand chrome, not content surface.

## Interaction rules

- **Detail screens are selection-first; list screens are tap-first.** Post bodies, comment bodies, and transcripts are selectable and copyable. Feed and list rows are optimized for tapping (with long-press contextual actions) and are not wrapped in selection containers.
- **Bottom navigation is tap-driven; content owns horizontal swiping.** The four permanent bottom tabs are Feed, Explore, Conversations, and Saved. Re-tapping an active destination scrolls to the top. Horizontal swiping is reserved for moving between posts in the detail reader and switching sub-tabs inside Explore.
- **Utility destinations live in the overflow menu, not the bottom bar.** Settings, About, and external site links are reached through the three-dot menu.
- **Back returns to the originating list and scroll position.** Opening a post from any list builds a bounded swipeable deck from that list; leaving the detail screen returns to where the reader left off.
- **Comment depth is indented but capped** (eight levels) so deep threads remain readable on a phone, with collapsible threads, in-thread search, and quick next-thread navigation.

## Screen inventory

| Screen | Brand | Contents |
|---|---|---|
| Feed | MR | Latest posts with offline cache, read/saved indicators, infinite scroll, masthead with tap-to-refresh |
| Explore | MR | Search, categories, archive discovery (on-demand loading) |
| Conversations | CWT | Episode list with offline cache under the CWT gradient header |
| Saved | MR | Searchable, filterable saved posts, comments (readable in full offline), and conversations |
| Post detail | MR | Post body, reading preferences sheet, lazy collapsible threaded comments with sorting and search, save/share/open actions |
| Post list | MR | Category and search result lists |
| Conversation detail | CWT | Lazy native transcript with in-transcript search, reading preferences, bookmarking, and source links |
| Settings | MR | Theme, reading typography, notifications, JSON backup export/import, clear reading history |
| About | MR | App description, privacy policy, notices, version |

## Rules for new features

A new feature should be assigned to one of the two brands before it is designed: if it presents CWT content, it uses the CWT chrome; otherwise it uses the MR palette. It should state whether each of its surfaces is selection-first or tap-first. If it is a utility rather than a reading surface, it belongs in the overflow menu. Features that do not fit these rules are a signal that the rules — and this document — need a deliberate revision, not an exception.
