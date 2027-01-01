# Settings and Feed Backup Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Back up every user setting, with global settings in the settings JSON file and feed-specific settings in OPML keyed by feed URL.

**Architecture:** Extend `SettingsBackup` with the remaining global preference keys. Extend OPML export and import with feed attributes for Top Feed, Offline, exclude-from-refresh, reader mode, Cover, and Show pictures. Match feeds by URL on import, then write SharedPreferences against the restored feed id. Delete leftover per-feed preference keys when a feed is deleted.

**Tech Stack:** Java 17, OPML XML, SharedPreferences, JSON settings backup, JUnit 4 unit tests.

## Global Constraints

- Spec: `docs/superpowers/specs/2027-01-01-settings-backup-design.md`
- Execute this plan only after `docs/superpowers/plans/2027-01-01-per-feed-pictures.md`
- Gradle project root is the repository root; the only module is `:sparseRSS`
- Build with JDK 17: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`
- Run `:sparseRSS:lintDebug` before finishing; it must report 0 errors
- Package and `applicationId` stay `de.bernd.shandschuh.sparserss`
- Feed credentials stay out of OPML and settings JSON
- Do not change keep time or reader-mode values
- Do not commit unless the user asks

---

### Task 1: Parse and write OPML feed attributes

**Files:**
- Create: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/util/OpmlFeedSettings.java`
- Test: `sparseRSS/src/test/java/de/bernd/shandschuh/sparserss/util/OpmlFeedSettingsTest.java`

**Interfaces:**
- Consumes: none
- Produces:
  - `public static String booleanAttribute(boolean value)` returning `"true"` or `"false"`
  - `public static Boolean parseBooleanAttribute(String value)` returning `Boolean.TRUE`, `Boolean.FALSE`, or `null` when the attribute is missing or not `true`/`false`
  - `public static Integer parseReaderMode(String value)` returning the integer, or `null` when missing or not an integer
  - Attribute names: `topFeed`, `offline`, `noAutoRefresh`, `readerMode`, `showCover`, `showPictures`

- [ ] **Step 1: Write the failing test**

```java
package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class OpmlFeedSettingsTest {

	@Test
	public void writesBooleanAttributes() {
		assertEquals("true", OpmlFeedSettings.booleanAttribute(true));
		assertEquals("false", OpmlFeedSettings.booleanAttribute(false));
	}

	@Test
	public void parsesBooleanAttributesAndTreatsMissingAsUnset() {
		assertEquals(Boolean.TRUE, OpmlFeedSettings.parseBooleanAttribute("true"));
		assertEquals(Boolean.FALSE, OpmlFeedSettings.parseBooleanAttribute("false"));
		assertNull(OpmlFeedSettings.parseBooleanAttribute(null));
		assertNull(OpmlFeedSettings.parseBooleanAttribute(""));
		assertNull(OpmlFeedSettings.parseBooleanAttribute("yes"));
	}

	@Test
	public void parsesReaderModeAndTreatsMissingAsUnset() {
		assertEquals(Integer.valueOf(7), OpmlFeedSettings.parseReaderMode("7"));
		assertEquals(Integer.valueOf(0), OpmlFeedSettings.parseReaderMode("0"));
		assertNull(OpmlFeedSettings.parseReaderMode(null));
		assertNull(OpmlFeedSettings.parseReaderMode("Readability"));
	}

	@Test
	public void keepsStableAttributeNames() {
		assertEquals("topFeed", OpmlFeedSettings.TOP_FEED);
		assertEquals("offline", OpmlFeedSettings.OFFLINE);
		assertEquals("noAutoRefresh", OpmlFeedSettings.NO_AUTO_REFRESH);
		assertEquals("readerMode", OpmlFeedSettings.READER_MODE);
		assertEquals("showCover", OpmlFeedSettings.SHOW_COVER);
		assertEquals("showPictures", OpmlFeedSettings.SHOW_PICTURES);
		assertTrue(OpmlFeedSettings.SHOW_PICTURES.length() > 0);
	}
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.OpmlFeedSettingsTest`

Expected: FAIL because `OpmlFeedSettings` does not exist.

- [ ] **Step 3: Write minimal implementation**

```java
package de.bernd.shandschuh.sparserss.util;

public final class OpmlFeedSettings {

	public static final String TOP_FEED = "topFeed";
	public static final String OFFLINE = "offline";
	public static final String NO_AUTO_REFRESH = "noAutoRefresh";
	public static final String READER_MODE = "readerMode";
	public static final String SHOW_COVER = "showCover";
	public static final String SHOW_PICTURES = "showPictures";

	private OpmlFeedSettings() {
	}

	public static String booleanAttribute(boolean value) {
		return value ? "true" : "false";
	}

	public static Boolean parseBooleanAttribute(String value) {
		if ("true".equals(value)) {
			return Boolean.TRUE;
		}
		if ("false".equals(value)) {
			return Boolean.FALSE;
		}
		return null;
	}

	public static Integer parseReaderMode(String value) {
		if (value == null || value.length() == 0) {
			return null;
		}
		try {
			return Integer.valueOf(value);
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.OpmlFeedSettingsTest`

Expected: PASS

---

### Task 2: Export feed settings in OPML

**Files:**
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/provider/OPML.java`
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/Util.java` next to `showCover`

**Interfaces:**
- Consumes: `OpmlFeedSettings`, `Util.getViewerPrefs`, `Util.getShowCoverPreference`, `Util.showPics(Context, String)`, `Util.hasShowPicsOverride`
- Produces: OPML outlines that include `topFeed`, `offline`, `noAutoRefresh`, `readerMode`, `showCover`, and `showPictures` when that feed has a pictures override
- Also produces: `public static boolean getShowCoverPreference(Context context, String feedId)` in `Util.java`, which returns the stored Cover boolean with default `true` and does not consult pictures

- [ ] **Step 1: Add a Cover preference reader that ignores pictures**

`Util.showCover` returns false when pictures are hidden. OPML must export the stored Cover choice.

Add next to `showCover`:

```java
public static boolean getShowCoverPreference(Context context, String feedId) {
	SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
	return prefs.getBoolean(SETTINGS_SHOW_COVER + feedId, true);
}
```

- [ ] **Step 2: Expand the export query and outline attributes**

Change the export projection to:

```java
new String[] {
	FeedData.FeedColumns._ID,
	FeedData.FeedColumns.NAME,
	FeedData.FeedColumns.URL,
	FeedData.FeedColumns.WIFIONLY,
	FeedData.FeedColumns.TOPFEED,
	FeedData.FeedColumns.SYNC,
	FeedData.FeedColumns.NOAUTOREFRESH
}
```

Keep the existing Wi-Fi `category="/wifionly"` output.

After the URL, append:

```java
String feedId = cursor.getString(0);
builder.append("\" ").append(OpmlFeedSettings.TOP_FEED).append("=\"").append(OpmlFeedSettings.booleanAttribute(cursor.getInt(4) == 1));
builder.append("\" ").append(OpmlFeedSettings.OFFLINE).append("=\"").append(OpmlFeedSettings.booleanAttribute(cursor.getInt(5) == 1));
builder.append("\" ").append(OpmlFeedSettings.NO_AUTO_REFRESH).append("=\"").append(OpmlFeedSettings.booleanAttribute(!cursor.isNull(6) && cursor.getInt(6) == 1));
builder.append("\" ").append(OpmlFeedSettings.READER_MODE).append("=\"").append(Util.getViewerPrefs(context, feedId));
builder.append("\" ").append(OpmlFeedSettings.SHOW_COVER).append("=\"").append(OpmlFeedSettings.booleanAttribute(Util.getShowCoverPreference(context, feedId)));
if (Util.hasShowPicsOverride(context, feedId)) {
	builder.append("\" ").append(OpmlFeedSettings.SHOW_PICTURES).append("=\"").append(OpmlFeedSettings.booleanAttribute(Util.showPics(context, feedId)));
}
```

`writeData` needs the `Context` so it can read those preferences. Pass `context` from `exportToStream`.

Escape attribute values with `TextUtils.htmlEncode`.

- [ ] **Step 3: Compile**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`

Expected: BUILD SUCCESSFUL

---

### Task 3: Import feed settings from OPML

**Files:**
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/provider/OPML.java`

**Interfaces:**
- Consumes: `OpmlFeedSettings.parseBooleanAttribute`, `OpmlFeedSettings.parseReaderMode`, `Util.setViewerPrefs`, `Util.setShowCover`, `Util.setShowPics`
- Produces: OPML import that restores feed settings for new and existing URLs

- [ ] **Step 1: Apply attributes after resolving the feed id**

Keep matching by URL.

If the URL is new, insert the feed as today, including Wi-Fi only from `category="/wifionly"`. Read the new id from the insert URI.

If the URL already exists, use the existing feed id and update `wifionly`, `topfeed`, `sync`, and `noautorefresh` when those attributes are present.

Then apply preference attributes:

```java
Integer readerMode = OpmlFeedSettings.parseReaderMode(attributes.getValue(Strings.EMPTY, OpmlFeedSettings.READER_MODE));
if (readerMode != null) {
	Util.setViewerPrefs(context, feedId, readerMode.intValue());
}
Boolean showCover = OpmlFeedSettings.parseBooleanAttribute(attributes.getValue(Strings.EMPTY, OpmlFeedSettings.SHOW_COVER));
if (showCover != null) {
	Util.setShowCover(context, feedId, showCover.booleanValue());
}
Boolean showPictures = OpmlFeedSettings.parseBooleanAttribute(attributes.getValue(Strings.EMPTY, OpmlFeedSettings.SHOW_PICTURES));
if (showPictures != null) {
	Util.setShowPics(context, feedId, showPictures.booleanValue());
}
```

A missing `showPictures` attribute must not call `setShowPics`. That leaves the feed unset so it follows the global default.

Restore reader mode only with `Util.setViewerPrefs`. Do not write `readerMode` into `FeedData.FeedColumns.BEIMLADEN`.

Older OPML files with only title, URL, and Wi-Fi category still import.

Do not read or write username or password.

- [ ] **Step 2: Compile**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`

Expected: BUILD SUCCESSFUL

---

### Task 4: Back up remaining global settings

**Files:**
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/util/SettingsBackup.java`
- Modify: `sparseRSS/src/test/java/de/bernd/shandschuh/sparserss/util/SettingsBackupTest.java`

**Interfaces:**
- Consumes: existing settings JSON format
- Produces: settings backup that also includes `PREFERENCE_SCROLL_PAGE`, `PREFERENCE_TEASER`, `PREFERENCE_TEST_LIST_PREFS`, and `PREFERENCE_BROWSER_PACKAGE`

- [ ] **Step 1: Write the failing test**

Add to `SettingsBackupTest`:

```java
@Test
public void keepsGlobalReaderAndListPreferences() throws Exception {
	Map<String, Object> prefs = new HashMap<>();
	prefs.put("PREFERENCE_SCROLL_PAGE", true);
	prefs.put("PREFERENCE_TEASER", false);
	prefs.put("PREFERENCE_TEST_LIST_PREFS", true);
	prefs.put("PREFERENCE_BROWSER_PACKAGE", "com.android.chrome");
	prefs.put("PREFERENCE_VIEWER_PREFS7", 7);
	prefs.put("SETTINGS_SHOW_COVER7", false);
	prefs.put("SETTINGS_SHOW_PICTURES7", true);

	Map<String, Object> restored = SettingsBackup.fromJson(SettingsBackup.toJson(prefs));

	assertEquals(true, restored.get("PREFERENCE_SCROLL_PAGE"));
	assertEquals(false, restored.get("PREFERENCE_TEASER"));
	assertEquals(true, restored.get("PREFERENCE_TEST_LIST_PREFS"));
	assertEquals("com.android.chrome", restored.get("PREFERENCE_BROWSER_PACKAGE"));
	assertEquals(false, restored.containsKey("PREFERENCE_VIEWER_PREFS7"));
	assertEquals(false, restored.containsKey("SETTINGS_SHOW_COVER7"));
	assertEquals(false, restored.containsKey("SETTINGS_SHOW_PICTURES7"));
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.SettingsBackupTest`

Expected: FAIL because the new global keys are not exported.

- [ ] **Step 3: Add the global keys**

Add to `SettingsBackup.KEYS`:

```java
Util.PREFERENCE_SCROLL_PAGE,
Util.PREFERENCE_TEASER,
Util.PREFERENCE_TEST_LIST_PREFS,
Util.PREFERENCE_BROWSER_PACKAGE
```

Do not add diagnostics keys, ringtone, last refresh, last entry, or any `PREFERENCE_VIEWER_PREFS` / `SETTINGS_SHOW_COVER` / `SETTINGS_SHOW_PICTURES` key.

- [ ] **Step 4: Run test to verify it passes**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.SettingsBackupTest`

Expected: PASS

---

### Task 5: Delete leftover Cover and reader-mode preferences with the feed

**Files:**
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/Util.java`
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/provider/FeedDataContentProvider.java` in `URI_FEED` delete

**Interfaces:**
- Consumes: `Util.clearShowPics` from the pictures plan, `PREFERENCE_VIEWER_PREFS`, `SETTINGS_SHOW_COVER`
- Produces: `public static void clearFeedPreferences(Context context, String feedId)`

- [ ] **Step 1: Add the cleanup helper**

```java
public static void clearFeedPreferences(Context context, String feedId) {
	if (feedId == null || feedId.length() == 0) {
		return;
	}
	SharedPreferences.Editor editor = PreferenceManager.getDefaultSharedPreferences(context).edit();
	editor.remove(PREFERENCE_VIEWER_PREFS + feedId);
	editor.remove(SETTINGS_SHOW_COVER + feedId);
	editor.commit();
	clearShowPics(context, feedId);
}
```

- [ ] **Step 2: Call it when a feed is deleted**

In `FeedDataContentProvider.delete` for `URI_FEED`, after reading `feedId`, call:

```java
Util.clearFeedPreferences(getContext(), feedId);
```

- [ ] **Step 3: Compile**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`

Expected: BUILD SUCCESSFUL

---

### Task 6: Lint, debug build, and restore check

**Files:**
- Modify: `doc/feeds.md` to say OPML now stores feed-specific settings and settings JSON stores global settings
- Modify: `sparseRSS/src/main/res/values/strings.xml` settings export/import summaries if they currently imply only the settings screen

**Interfaces:**
- Consumes: the completed OPML and settings backup
- Produces: a verified debug APK

- [ ] **Step 1: Update the backup descriptions**

In `doc/feeds.md`, add that OPML export includes Top Feed, Offline, exclude from automatic refresh, reader mode, Cover, and Show pictures, and that credentials stay out.

Update `settings_export_settings_summary` to say the JSON file stores global app settings. Feed settings travel in OPML.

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

Export OPML and settings.

Change one feed's Cover, reader mode, and Show pictures. Change one global setting such as keep time.

Import the OPML and settings files. Confirm the feed settings and the global setting return.

If no device is connected, report that the device check could not run.

