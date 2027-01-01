# Reader Options Cleanup Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Keep Feed, Readability, Readability Classic, and Browser; remove Mobilize, Instapaper, AMP, and Google Weblight; migrate leftover stored modes to Feed.

**Architecture:** Add a small `ReaderModes` helper that maps stored preference values and spinner positions. Feed settings and article menus use the new labels. Opening or editing a feed writes the migrated stored value back. PDF articles keep ignoring reader mode.

**Tech Stack:** Java 17, Android Views, SharedPreferences, JUnit 4 unit tests.

**Source plan:** `docs/superpowers/plans/2027-01-01-reader-options-cleanup.md`

## Global Constraints

- Spec/plan: `docs/superpowers/plans/2027-01-01-reader-options-cleanup.md`
- Gradle project root is the repository root; the only module is `:sparseRSS`
- Build with JDK 17: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`
- Run `:sparseRSS:lintDebug` before finishing; it must report 0 errors
- Package and `applicationId` stay `de.bernd.shandschuh.sparserss`
- Stored values stay: Feed `0`, Browser `1`, Readability Classic `4`, Readability `7`
- Do not rewrite `4` to `7` or `7` to `4`
- Values `2`, `3`, `5`, and `6` fall back to Feed `0`
- Spinner order: Feed, Readability, Readability Classic, Browser
- Spinner positions map to stored values `0`, `7`, `4`, `1`
- Do not reuse the old index-equals-value spinner list
- Article menu shows Feed, Readability, and Readability Classic; Readability above Readability Classic
- Keep Choose Browser as the existing separate action
- PDF articles ignore the feed's reader mode
- Internal constants such as `AUFRUFART_READABILITY` and `AUFRUFART_READABILITY4J` can stay
- RSS image downloading stays off: leave `handler.setFetchImages(false)` unchanged
- Do not change keep time
- Do not commit unless the user asks
- After app changes, increment `android:versionCode` and `android:versionName` and add a `doc/changelog.md` entry

---

### Task 1: Map stored reader modes and spinner positions

**Files:**
- Create: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/util/ReaderModes.java`
- Test: `sparseRSS/src/test/java/de/bernd/shandschuh/sparserss/util/ReaderModesTest.java`

**Interfaces:**
- Consumes: none
- Produces:
  - `public static final int FEED = 0`
  - `public static final int BROWSER = 1`
  - `public static final int READABILITY_CLASSIC = 4`
  - `public static final int READABILITY = 7`
  - `public static int migrate(int stored)` returning `0`, `1`, `4`, or `7`
  - `public static int storedFromSpinner(int position)` mapping `0→0`, `1→7`, `2→4`, `3→1`
  - `public static int spinnerFromStored(int stored)` mapping migrated stored values back to spinner positions

- [ ] **Step 1: Write the failing test**

```java
package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ReaderModesTest {

	@Test
	public void keepsSupportedStoredModes() {
		assertEquals(0, ReaderModes.migrate(0));
		assertEquals(1, ReaderModes.migrate(1));
		assertEquals(4, ReaderModes.migrate(4));
		assertEquals(7, ReaderModes.migrate(7));
	}

	@Test
	public void fallsBackRemovedModesToFeed() {
		assertEquals(0, ReaderModes.migrate(2));
		assertEquals(0, ReaderModes.migrate(3));
		assertEquals(0, ReaderModes.migrate(5));
		assertEquals(0, ReaderModes.migrate(6));
		assertEquals(0, ReaderModes.migrate(99));
	}

	@Test
	public void mapsSpinnerPositionsToStoredValues() {
		assertEquals(0, ReaderModes.storedFromSpinner(0));
		assertEquals(7, ReaderModes.storedFromSpinner(1));
		assertEquals(4, ReaderModes.storedFromSpinner(2));
		assertEquals(1, ReaderModes.storedFromSpinner(3));
	}

	@Test
	public void mapsStoredValuesToSpinnerPositions() {
		assertEquals(0, ReaderModes.spinnerFromStored(0));
		assertEquals(1, ReaderModes.spinnerFromStored(7));
		assertEquals(2, ReaderModes.spinnerFromStored(4));
		assertEquals(3, ReaderModes.spinnerFromStored(1));
		assertEquals(0, ReaderModes.spinnerFromStored(5));
	}
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.ReaderModesTest`

Expected: FAIL because `ReaderModes` does not exist.

- [ ] **Step 3: Write minimal implementation**

```java
package de.bernd.shandschuh.sparserss.util;

public final class ReaderModes {

	public static final int FEED = 0;
	public static final int BROWSER = 1;
	public static final int READABILITY_CLASSIC = 4;
	public static final int READABILITY = 7;

	private ReaderModes() {
	}

	public static int migrate(int stored) {
		if (stored == FEED || stored == BROWSER || stored == READABILITY_CLASSIC || stored == READABILITY) {
			return stored;
		}
		return FEED;
	}

	public static int storedFromSpinner(int position) {
		switch (position) {
			case 1:
				return READABILITY;
			case 2:
				return READABILITY_CLASSIC;
			case 3:
				return BROWSER;
			case 0:
			default:
				return FEED;
		}
	}

	public static int spinnerFromStored(int stored) {
		switch (migrate(stored)) {
			case READABILITY:
				return 1;
			case READABILITY_CLASSIC:
				return 2;
			case BROWSER:
				return 3;
			case FEED:
			default:
				return 0;
		}
	}
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.ReaderModesTest`

Expected: PASS

---

### Task 2: Update the feed settings spinner

**Files:**
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/FeedConfigActivity.java`
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/Util.java`

**Interfaces:**
- Consumes: `ReaderModes.migrate`, `ReaderModes.storedFromSpinner`, `ReaderModes.spinnerFromStored`
- Produces: feed settings spinner with labels Feed, Readability, Readability Classic, Browser; saved preference is the stored mode value, not the spinner position

- [ ] **Step 1: Replace the spinner list and mapping**

Replace:

```java
String[] mStrings = {"Feed", "Browser", "Mobilize", "Instapaper", "Readability", "AMP", "GoogleWeblight", "Readability4J"};  // 0..7
```

with:

```java
String[] mStrings = {"Feed", "Readability", "Readability Classic", "Browser"};
```

When editing a feed, migrate and write back:

```java
int stored = ReaderModes.migrate(Util.getViewerPrefs(FeedConfigActivity.this, uri.getLastPathSegment()));
Util.setViewerPrefs(FeedConfigActivity.this, uri.getLastPathSegment(), stored);
spinner.setSelection(ReaderModes.spinnerFromStored(stored));
```

On insert and update, save the stored value:

```java
int stored = ReaderModes.storedFromSpinner(spinner.getSelectedItemPosition());
values.put(FeedData.FeedColumns.BEIMLADEN, stored);
Util.setViewerPrefs(..., stored);
```

Keep saving/restoring spinner position in `savedInstanceState` only if that path still uses `setSelection` with a spinner position. If `savedInstanceState` currently stores `BEIMLADEN` as the old stored value, migrate it before `setSelection`.

- [ ] **Step 2: Compile**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`

Expected: BUILD SUCCESSFUL

---

### Task 3: Update article menus and migrate on open

**Files:**
- Modify: `sparseRSS/src/main/res/menu/entry.xml`
- Modify: `sparseRSS/src/main/res/menu/popup_menu.xml`
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/EntryActivity.java`

**Interfaces:**
- Consumes: `ReaderModes.migrate`
- Produces: article menus that show Feed, Readability, and Readability Classic; opening an article writes the migrated stored value back

- [ ] **Step 1: Relabel and reorder the menus**

In both menu files:

- Keep `menu_feed` titled `Feed`
- Change `menu_readability4j` title to `Readability`
- Change `menu_readability` title to `Readability Classic`
- Put Readability above Readability Classic
- Remove `menu_amp` and `menu_googleweblight`
- Keep Choose Browser as the existing separate action
- Remove leftover Mobilize items if present

- [ ] **Step 2: Migrate when an article opens**

Where `EntryActivity` currently does `mAufrufart = Util.getViewerPrefs(...)`, migrate and write back:

```java
mAufrufart = ReaderModes.migrate(Util.getViewerPrefs(mActivity, sFeedId));
Util.setViewerPrefs(mActivity, sFeedId, mAufrufart);
```

Keep `onClickReadability4J` writing stored value `7` and `onClickReadability` writing stored value `4`. Remove AMP and Google Weblight menu handling. PDF articles must still ignore reader mode.

- [ ] **Step 3: Compile**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`

Expected: BUILD SUCCESSFUL

---

### Task 4: Remove unused reader paths

**Files:**
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/EntryPagerAdapter.java`
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/EntryActivity.java`
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/service/RssJobService.java`
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/ParentActivity.java`

**Interfaces:**
- Consumes: migrated stored values `0`, `1`, `4`, `7`
- Produces: no AMP, Mobilize, Instapaper, or Google Weblight fetch path; leftover stored values behave as Feed

- [ ] **Step 1: Drop unused fetch and menu code**

Remove AMP, Mobilize, and Google Weblight branches and unused async classes from `EntryPagerAdapter` and `EntryActivity` if nothing else calls them.

In `RssJobService` and `ParentActivity`, treat migrated-away values as Feed. Prefer calling `ReaderModes.migrate` before switching on the stored mode.

Leave Readability (`4`) and Readability (`7` / current Readability4J path) in place. PDF skip behavior stays.

- [ ] **Step 2: Compile**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`

Expected: BUILD SUCCESSFUL

---

### Task 5: Lint, debug build, and device check

**Files:**
- None unless lint or the device check finds a defect

**Interfaces:**
- Consumes: the completed reader-mode cleanup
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

Open feed settings and confirm the spinner shows Feed, Readability, Readability Classic, Browser.

Open a news article and confirm the article menu shows Feed, Readability, and Readability Classic, with no AMP or Google Weblight.

Open a PDF article and confirm it still renders as PDF.

If no device is connected, report that the device check could not run.
