# PDF Lazy Page Render Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Render PDF pages on a background thread and keep only nearby pages in memory.

**Architecture:** After the PDF is cached, measure page sizes off the UI thread, show placeholder views with the correct height, and render only the visible pages plus one neighbor. Recycle bitmaps that scroll out of that window. Catch `OutOfMemoryError` and show the existing PDF error UI.

**Tech Stack:** Java 17, `android.graphics.pdf.PdfRenderer`, existing article pager `NestedScrollView`.

## Global Constraints

- Spec: `docs/superpowers/specs/2027-01-01-pdf-article-reader-design.md`
- This work finishes the PDF reader after the user chose background rendering of nearby pages
- Gradle project root is the repository root; the only module is `:sparseRSS`
- Build with JDK 17: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`
- Run `:sparseRSS:lintDebug` before finishing; it must report 0 errors
- Package and `applicationId` stay `de.bernd.shandschuh.sparserss`
- No third-party PDF library
- Keep the existing error text, browser button, cache, and swipe/back behavior
- After app changes, increment `android:versionCode` and `android:versionName` and add a `doc/changelog.md` entry
- Do not commit unless the user asks
- Finish this before the per-feed pictures plan

## Current behavior

`EntryPagerAdapter.renderPdfPages` opens the cached PDF on the UI thread and creates one `ARGB_8888` bitmap per page. The 52-page CSB report worked on a Pixel 8a, but a longer PDF can exhaust memory or stall the UI.

---

### Task 1: Measure pages and render one page off the UI thread

**Files:**
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/PdfPageRenderer.java`
- Test: `sparseRSS/src/test/java/de/bernd/shandschuh/sparserss/util/PdfPageWindowTest.java`
- Create: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/util/PdfPageWindow.java`

**Interfaces:**
- Consumes: none
- Produces:
  - `public static int pageHeight(int pageWidth, int pageHeight, int targetWidth)`
  - `public static boolean shouldKeep(int pageIndex, int firstVisible, int lastVisible)`
  - `PdfPageRenderer` stays the renderer; page measurement can stay on `PdfRenderer.Page`

- [ ] **Step 1: Write the failing test**

```java
package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PdfPageWindowTest {

	@Test
	public void scalesPageHeightToTargetWidth() {
		assertEquals(200, PdfPageWindow.pageHeight(100, 200, 100));
		assertEquals(100, PdfPageWindow.pageHeight(200, 200, 100));
		assertEquals(1, PdfPageWindow.pageHeight(0, 0, 0));
	}

	@Test
	public void keepsVisiblePagesAndOneNeighbor() {
		assertTrue(PdfPageWindow.shouldKeep(2, 2, 3));
		assertTrue(PdfPageWindow.shouldKeep(1, 2, 3));
		assertTrue(PdfPageWindow.shouldKeep(4, 2, 3));
		assertFalse(PdfPageWindow.shouldKeep(0, 2, 3));
		assertFalse(PdfPageWindow.shouldKeep(5, 2, 3));
	}
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.PdfPageWindowTest`

Expected: FAIL because `PdfPageWindow` does not exist.

- [ ] **Step 3: Write minimal implementation**

```java
package de.bernd.shandschuh.sparserss.util;

public final class PdfPageWindow {

	private PdfPageWindow() {
	}

	public static int pageHeight(int pageWidth, int pageHeight, int targetWidth) {
		int width = Math.max(1, targetWidth);
		int sourceWidth = Math.max(1, pageWidth);
		int sourceHeight = Math.max(1, pageHeight);
		return Math.max(1, (int) ((long) sourceHeight * width / sourceWidth));
	}

	public static boolean shouldKeep(int pageIndex, int firstVisible, int lastVisible) {
		return pageIndex >= firstVisible - 1 && pageIndex <= lastVisible + 1;
	}
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.PdfPageWindowTest`

Expected: PASS

---

### Task 2: Show placeholders and render nearby pages in the pager

**Files:**
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/EntryPagerAdapter.java`
- Modify: `sparseRSS/src/main/res/layout/entry_pager.xml` only if the PDF container needs a scroll listener target

**Interfaces:**
- Consumes: `PdfPageWindow.pageHeight`, `PdfPageWindow.shouldKeep`, `PdfPageRenderer`, `PdfCache`, `PdfDownloader`
- Produces: PDF pages that render off the UI thread and keep only nearby bitmaps

- [ ] **Step 1: Replace full-document UI rendering**

After `PdfDownloader.ensureCached` succeeds, do not call the current `renderPdfPages` loop on the UI thread.

On a background thread:

1. Open `PdfPageRenderer`
2. Read `getPageCount()`
3. For each page, compute display height with `PdfPageWindow.pageHeight`
4. Close the renderer

On the UI thread, if the load is still current:

1. Add one placeholder `ImageView` per page with `MATCH_PARENT` width and the measured height
2. Find the parent `NestedScrollView`
3. Render visible pages plus one neighbor on a background thread, one page at a time
4. Post each bitmap back to its `ImageView`
5. When scrolling, render newly visible pages and recycle bitmaps for pages where `shouldKeep` is false

`PdfRenderer` allows only one open page at a time. Do not open two pages concurrently.

Catch `OutOfMemoryError` and any render failure, then call the existing `showPdfError`.

Keep the stale-load guards: ignore cancelled, destroyed, or replaced `AsyncPdfLoad` results.

- [ ] **Step 2: Compile and run unit tests**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest :sparseRSS:assembleDebug`

Expected: BUILD SUCCESSFUL

---

### Task 3: Version, lint, and device check

**Files:**
- Modify: `sparseRSS/src/main/AndroidManifest.xml`
- Modify: `doc/changelog.md`

**Interfaces:**
- Consumes: the lazy PDF renderer
- Produces: a verified debug APK

- [ ] **Step 1: Increment the app version**

Raise `versionCode` by 1 and `versionName` to the matching value. Add a changelog entry that PDF pages render in the background.

- [ ] **Step 2: Run unit tests, assemble, and lint**

Run:

```
JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest :sparseRSS:assembleDebug :sparseRSS:lintDebug
```

Expected: BUILD SUCCESSFUL and lint 0 errors.

- [ ] **Step 3: Install over the existing debug app without clearing data**

Run: `adb install -r sparseRSS/build/outputs/apk/debug/sparseRSS-debug.apk`

Do not run `adb shell pm clear`.

- [ ] **Step 4: Device check**

Open Hacker News, open `Explosions, Fires, and Toxic Ethylene Oxide Release at Dow Louisiana [pdf]`, scroll through several pages, press Back, open a normal HTML article, then reopen the PDF. Confirm pages appear while scrolling and the app does not crash.

If no device is connected, report that the device check could not run.
