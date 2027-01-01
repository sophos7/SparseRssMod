# Settings and feed backup

Date: 2027-01-01

## Goal

Back up every user setting. Global settings go in the settings JSON file. Feed-specific settings go in the OPML file, keyed by feed URL.

This work runs after the per-feed pictures plan. It includes Cover, reader mode, and Show pictures.

## Split

**Settings JSON** holds global app settings.

**OPML** holds the feed list and each feed's own settings.

Feed database ids are not stable across OPML restore. Import matches feeds by URL, then writes SharedPreferences using the restored feed id.

## Global settings in JSON

Keep the current settings-backup keys and add the other global user choices that are not device state:

- `PREFERENCE_SCROLL_PAGE`
- `PREFERENCE_TEASER`
- `PREFERENCE_TEST_LIST_PREFS`
- `PREFERENCE_BROWSER_PACKAGE`

Leave these out:

- diagnostics consent, token, application id, and site
- notification ringtone and channel
- last refresh time and last opened entry
- feed-specific keys such as `PREFERENCE_VIEWER_PREFS7`, `SETTINGS_SHOW_COVER7`, and `SETTINGS_SHOW_PICTURES7`

`pictures.disable` stays in the JSON file. It is the global default for feeds with no Show pictures override.

## Feed settings in OPML

Each `<outline>` keeps `title`, `xmlUrl`, and the existing Wi-Fi category.

Add these attributes:

| Attribute | Source | Omit when |
|---|---|---|
| `topFeed` | `feeds.topfeed` | never; write `true` or `false` |
| `offline` | `feeds.sync` | never; write `true` or `false` |
| `noAutoRefresh` | `feeds.noautorefresh` | never; write `true` or `false` |
| `readerMode` | `PREFERENCE_VIEWER_PREFS` + feed id | never; write the stored integer, default `0` |
| `showCover` | stored `SETTINGS_SHOW_COVER` + feed id, default `true` | never |
| `showPictures` | `SETTINGS_SHOW_PICTURES` + feed id | the feed has no override |

Keep Wi-Fi only on the existing `category="/wifionly"` attribute so older OPML files still import.

Export the stored Cover preference. Do not use `Util.showCover`, because that method returns false when pictures are hidden even if Cover is on.

Restore reader mode with `Util.setViewerPrefs`. Do not write `readerMode` into `feeds.beimladen`. After reader-mode cleanup, that column stores a spinner position, not the stored mode value.

Do not export feed username or password. Credentials stay on the device, as `doc/feeds.md` already requires.

## Import

If the URL is new, insert the feed, then apply OPML attributes to that new feed id.

If the URL already exists, update that feed's OPML-backed settings from the attributes. Do not create a duplicate feed.

Missing optional attributes leave the current value unchanged. A missing `showPictures` attribute leaves that feed unset so it follows the global pictures default.

Older OPML files with only title, URL, and Wi-Fi category still import.

## Feed delete

Deleting a feed also deletes that feed's SharedPreferences keys:

- `PREFERENCE_VIEWER_PREFS` + feed id
- `SETTINGS_SHOW_COVER` + feed id
- `SETTINGS_SHOW_PICTURES` + feed id

The pictures plan already deletes the Show pictures key. This plan deletes the Cover and reader-mode keys as well.

## Out of scope

- Backing up articles, read state, or cached PDFs
- Backing up feed credentials
- Changing reader modes
- Changing keep time

## Testing

- Unit tests for OPML attribute write and parse, including omitted `showPictures`
- Unit tests that settings JSON includes the added global keys and still excludes diagnostics and feed-specific keys
- Debug build: export OPML and settings, change Cover, reader mode, Show pictures, and a global setting, restore both files, confirm the values return
- `:sparseRSS:lintDebug` reports 0 errors
