# Per-Feed Pictures Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Let each feed show or hide article pictures independently, with the global Disable pictures setting as the default for feeds that have not chosen.

**Architecture:** Store an optional per-feed boolean in SharedPreferences, same pattern as Cover. Resolve pictures from the article's feed id when loading the article. Feed settings writes the explicit per-feed value. Cover art follows the same per-feed pictures result.

**Tech Stack:** Java 17, Android Views, SharedPreferences, JUnit 4 unit tests.

## Global Constraints

- Spec: `docs/superpowers/specs/2027-01-01-per-feed-pictures-design.md`
- Gradle project root is the repository root; the only module is `:sparseRSS`
- Build with JDK 17: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`
- Run `:sparseRSS:lintDebug` before finishing; it must report 0 errors
- Package and `applicationId` stay `de.bernd.shandschuh.sparserss`
- Preference key is `SETTINGS_SHOW_PICTURES` + feed id
- Global default remains `pictures.disable`
- Keep Show pictures in SharedPreferences so the later backup plan can store it in OPML by feed URL
- Do not download RSS images during refresh; leave `handler.setFetchImages(false)` unchanged
- Do not change keep time
- Do not implement OPML or settings-file backup in this plan
- Do not commit unless the user asks
- Do not implement this as part of the PDF reader work

---

### Task 1: Resolve unset feeds against the global default

**Files:**
- Create: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/util/FeedPictures.java`
- Test: `sparseRSS/src/test/java/de/bernd/shandschuh/sparserss/util/FeedPicturesTest.java`

**Interfaces:**
- Consumes: none
- Produces: `public static boolean showPics(boolean globalShowPics, Boolean feedOverride)`

- [ ] **Step 1: Write the failing test**

```java
package de.bernd.shandschuh.sparserss.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FeedPicturesTest {

	@Test
	public void unsetFeedFollowsGlobalDefault() {
		assertTrue(FeedPictures.showPics(true, null));
		assertFalse(FeedPictures.showPics(false, null));
	}

	@Test
	public void feedOverrideWinsOverGlobalDefault() {
		assertTrue(FeedPictures.showPics(false, Boolean.TRUE));
		assertFalse(FeedPictures.showPics(true, Boolean.FALSE));
	}
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.FeedPicturesTest`

Expected: FAIL because `FeedPictures` does not exist.

- [ ] **Step 3: Write minimal implementation**

```java
package de.bernd.shandschuh.sparserss.util;

public final class FeedPictures {

	private FeedPictures() {
	}

	public static boolean showPics(boolean globalShowPics, Boolean feedOverride) {
		if (feedOverride != null) {
			return feedOverride.booleanValue();
		}
		return globalShowPics;
	}
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest --tests de.bernd.shandschuh.sparserss.util.FeedPicturesTest`

Expected: PASS

---

### Task 2: Read and write the per-feed preference

**Files:**
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/Util.java` next to `showPics` and `showCover`

**Interfaces:**
- Consumes: `FeedPictures.showPics(boolean globalShowPics, Boolean feedOverride)`, existing `Util.showPics(Context context)`
- Produces:
  - `public static final String SETTINGS_SHOW_PICTURES = "SETTINGS_SHOW_PICTURES"`
  - `public static boolean showPics(Context context, String feedId)`
  - `public static void setShowPics(Context context, String feedId, boolean show)`
  - `public static boolean hasShowPicsOverride(Context context, String feedId)`
  - `public static void clearShowPics(Context context, String feedId)`
  - `Util.showCover(Context context, String feedid)` uses `showPics(context, feedid)` instead of the global `showPics(context)`

- [ ] **Step 1: Add the preference helpers**

Keep the existing global `showPics(Context context)`.

Add:

```java
public static final String SETTINGS_SHOW_PICTURES = "SETTINGS_SHOW_PICTURES";

public static boolean showPics(Context context, String feedId) {
	boolean globalShowPics = showPics(context);
	if (feedId == null || feedId.length() == 0) {
		return globalShowPics;
	}
	SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
	String key = SETTINGS_SHOW_PICTURES + feedId;
	Boolean feedOverride = prefs.contains(key) ? Boolean.valueOf(prefs.getBoolean(key, globalShowPics)) : null;
	return FeedPictures.showPics(globalShowPics, feedOverride);
}

public static void setShowPics(Context context, String feedId, boolean show) {
	SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
	SharedPreferences.Editor editor = prefs.edit();
	editor.putBoolean(SETTINGS_SHOW_PICTURES + feedId, show);
	editor.commit();
}

public static boolean hasShowPicsOverride(Context context, String feedId) {
	if (feedId == null || feedId.length() == 0) {
		return false;
	}
	return PreferenceManager.getDefaultSharedPreferences(context).contains(SETTINGS_SHOW_PICTURES + feedId);
}

public static void clearShowPics(Context context, String feedId) {
	if (feedId == null || feedId.length() == 0) {
		return;
	}
	SharedPreferences.Editor editor = PreferenceManager.getDefaultSharedPreferences(context).edit();
	editor.remove(SETTINGS_SHOW_PICTURES + feedId);
	editor.commit();
}
```

Change `showCover` so the first check is:

```java
if (!showPics(context, feedid)) {
	return false;
}
```

- [ ] **Step 2: Compile**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`

Expected: BUILD SUCCESSFUL

---

### Task 3: Add the feed settings checkbox

**Files:**
- Modify: `sparseRSS/src/main/res/layout/feedsettings_content.xml`
- Modify: `sparseRSS/src/main/res/values/strings.xml`
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/FeedConfigActivity.java`

**Interfaces:**
- Consumes: `Util.showPics(Context context)`, `Util.showPics(Context context, String feedId)`, `Util.setShowPics(Context context, String feedId, boolean show)`
- Produces: feed settings checkbox `@+id/showpicturescheckbox` labeled `@string/showpictures`

- [ ] **Step 1: Add the string and checkbox**

In `strings.xml`:

```xml
<string name="showpictures">Show pictures</string>
```

In `feedsettings_content.xml`, after the Top Feed checkbox:

```xml
<CheckBox
	android:layout_margin="5dp"
	android:id="@+id/showpicturescheckbox"
	android:layout_width="fill_parent"
	android:layout_height="wrap_content"
	android:text="@string/showpictures" />
```

- [ ] **Step 2: Load, save, and restore the checkbox**

In `FeedConfigActivity`, add `private CheckBox showPicturesCheckBox;` and bind it with `findViewById(R.id.showpicturescheckbox)`.

On insert, after a successful feed insert:

```java
Util.setShowPics(FeedConfigActivity.this, insert.getLastPathSegment(), showPicturesCheckBox.isChecked());
```

On edit load, after `spinner.setSelection(...)`:

```java
showPicturesCheckBox.setChecked(Util.showPics(FeedConfigActivity.this, uri.getLastPathSegment()));
```

On edit save:

```java
Util.setShowPics(FeedConfigActivity.this, getIntent().getData().getLastPathSegment(), showPicturesCheckBox.isChecked());
```

On new-feed first open, default the checkbox with `Util.showPics(this)`.

Save and restore `showPicturesCheckBox.isChecked()` in `onSaveInstanceState` / `restoreInstanceState` under the key `"showpictures"`.

- [ ] **Step 3: Compile**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`

Expected: BUILD SUCCESSFUL

---

### Task 4: Show pictures from the article feed id

**Files:**
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/EntryPagerAdapter.java`
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/EntryActivity.java`

**Interfaces:**
- Consumes: `Util.showPics(Context context, String feedId)`, `Util.showCover(Context context, String feedid)`
- Produces: `DtoEntry.feedId` and `DtoEntry.showPics` used when stripping images and deciding cover art

Opening **All** or a widget sets `EntryActivity.feedId` to `0`. Resolve pictures from the article row's `feedid`.

- [ ] **Step 1: Store feed id and picture visibility on the article**

Add to `DtoEntry`:

```java
String feedId;
boolean showPics;
```

In `ladeDtoEntry`, after reading `_id`:

```java
int feedIdPosition = entryCursor.getColumnIndex(FeedData.EntryColumns.FEED_ID);
dto.feedId = entryCursor.getString(feedIdPosition);
dto.showPics = Util.showPics(mContext, dto.feedId);
```

`ARTICLE_WITHOUT_FULLTEXT_PROJECTION` already includes `FeedData.EntryColumns.FEED_ID`.

- [ ] **Step 2: Strip images from the article setting**

Replace:

```java
if (!mContext.showPics) {
```

with:

```java
if (!dto.showPics) {
```

In `checkViews`, replace `if (!mContext.showPics)` with `if (!dtoEntry.showPics)`. Image stripping in `ladeDtoEntry` is what actually hides pictures today; this keeps the WebView path on the same article setting.

- [ ] **Step 3: Gate cover art with the article feed**

Change `EntryActivity.shouldShowCover` to:

```java
public boolean shouldShowCover(DtoEntry dto) {
	if (dto == null || dto.feedId == null) {
		return false;
	}
	if (!Util.showCover(this, dto.feedId)) {
		return false;
	}
	if (dto.linkGrafik != null && !"".equals(dto.linkGrafik)) {
		return true;
	}
	return false;
}
```

Leave the article-menu Cover toggle writing `SETTINGS_SHOW_COVER` + activity `feedId`. That menu path is unchanged.

Keep `EntryActivity.showPics = Util.showPics(this)` only if other code still reads the activity field. Article image stripping must use `dto.showPics`.

- [ ] **Step 4: Compile and run unit tests**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest :sparseRSS:assembleDebug`

Expected: BUILD SUCCESSFUL

---

### Task 5: Delete the pictures preference with the feed

**Files:**
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/provider/FeedDataContentProvider.java` in `URI_FEED` delete

**Interfaces:**
- Consumes: `Util.clearShowPics(Context context, String feedId)`
- Produces: feed delete removes `SETTINGS_SHOW_PICTURES` + feed id

- [ ] **Step 1: Clear the preference on feed delete**

In `FeedDataContentProvider.delete` for `URI_FEED`, after reading `feedId`, call:

```java
Util.clearShowPics(getContext(), feedId);
```

- [ ] **Step 2: Compile**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`

Expected: BUILD SUCCESSFUL

---

### Task 6: Lint, debug build, and device check

**Files:**
- None unless lint or the device check finds a defect

**Interfaces:**
- Consumes: the completed per-feed pictures setting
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

Leave global **Disable pictures** on.

Edit one comic feed, enable **Show pictures**, save, refresh if needed, and open a comic article. Confirm images appear.

Open a news article from a feed that was never given a pictures override. Confirm images stay hidden.

If no device is connected, report that the device check could not run.

