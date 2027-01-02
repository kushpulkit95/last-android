# LAST.
**Life, remembered.**

A Nothing-inspired, offline-first Android activity tracker for irregular everyday activities. Know when you last did something and how often you do it, without streaks or guilt.

## Status
M4 was accepted on 2027-01-02. All 33 JVM and 41 isolated device tests passed. M4 was merged and pushed at dad6927. M5.1 was accepted (67/67) at 231df56. M4 includes local activity management, one-tap logging with Undo, backdated entries, statistics, Calendar, Activity Details and full-screen history. The app runs offline without an account. Automatic backup is disabled. M5.2 passed the 11-step walkthrough, including five synthetic fixtures and matching restored counts and values.

M5 integration is complete with 44 JVM and 54 isolated phone tests passing. The Git checkpoint is pending. M6 and M7 have not started.

## Using LAST.
- Home offers Grid and List, circular quick-log buttons and an outlined New Activity pill. Tap a card for Details, its icon for management or hold the plus to choose a date and time.
- Calendar uses a Monday-first month grid, activity filters, a daily timeline and a filled Add Log pill. Archived activities are optional.
- Details shows elapsed days, four statistics and preferred interval status. Expand any of the three latest logged dates or open full history. Management History reaches the same screen.

- Settings saves theme, dashboard layout, sorting and haptics locally with DataStore Preferences. Pin activities from management. Reorder Activities supports handles and accessible arrows within each group. About includes version, source and offline licence information.

## Backing up safely
Open Settings → Backup & restore. Export to a trusted destination and protect the unencrypted file. Import validates the selected document before preview. Restore replaces all activities, logs and persistent preferences, including archived records. Export current data first if you need to keep it. Each successful restore replaces the one private recovery copy with the data it displaced. Uninstalling or losing the device removes this copy. The v1 limits are 8 MiB of formatted UTF-8 JSON and 40,000 combined activities and logs. Both apply. The app checks exported bytes against the importer and refuses replacement if it cannot preserve the current data. See [backup format and recovery](docs/BACKUP.md).

## Development
Kotlin, Jetpack Compose, Navigation Compose 2.9.7, Room v1 and Flow. The Glance debug widget is an independent simulation. Open the project in Android Studio and sync Gradle. Run `./gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:compileReleaseKotlin` on Windows. Use only the isolated variant for approved device tests. See `AGENTS.md`, `docs/ARCHITECTURE.md` and `docs/PROGRESS.md`.

## Distribution
A signed APK is planned for GitHub Releases. No download is available yet. Independent project, not affiliated with Nothing. Licence to be selected before public release.
