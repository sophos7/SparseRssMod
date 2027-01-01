# PDF Article Reader Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Open PDF article links as cached, in-app PDF pages and stop Readability from storing PDF bytes as HTML.

**Architecture:** Detect PDF links before any HTML reader mode. Download and cache the file under app storage, render pages with `android.graphics.pdf.PdfRenderer`, and keep the existing article pager. Skip PDF links during Readability refresh. Delete cached PDFs with the article.

**Tech Stack:** Java 17, Android Views, OkHttp already in the app, `android.graphics.pdf.PdfRenderer`, JUnit 4 unit tests.

## Global Constraints

- Spec: `docs/superpowers/specs/2027-01-01-pdf-article-reader-design.md`
- Gradle project root is the repository root; the only module is `:sparseRSS`
- Build with JDK 17: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`
- Run `:sparseRSS:lintDebug` before finishing; it must report 0 errors
- Package and `applicationId` stay `de.bernd.shandschuh.sparserss`
- No third-party PDF library
- PDF bytes are never written to SQLite `fulltext`
- Do not commit unless the user asks
- Do not change comic keep-time or picture settings
- Do not refactor reader modes in this plan

---

### Task 1: PDF link detection

**Files:**
- Create: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/util/PdfLinks.java`
- Test: `sparseRSS/src/test/java/de/bernd/shandschuh/sparserss/util/PdfLinksTest.java`

**Interfaces:**
- Consumes: none
- Produces:
  - `public static boolean isPdfUrl(String url)`
  - `public static boolean isPdfContentType(String contentType)`

- [ ] **Step 1: Write the failing test**

```java
package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PdfLinksTest {

	@Test
	public void detectsPdfPathIgnoringCaseQueryAndFragment() {
		assertTrue(PdfLinks.isPdfUrl("https://www.csb.gov/assets/1/20/dow_investigation_report-final_(002).pdf"));
		assertTrue(PdfLinks.isPdfUrl("https://example.com/Report.PDF"));
		assertTrue(PdfLinks.isPdfUrl("https://example.com/file.pdf?download=1"));
		assertTrue(PdfLinks.isPdfUrl("https://example.com/file.pdf#page=2"));
	}

	@Test
	public void rejectsNonPdfLinks() {
		assertFalse(PdfLinks.isPdfUrl(null));
		assertFalse(PdfLinks.isPdfUrl(""));
		assertFalse(PdfLinks.isPdfUrl("https://example.com/article"));
		assertFalse(PdfLinks.isPdfUrl("https://example.com/pdf-guide"));
		assertFalse(PdfLinks.isPdfUrl("https://example.com/file.pdf.html"));
	}

	@Test
	public void detectsPdfContentType() {
		assertTrue(PdfLinks.isPdfContentType("application/pdf"));
		assertTrue(PdfLinks.isPdfContentType("application/pdf; charset=binary"));
		assertFalse(PdfLinks.isPdfContentType(null));
		assertFalse(PdfLinks.isPdfContentType("text/html"));
	}
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.PdfLinksTest`

Expected: FAIL because `PdfLinks` does not exist.

- [ ] **Step 3: Write minimal implementation**

```java
package de.bernd.shandschuh.sparserss.util;

import java.net.URI;
import java.util.Locale;

public final class PdfLinks {

	private PdfLinks() {
	}

	public static boolean isPdfUrl(String url) {
		if (url == null || url.length() == 0) {
			return false;
		}
		try {
			URI uri = URI.create(url.trim());
			String path = uri.getPath();
			if (path == null) {
				return false;
			}
			return path.toLowerCase(Locale.US).endsWith(".pdf");
		} catch (IllegalArgumentException e) {
			String trimmed = url.trim();
			int cut = trimmed.length();
			int query = trimmed.indexOf('?');
			int fragment = trimmed.indexOf('#');
			if (query >= 0 && query < cut) {
				cut = query;
			}
			if (fragment >= 0 && fragment < cut) {
				cut = fragment;
			}
			return trimmed.substring(0, cut).toLowerCase(Locale.US).endsWith(".pdf");
		}
	}

	public static boolean isPdfContentType(String contentType) {
		if (contentType == null) {
			return false;
		}
		String value = contentType.trim().toLowerCase(Locale.US);
		return value.equals("application/pdf") || value.startsWith("application/pdf;");
	}
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.PdfLinksTest`

Expected: PASS

---

### Task 2: PDF cache files

**Files:**
- Create: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/util/PdfCache.java`
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/Util.java` near `getImageFolderFile`
- Test: `sparseRSS/src/test/java/de/bernd/shandschuh/sparserss/util/PdfCacheTest.java`

**Interfaces:**
- Consumes: none from Task 1
- Produces:
  - `public static File folder(Context context)`
  - `public static File fileForEntry(Context context, String entryId)`
  - `public static File tempFileForEntry(Context context, String entryId)`
  - `public static boolean isCached(Context context, String entryId)`
  - `public static void deleteForEntry(String entryId)`
  - `public static void deleteForEntries(java.util.Collection<String> entryIds)`
  - `Util.getPdfFolderFile(Context context)` returning the same directory as `PdfCache.folder`

Cache directory is `context.getExternalFilesDir("pdfs")`, falling back to `new File(context.getFilesDir(), "pdfs")`. File name is `<entryId>.pdf`. Temp download name is `<entryId>.pdf.part`. A failed download deletes the `.part` file and does not leave a `.pdf` file.

- [ ] **Step 1: Write the failing test**

`PdfCache` methods that need a `Context` cannot run in plain JUnit. Test the file-name helpers that do not need Android:

```java
package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PdfCacheTest {

	@Test
	public void namesCacheAndTempFilesByEntryId() {
		assertEquals("11405.pdf", PdfCache.fileName("11405"));
		assertEquals("11405.pdf.part", PdfCache.tempFileName("11405"));
	}
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.PdfCacheTest`

Expected: FAIL because `PdfCache` does not exist.

- [ ] **Step 3: Write minimal implementation**

Create `PdfCache` with:

```java
public static String fileName(String entryId) {
	return entryId + ".pdf";
}

public static String tempFileName(String entryId) {
	return entryId + ".pdf.part";
}
```

Add `folder`, `fileForEntry`, `tempFileForEntry`, `isCached`, `deleteForEntry`, and `deleteForEntries`. `deleteForEntry` must work when `Util.getPdfFolderFile(null)` can resolve a previously created folder, matching `FeedData.deletePicturesOfEntry`. Keep a static folder field like `Util.imageFolder`.

Add `Util.getPdfFolderFile(Context context)` using the same external-files then internal-files fallback as `getImageFolderFile`.

- [ ] **Step 4: Run test to verify it passes**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.PdfCacheTest`

Expected: PASS

---

### Task 3: Skip PDF links in Readability fetch

**Files:**
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/service/RssJobService.java` in `myFetchFullHtml`
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/EntryPagerAdapter.java` in `AsyncVeryNewReadability.doInBackground`, `AsyncReadability4J.doInBackground`, and `fetchHtmlSeite`
- Test: `sparseRSS/src/test/java/de/bernd/shandschuh/sparserss/util/PdfLinksTest.java`

**Interfaces:**
- Consumes: `PdfLinks.isPdfUrl(String url)`
- Produces: `public static boolean shouldFetchHtml(String url)` on `PdfLinks`, returning `!isPdfUrl(url)`

- [ ] **Step 1: Write the failing test**

Add to `PdfLinksTest`:

```java
	@Test
	public void skipsHtmlFetchForPdfLinks() {
		assertFalse(PdfLinks.shouldFetchHtml("https://example.com/report.pdf"));
		assertTrue(PdfLinks.shouldFetchHtml("https://example.com/article"));
	}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.PdfLinksTest`

Expected: FAIL because `shouldFetchHtml` does not exist.

- [ ] **Step 3: Write minimal implementation**

Add `PdfLinks.shouldFetchHtml`.

In `RssJobService.myFetchFullHtml`, after reading `link`, `continue` when `!PdfLinks.shouldFetchHtml(link)`.

In `AsyncReadability4J.doInBackground`, if `!PdfLinks.shouldFetchHtml(dto.link)`, return without downloading or writing `fulltext`.

In `fetchHtmlSeite`, if `!PdfLinks.shouldFetchHtml(dto.link)`, return immediately.

- [ ] **Step 4: Run tests to verify they pass**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.PdfLinksTest`

Expected: PASS

---

### Task 4: Download, render, and show PDF pages

**Files:**
- Create: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/util/PdfDownloader.java`
- Create: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/PdfPageRenderer.java`
- Modify: `sparseRSS/src/main/res/layout/entry_pager.xml`
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/EntryPagerAdapter.java`
- Modify: `sparseRSS/src/main/res/values/strings.xml`
- Test: `sparseRSS/src/test/java/de/bernd/shandschuh/sparserss/util/PdfLinksTest.java`

**Interfaces:**
- Consumes: `PdfLinks.isPdfUrl`, `PdfLinks.isPdfContentType`, `PdfCache.fileForEntry`, `PdfCache.tempFileForEntry`, `PdfCache.isCached`
- Produces:
  - `PdfDownloader.ensureCached(Context context, String entryId, String url)` returns the cached `File` or throws `IOException`
  - `PdfPageRenderer` opens a `File` with `PdfRenderer` and exposes `int getPageCount()` plus `Bitmap renderPage(int index, int targetWidth)`

Download with `Diagnostics.instrumentedClientBuilder()`. Write to the `.part` file, then rename to `.pdf`. If the response `Content-Type` is present and is not a PDF content type, and the URL is not a PDF URL, throw `IOException`. If the URL is a PDF URL, accept the body even when the server omits the content type. On any failure, delete the `.part` file.

`entry_pager.xml` additions inside the existing vertical `LinearLayout`, after the `WebView`:

- `LinearLayout` `@+id/pdf_container` `visibility=gone` `orientation=vertical`
- `TextView` `@+id/pdf_error`
- `Button` `@+id/pdf_open_browser` with text `@string/pdf_open_browser`
- `LinearLayout` `@+id/pdf_pages` `orientation=vertical`

Strings:

```xml
<string name="pdf_error">Could not open this PDF.</string>
<string name="pdf_open_browser">Open in browser</string>
```

In `EntryPagerAdapter.refreshLayout`, if `PdfLinks.isPdfUrl(dtoEntry.link)`, do not call Readability or `reload`. Hide `web_view` and `backdrop`. Show `pdf_container`. Start a `BackgroundTask` that calls `PdfDownloader.ensureCached`, then on the UI thread renders every page into `pdf_pages` as `ImageView`s with `adjustViewBounds=true` and width match-parent. On failure, show `pdf_error` and make `pdf_open_browser` open `dtoEntry.link` with `Intent.ACTION_VIEW`.

Keep the existing pager swipe, action-bar title, and back behavior. Ignore stored `fulltext` for PDF links.

Also treat a successful HTML-mode download as a PDF if `PdfLinks.isPdfContentType` is true: in `AsyncReadability4J.doInBackground`, if the response content type is PDF, do not parse HTML and do not write `fulltext`. The pager path for non-`.pdf` URLs can stay HTML in this task; the CSB article URL ends in `.pdf`.

- [ ] **Step 1: Write the failing test**

Add to `PdfLinksTest` a case that a PDF URL is the signal to use the PDF reader:

```java
	@Test
	public void pdfUrlSelectsPdfReader() {
		assertTrue(PdfLinks.isPdfUrl("https://www.csb.gov/assets/1/20/dow_investigation_report-final_(002).pdf"));
	}
```

This test already exists from Task 1. The new production classes will not compile until created. That is the red state for this task if `PdfDownloader` is referenced from a new unit test that only checks URL selection. Do not add Android instrumentation tests.

- [ ] **Step 2: Run unit tests**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.PdfLinksTest`

Expected: PASS for existing detection tests. Compile of the app happens in Step 4.

- [ ] **Step 3: Implement downloader, renderer, layout, and pager wiring**

Implement the files and layout described above. Close `PdfRenderer` and `ParcelFileDescriptor` after rendering. Recycle is not required for the displayed bitmaps while the page is visible.

- [ ] **Step 4: Compile and run unit tests**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest :sparseRSS:assembleDebug`

Expected: BUILD SUCCESSFUL

---

### Task 5: Delete cached PDFs with articles

**Files:**
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/provider/FeedData.java`
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/ParentActivity.java` around the entry delete
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/provider/FeedDataContentProvider.java` duplicate cleanup already calls `FeedData.deletePicturesOfEntry`

**Interfaces:**
- Consumes: `PdfCache.deleteForEntry`, `PdfCache.deleteForEntries`
- Produces: `FeedData.deletePicturesOfEntry` and `FeedData.deletePicturesOfFeed` also delete matching PDF cache files

- [ ] **Step 1: Extend picture cleanup to PDFs**

In `FeedData.deletePicturesOfEntry`, also call `PdfCache.deleteForEntry(entryId)`.

In `FeedData.deletePicturesOfFeed`, after collecting each entry id from the cursor, also call `PdfCache.deleteForEntry(entryId)`.

Keep-time cleanup in `RSSHandler.init` already calls `FeedData.deletePicturesOfFeed` before deleting old entries, so cached PDFs for those entries will be removed.

Feed deletion in `FeedDataContentProvider.delete` for `URI_FEED` deletes entries through the content resolver; also call `FeedData.deletePicturesOfFeedAsync` for that feed's entries URI before or while deleting, if it is not already called. Check `RSSOverview` feed delete and add the same PDF cleanup if pictures are already deleted there.

- [ ] **Step 2: Compile**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`

Expected: BUILD SUCCESSFUL

---

### Task 6: Lint, debug build, and device check

**Files:**
- None unless lint or the device check finds a defect

**Interfaces:**
- Consumes: the completed PDF reader
- Produces: a verified debug APK

- [ ] **Step 1: Run unit tests, assemble, and lint**

Run:

```
JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest :sparseRSS:assembleDebug :sparseRSS:lintDebug
```

Expected: BUILD SUCCESSFUL and lint 0 errors.

- [ ] **Step 2: Install over the existing debug app without clearing data**

Run: `adb install -r sparseRSS/build/outputs/apk/debug/sparseRSS-debug.apk`

Do not run `adb shell pm clear`.

- [ ] **Step 3: Device check**

Launch Sparse RSS. Open Hacker News. Open `Explosions, Fires, and Toxic Ethylene Oxide Release at Dow Louisiana [pdf]`. Confirm PDF pages render. Press Back and confirm the list is still there. Open a normal HTML article and confirm the existing reader still works. Reopen the PDF article and confirm it still opens.

If no device is connected, report that the device check could not run.
