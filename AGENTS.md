# Sparse RSS agent notes

## Version

After app changes, increment the version so Datadog can detect a regression.

- Edit `sparseRSS/src/main/AndroidManifest.xml`
- Raise `android:versionCode` by 1
- Raise `android:versionName` to the matching `major.minor` value (`2.46` / `246` becomes `2.47` / `247`)
- Add a short entry at the top of `doc/changelog.md`

Do this before installing a debug or release build that Datadog should treat as a new version. Datadog RUM uses the package `versionName`.
