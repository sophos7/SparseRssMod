# Reader Options Cleanup Plan

Date: 2027-01-01

This is a cleanup plan only. Do not implement it as part of the PDF reader work.

## Current modes

Feed settings spinner values, stored as `PREFERENCE_VIEWER_PREFS<feedId>`:

| Value | Current name | Status |
|---|---|---|
| 0 | Feed | Keep. Shows the RSS HTML. Right mode for comics. |
| 1 | Browser | Keep. Opens the article link outside the app. |
| 2 | Mobilize | Remove. Crude `<body>` scrape. Present in feed settings, missing from the article menu. |
| 3 | Instapaper | Remove. Constant exists, no in-app reader path. |
| 4 | Readability | Keep. Older Snacktory extractor. Rename the visible label to **Readability Classic**. Stored value stays `4`. |
| 5 | AMP | Remove. Many sites dropped AMP. |
| 6 | Google Weblight | Remove. `googleweblight.com` is shut down. |
| 7 | Readability4J | Keep. Preferred extractor for news feeds. Rename the visible label to **Readability**. Stored value stays `7`. Must skip PDFs. |

The article menu currently offers AMP, Google Weblight, Readability, Readability4J, and Feed. Mobilize is commented out. Browser is a separate "Choose Browser" action.

Visible labels today use the library names `Readability` and `Readability4J`. Those names do not show which extractor is preferred.

## Target modes

Keep these user-facing choices:

1. **Feed** — render the stored RSS HTML
2. **Readability** — preferred extractor, currently stored as `7` / Readability4J
3. **Readability Classic** — fallback extractor when Readability renders a page badly, currently stored as `4` / Snacktory
4. **Browser** — open the original link
5. **PDF** — automatic when the article is a PDF, not a user-selected mode

Keep both extractors. Do not fold `4` and `7` into one mode.

Remove Mobilize, Instapaper, AMP, and Google Weblight.

Internal constants and class names such as `AUFRUFART_READABILITY`, `AUFRUFART_READABILITY4J`, `AsyncVeryNewReadability`, and `AsyncReadability4J` can stay. Only the labels shown in feed settings and the article menu change.

## Migration

Existing preference values must keep working:

- `0` stays Feed
- `1` stays Browser
- `4` stays the classic extractor, now labeled **Readability Classic**
- `7` stays the preferred extractor, now labeled **Readability**
- `2`, `3`, `5`, and `6` fall back to Feed

Write the migrated value back to preferences the first time a feed is opened or edited.

Do not rewrite `4` to `7` or `7` to `4`. A feed already set to Readability4J keeps the preferred extractor. A feed already set to the old Readability keeps the classic fallback.

## UI

Feed config spinner order and labels:

1. Feed
2. Readability
3. Readability Classic
4. Browser

The spinner in `FeedConfigActivity` currently uses a fixed array whose index is the stored mode value. After removing modes, map spinner positions to stored values `0`, `7`, `4`, and `1`. Do not reuse the old index-equals-value list.

Article menu:

- Show Feed, Readability, and Readability Classic
- Keep **Choose Browser** as the existing separate action
- Remove AMP, Google Weblight, and the `Readability4J` label
- Put **Readability** above **Readability Classic**

PDF articles ignore the feed's reader mode.

Update these UI sites:

- `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/FeedConfigActivity.java`
- `sparseRSS/src/main/res/menu/entry.xml`
- `sparseRSS/src/main/res/menu/popup_menu.xml`
- AMP menu handling in `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/EntryActivity.java`

Remove unused AMP fetch and menu code from `EntryPagerAdapter`, `EntryActivity`, `entry.xml`, and `popup_menu.xml` in the same cleanup.

## Pictures, separate from reader modes

Per-feed picture display is specified in `docs/superpowers/specs/2027-01-01-per-feed-pictures-design.md` and planned in `docs/superpowers/plans/2027-01-01-per-feed-pictures.md`. Backup of Cover, reader mode, and Show pictures is planned in `docs/superpowers/plans/2027-01-01-settings-backup.md`. That work is independent of this reader-mode cleanup.

RSS image downloading stays off in `RssJobService` (`handler.setFetchImages(false)`).

## Suggested order

1. Finish the PDF reader
2. Rename the two extractors, remove dead reader modes including AMP, and migrate stored values
3. Add per-feed picture display
