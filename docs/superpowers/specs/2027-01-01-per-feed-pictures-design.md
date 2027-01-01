# Per-feed pictures

Date: 2027-01-01

## Goal

Each feed can show or hide article pictures on its own. Comics can show images while news feeds stay text-only.

This work is independent of the PDF reader and of reader-mode cleanup. Keep time stays unchanged. Background refresh still does not download RSS images.

## Current behavior

**Disable pictures** (`pictures.disable`) is global. When it is on, the article view strips `<img>` tags for every feed.

Cover art is already stored per feed (`SETTINGS_SHOW_COVER` + feed id), but `Util.showCover` returns false whenever global pictures are disabled.

RSS image downloading in `RSSHandler` is unused. `RssJobService` always calls `handler.setFetchImages(false)`.

Opening **All** or a widget sets `EntryActivity.feedId` to `0`. Picture display must follow the article's own feed id, not that activity field.

## Setting

Add a per-feed boolean preference, same pattern as Cover:

- Key: `SETTINGS_SHOW_PICTURES` + feed id
- Storage: default `SharedPreferences`
- No database migration

If a feed has no stored value, it follows the global setting:

- global **Disable pictures** on → pictures hidden
- global **Disable pictures** off → pictures shown

Saving feed settings writes an explicit per-feed value. After that, changing the global setting does not change that feed.

The global **Disable pictures** checkbox stays on the main settings screen. It is the default for feeds that have never been set.

Keep this setting in SharedPreferences. The later backup plan stores feed-specific settings in OPML by feed URL, then writes `SETTINGS_SHOW_PICTURES` against the restored feed id. Do not move this setting into the feeds table.

Deleting a feed also deletes `SETTINGS_SHOW_PICTURES` + that feed id, so a reused id cannot inherit an old choice.

Expose whether a feed has an override, so OPML can omit `showPictures` when the feed is still following the global default.

## UI

Feed settings get a **Show pictures** checkbox next to Top Feed.

- New feed: checkbox starts at the current global default
- Existing feed with no stored value: checkbox shows the current global default
- Existing feed with a stored value: checkbox shows that value
- OK writes the checkbox to `SETTINGS_SHOW_PICTURES` + feed id

The article menu does not get a pictures toggle.

## Reader

When an article is loaded, resolve pictures from that article's feed id.

If pictures are on, keep `<img>` tags. If pictures are off, strip them as today.

Cover art uses the same per-feed pictures result, then the existing per-feed Cover toggle.

## Out of scope

- Downloading RSS images during refresh
- Changing keep time
- Per-feed picture download
- Reader-mode cleanup
- PDF rendering
- OPML and settings-file backup, which is planned in `docs/superpowers/plans/2027-01-01-settings-backup.md`

## Testing

- Unit tests for the unset / override decision
- Debug build: with global pictures disabled, enable **Show pictures** on one comic feed and confirm that feed shows images
- Confirm a news feed with no override still hides images
- Confirm a news feed can hide images after the global setting is turned back on
- `:sparseRSS:lintDebug` reports 0 errors
