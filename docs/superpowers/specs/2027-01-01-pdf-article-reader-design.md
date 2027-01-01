# PDF article reader

Date: 2027-01-01

## Goal

When an article link is a PDF, Sparse RSS opens the PDF pages in the article view. Readability and the other HTML reader modes do not run for that article.

This work is independent of a later reader-mode cleanup. Comic feeds are a separate keep-time and pictures issue.

## Detection

An article is a PDF when either of these is true:

- The article link path ends in `.pdf`, ignoring case and ignoring a query string or fragment.
- A download of that link returns `Content-Type: application/pdf`.

Detection runs before Feed, Readability, Readability4J, AMP, Mobilize, or Google Weblight.

Readability refresh (`RssJobService.myFetchFullHtml` and the in-reader Readability fetchers) skips PDF links and does not store PDF bytes as `fulltext`.

## Reader flow

Tapping a PDF article still opens `EntryActivity` and the existing article pager.

For a PDF page in the pager:

1. If a cached file exists for that entry id, use it.
2. Otherwise download the PDF to app storage, then cache it.
3. Render the pages with `android.graphics.pdf.PdfRenderer`.
4. Show the pages in a vertical scrolling list, fitted to the view width.
5. Keep the existing article chrome: title in the action bar, back, and swipe to the next or previous article.

The usual HTML `WebView` is not used for a PDF article. Stored `fulltext` is ignored, including the garbled Readability output already saved for the CSB report.

No third-party PDF library is added. Pinch-zoom is out of scope for this version.

## Cache

- Directory: the same app-specific storage area used for article images, in a `pdfs` folder.
- File name: `<entryId>.pdf`.
- SQLite continues to store the article link and metadata only. PDF bytes are never written to `fulltext`.
- Deleting an entry, deleting a feed, or keep-time cleanup also deletes that entry's cached PDF.
- Reopening a cached PDF works without the network.

## Errors

If the download fails, or the file is not a readable PDF:

- Show an error in the article view.
- Show a button that opens the article link in the browser.

A failed download does not leave a partial cache file.

## Testing

- Unit tests for PDF link detection, including query strings, mixed case, and non-PDF links.
- Unit tests that PDF links are excluded from Readability full-text fetch.
- Debug build on device: open the Hacker News CSB PDF article, confirm pages render, swipe or go back without a crash, reopen from cache.
- Confirm a normal HTML article still opens in the existing reader.
- `:sparseRSS:lintDebug` reports 0 errors.

## Out of scope

- Reader-mode refactor, including removing Weblight, Instapaper, or Mobilize.
- Comic keep-time or picture-setting changes.
- Pinch-zoom, text selection, or PDF search.
- Prefetching every PDF during feed refresh.
