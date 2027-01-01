# Datadog RUM SDK Update Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Update the Datadog Android RUM, OkHttp, Session Replay, and mapping-upload plugin to the current latest releases.

**Architecture:** Keep the existing opt-in `Diagnostics` setup. Change only the Gradle versions, then fix any compile or runtime API breaks in the current Datadog call sites. Do not add new Datadog features.

**Tech Stack:** Java 17, Datadog Android SDK, Datadog Android Gradle plugin, OkHttp.

## Global Constraints

- Current SDK is `3.15.0`; target SDK is `3.18.0`
- Current Gradle plugin is `1.31.0`; target plugin is `1.32.0`
- Modules stay `dd-sdk-android-rum`, `dd-sdk-android-okhttp`, `dd-sdk-android-session-replay`, and `dd-sdk-android-session-replay-material`
- Gradle project root is the repository root; the only module is `:sparseRSS`
- Build with JDK 17: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`
- Run `:sparseRSS:lintDebug` before finishing; it must report 0 errors
- Package and `applicationId` stay `de.bernd.shandschuh.sparserss`
- Diagnostics stay opt-in; do not change the default client token or RUM application id
- After app changes, increment `android:versionCode` and `android:versionName` and add a `doc/changelog.md` entry
- Do not commit unless the user asks
- Execute this plan after the PDF reader, per-feed pictures, settings backup, and reader-options cleanup plans

## Current call sites

- `sparseRSS/build.gradle`: SDK `3.15.0`, plugin `1.31.0`
- `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/util/Diagnostics.java`: `Datadog.initialize`, `Rum.enable`, `SessionReplay.enable`, `DatadogInterceptor`, `GlobalRumMonitor`
- `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/util/FeedHttpFetch.java`: comments only
- Release mapping upload uses `uploadMappingRelease` when `DD_API_KEY` or `DATADOG_API_KEY` is set

Latest versions confirmed on 2027-01-01 from Maven Central and the Datadog GitHub releases: SDK `3.18.0` (2026-12-21), plugin `1.32.0` (2026-10-29).

---

### Task 1: Confirm the latest published versions

**Files:**
- None

**Interfaces:**
- Consumes: Maven Central metadata
- Produces: the exact SDK and plugin versions this plan will install

- [ ] **Step 1: Read Maven metadata**

Fetch:

- `https://repo1.maven.org/maven2/com/datadoghq/dd-sdk-android-rum/maven-metadata.xml`
- `https://repo1.maven.org/maven2/com/datadoghq/dd-sdk-android-gradle-plugin/maven-metadata.xml`

If either latest release is newer than `3.18.0` or `1.32.0`, use that newer release instead and record it in the task report.

- [ ] **Step 2: Read the SDK changelog from 3.15.0 to the chosen version**

Read `https://github.com/DataDog/dd-sdk-android/blob/develop/CHANGELOG.md` for breaking API notes that affect `Diagnostics.java`.

---

### Task 2: Update Gradle versions

**Files:**
- Modify: `sparseRSS/build.gradle`

**Interfaces:**
- Consumes: versions confirmed in Task 1
- Produces: a project that resolves Datadog SDK `3.18.0` and plugin `1.32.0`, or the newer versions confirmed in Task 1

- [ ] **Step 1: Bump the plugin and SDK**

In `sparseRSS/build.gradle` change:

```gradle
classpath 'com.datadoghq:dd-sdk-android-gradle-plugin:1.31.0'
```

to:

```gradle
classpath 'com.datadoghq:dd-sdk-android-gradle-plugin:1.32.0'
```

and:

```gradle
def datadog_version = '3.15.0'
```

to:

```gradle
def datadog_version = '3.18.0'
```

Leave the four Datadog module lines unchanged.

- [ ] **Step 2: Compile**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:assembleDebug`

Expected: BUILD SUCCESSFUL. If compile fails on a Datadog API change, fix only the broken call sites in `Diagnostics.java` and compile again.

---

### Task 3: Keep Diagnostics behavior and verify

**Files:**
- Modify: `sparseRSS/src/main/java/de/bernd/shandschuh/sparserss/util/Diagnostics.java` only if Task 2 required an API fix
- Modify: `sparseRSS/src/main/AndroidManifest.xml`
- Modify: `doc/changelog.md`

**Interfaces:**
- Consumes: the updated SDK
- Produces: the same opt-in RUM, OkHttp, and Session Replay behavior on the new SDK

- [ ] **Step 1: Confirm Diagnostics still uses the current APIs**

`Diagnostics.start` must still:

- initialize Datadog with the stored or default token and site
- enable RUM with `RumConfiguration.Builder`, activity view tracking, user interactions, long tasks, and non-fatal ANRs
- enable Session Replay with the existing mask settings and `MaterialExtensionSupport`
- add `DatadogInterceptor` only when Datadog is initialized

Do not add Flags, Profiling, or WebView tracking.

- [ ] **Step 2: Increment the app version**

Raise `versionCode` by 1 and `versionName` to the matching value. Add a changelog entry that the Datadog RUM SDK was updated.

- [ ] **Step 3: Run unit tests, assemble, lint, and a release compile**

Run:

```
JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home sh ./gradlew :sparseRSS:testDebugUnitTest :sparseRSS:assembleDebug :sparseRSS:lintDebug :sparseRSS:assembleRelease -PlocalRelease
```

Expected: BUILD SUCCESSFUL and lint 0 errors.

- [ ] **Step 4: Install over the existing debug app without clearing data**

Run: `adb install -r sparseRSS/build/outputs/apk/debug/sparseRSS-debug.apk`

Do not run `adb shell pm clear`.

Launch Sparse RSS and confirm the feed overview opens. If diagnostics are already enabled on the device, leave that setting as it is.

If no device is connected, report that the device check could not run.
