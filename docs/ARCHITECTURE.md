# Architecture
One Android app module, Kotlin, Compose Material 3, Navigation Compose, lightweight MVVM, Flow/StateFlow, Room, Glance AppWidget 1.2.0, java.time, manual application container. Package com.pulkit.last, minSdk 26. DataStore holds app preferences. Keep existing compatible Gradle/Kotlin/Compose versions. Add dependencies only when needed.

## Data model (implementation defaults)
ActivityEntity: id UUID string primary key, name, iconKey, colorKey, preferredIntervalDays nullable positive Int, createdAt epoch millis, archived Boolean. ActivityLogEntity: id UUID string primary key, activityId foreign key cascade delete, occurredAt epoch millis, recordedDate ISO LocalDate, recordedZoneId, note nullable. Index activityId and recordedDate; consider composite index for queries. No unique constraint on activity/date. Use stable IDs for undo, widget bindings and backups. Room schema export and explicit migrations; never destructive fallback.

## M2.1–M2.3 implementation
Room 2.8.4 uses the Room Gradle plugin and KSP 2.3.9. Keep the exported `app/schemas/com.pulkit.last.data.local.LastDatabase/1.json` with the source. Version 1 of `last.db` starts empty. The activities table uses UUID strings, epoch millisecond creation times, stable lowercase icon and colour keys, nullable positive interval days and an archive flag. The activity_logs table reserves epoch millisecond occurrence time, ISO local date text, zone ID and optional note. Separate indexes cover activityId and recordedDate. The foreign key cascades on deletion. No destructive fallback. M3 uses the existing log table.

LastApplication lazily owns AppContainer, the database and ActivityRepository. Room dispatches suspend writes and Flow queries off the UI thread. The repository validates inputs, assigns UUIDs and uses an injectable clock. Editing leaves identity, creation time and archive status intact. The dashboard observes active rows in creation order with UUID as a tie breaker. HomeViewModel exposes StateFlow collected with lifecycle-runtime-compose 2.11.1. Only previews and tests consume samples. Newly created rows show Never logged and zero weekly entries until their first log. Widgets share the repository from M6.1.

The shared create/edit sheet keeps a draft in the activity ViewModel during rotation. Blank interval means disabled. Otherwise require decimal digits representing a positive Int. A save guard prevents concurrent submissions. Failed writes leave the draft open. Unsaved drafts are not persisted across process death. The picker stores keys, with circle and gray as display fallbacks.

Automatic backup is disabled with allowBackup=false. Legacy full-backup rules and API 31+ cloud-backup and device-transfer rules exclude app storage, including databases. Verify the merged manifest and packaged XML when dependencies change. [Android backup behaviour](https://developer.android.com/identity/data/autobackup) varies by manufacturer for device transfer on Android 12 and later. The configuration cannot guarantee every vendor transfer path. Manual JSON remains M5.

## M2.4–M2.5 management and schema audit
HomeViewModel observes active and archived rows separately. The selected activity UUID identifies the edit target. A field update preserves createdAt, archived status and log relationships. Archive and restore change only archived. A guarded confirmation step precedes the repository delete and SQLite cascade. Failed actions keep the menu or draft available for retry.

The exported v1 schema matches the documented data model. Neither the tracked requirements nor their Git history specify isPinned or sortOrder. The planned name, recency and elapsed sorts derive from activity names and occurrences. The sort preference belongs in M5 preferences. M5.1 stores pinning and manual ordering as presentation preferences outside Room. No version change or migration for M2.5.

The log ID and parent ID are text, with a primary key on ID and a cascading foreign key to activities. UUID generation and valid ISO dates and zone IDs are application contracts. SQLite does not enforce their format. The two non-unique indexes support activity and calendar queries including multiple logs on one date. Evaluate a composite index against M3/M4 query plans. Epoch milliseconds, recorded local date and zone support sorting and calendar counts. Stable IDs support later backup references and widget bindings. Validate IDs, dates and references during import.

## Safe Android testing
The previous connected debug run targeted the owner's app ID. Android's test APK installer supports [post-test removal](https://android.googlesource.com/platform/tools/base/+/5a9555cf396297f4bfb54a0df80e8c600cef6ec4/utp/android-test-plugin-host-apk-installer-proto/src/main/proto/android_apk_installer_config.proto). Cleanup is consistent with the observed uninstall. Using a temporary database alone cannot protect an installation.

1. Prefer a disposable emulator. Otherwise connect only one approved, unlocked test device. Use the isolated build type for instrumentation. Debug and release keep com.pulkit.last. Never run an older branch's connectedDebugAndroidTest on a personal installation.
2. Build with `.\gradlew.bat :app:assembleIsolated :app:assembleIsolatedAndroidTest`. Check the APK manifests with AAPT2 before installation. Expect com.pulkit.last.isolated and com.pulkit.last.isolated.test targeting only com.pulkit.last.isolated, with no shared UID. Reserve both packages for disposable fixtures. The isolated provider and configuration activity belong to LAST. Test and use its private storage.
3. Run `.\gradlew.bat :app:connectedIsolatedAndroidTest` for the suite. The runner may remove the test installation. Tests use in-memory Room, a random test file or the isolated app's own sandbox. Never clear, uninstall or point tests at com.pulkit.last. JVM tests remain available via `:app:testDebugUnitTest`.
4. To check separate processes, install both verified isolated APKs on a fresh test target. Run the following twice, replacing PHASE with write then read without reinstalling between runs. The default suite instead recreates the activity. If the read phase is interrupted, retry read without writing a second fixture.

```powershell
adb shell am instrument -w -e class com.pulkit.last.RestartDeviceTest -e restart PHASE com.pulkit.last.isolated.test/androidx.test.runner.AndroidJUnitRunner
```

## M3 Part 2 - custom entries and history
HomeViewModel owns LogController and its in-memory draft across configuration changes. Process death may discard unsaved input. Only one form write runs at a time. Successful insertions use the same exact-ID Undo as quick logs. Failed writes keep the draft. Notes are trimmed and blank notes become SQL NULL.

LogInput freezes the device zone at creation of a new draft. Edits and date shortcuts use the entry's original zone, including after travel. The Material date picker exchanges UTC midnight as a calendar label only. Resolve the chosen local minute using zone rules, reject gaps and future dates or instants, and require a valid offset for repeated times. Existing occurrences preselect their offset. Unchanged local minute and offset preserve the exact original milliseconds. A changed occurrence uses minute precision. Entries may predate activity creation.

Room v1 updates occurrence, recorded date and note by matching entry ID, parent ID and zone. Confirmed deletion targets one entry UUID. History observes one activity in descending occurrence order then ascending ID. Display stored date and time derived in the recorded zone. The lazy UI currently collects the full activity list. Revisit paging if large histories warrant it. The existing daily projection updates all counts, latest date and distinct-date intervals without stored counters.

## M3 Part 1 — quick logging
Each plus click launches one suspend write from HomeViewModel. ActivityRepository uses an injectable Clock and zone provider. Each log stores its own UUID, occurrence epoch milliseconds, ISO local date, zone ID and a null note. The repository rejects future instants. Room checks the activity is active and inserts in one transaction, so concurrent archive or deletion cannot slip between the check and the insert. Same-day and same-millisecond taps remain separate records.

Only a completed insert returns an ID for Undo. The latest completed result replaces the current short snackbar. Earlier successful taps remain recorded. The ViewModel consumes the displayed notice once by identity. Expired, replaced or repeated callbacks cannot delete another record. Deletion matches only that log UUID. A missing row and a failed delete have distinct feedback. Pending notices are transient across process death.

The dashboard combines the active activity stream with one Room projection grouped by activity ID and recorded date, containing each date's count and latest timestamp. No queries per card or stored counters. The projection refreshes on log changes. Statistics run on Dispatchers.Default and recalculate against a new local date without requiring a database change. The foreground receiver listens for date, time and time-zone changes. Resume and successful quick logs also recheck the local date. No background worker is required.

ActivityStats uses the recorded date of the latest instant for elapsed days, choosing the later date if timestamps tie. Negative differences clamp to zero. Week and month use half-open local date ranges and count all occurrences. Mean consecutive gaps equal the span of the sorted distinct dates divided by the number of gaps, with no rounding. Fewer than two dates yields null. Total, monthly count, latest time and average are available from the repository for future screens. An absent activity in the grouped projection means no logs.

## Time semantics
Store occurrence instant and original local calendar date/zone; backdated entries use chosen local date/time and zone. Reject future dates/instants; handle DST safely. Today uses device local date. Elapsed days = calendar-day difference (clamp negative after timezone travel); never logged has no numeric value. Week Monday–Sunday; month calendar month. Counts include every log. Average interval = mean of gaps between sorted distinct recorded dates, unavailable for fewer than two dates. Preferred interval measured from latest recorded date; due at equality, overdue beyond, no status if never logged or interval absent. Inject Clock/zone for deterministic tests. Refresh app on resume/date changes; widget refresh best effort.

## Flow and packages
ui/{home,calendar,activity,settings,components,navigation,theme}; data/{local,repository,preferences,backup}; widget; util. UI observes ViewModel state; ViewModel calls repository; repository owns shared Room writes and queries. Widget uses same repository and requests refresh after mutations. No duplicated persistent counters. DataStore stores theme, layout, sort, haptics and widget configuration as appropriate. Use lifecycle-aware collection and IO dispatch for file operations.

## Backup
See [Backup version 1 and recovery](BACKUP.md). Android JsonReader and JsonWriter process explicit portable records. The native document picker provides content URIs. No storage or network permission is required. Never log backup contents.

## M1.4 widget feasibility (historical, replaced by M6.1)

**Verified locally.** The debug APK builds with [Glance AppWidget 1.2.0](https://developer.android.com/jetpack/androidx/releases/glance), Gradle 9.6.0, AGP 9.5.3, Kotlin Compose plugin 2.2.10, Compose BOM 2026.02.01 and SDK 37 (minimum 26). No existing version changed. The build's packaged manifest registers DemoReceiver and provider metadata. WorkManager comes through Glance. Its network-state permission is removed in debug because there are no network constraints. Neither INTERNET nor ACCESS_NETWORK_STATE appears in the packaged manifest. WorkManager's wake lock, boot and foreground service declarations remain. The APK contains Doto and all three widget drawables. JVM tests cover sample calculations and layout selection. They do not render RemoteViews.

**Approved M1 prototype and M6 checks**

The owner approved the refined implementation on a Nothing Phone. All tested dimensions resized correctly and the #1B1B1B dark surface matched adjacent widgets. The specific sizes tested were not enumerated. Treat the following thresholds as implementation settings. Independent instances, action routing, refresh timing and lifecycle behaviour still need explicit production verification in M6.

- The owner placed the original widget on a Nothing Phone and approved Doto. The original horizontal-only footprint was too large. The debug provider now requests 2×2 initially (110×110 dp for older hosts), with both axes resizable from 110×48 to 440×220 dp. Release has no receiver.
- [Glance responsive layouts](https://developer.android.com/develop/ui/compose/glance/build-ui) use the same minimum DpSize values as WidgetLayout.forSize. Glance provides variants and the launcher determines the actual fit. LocalSize represents the selected variant, not a measured launcher cell count. At 230×96 dp or larger use expanded (about 4×2). Wide but shorter uses slim (about 4×1). Narrow with at least 96 dp height uses compact (about 2×2). At 110×48 the narrow, short fallback drops the icon and frequency. It keeps the name, Doto digits, day unit, DEMO and 48 dp action.
- Launcher grid, padding and corner masks can alter effective bounds or rule out a one-row size. In M6 check actual dimensions across launchers, large fonts, longer names and multi-digit frequencies before fixing production thresholds. Widget day/night resources follow system appearance independently of the temporary app toggle.
- Glance builds RemoteViews. Its [FontFamily API](https://developer.android.com/reference/kotlin/androidx/glance/text/FontFamily) does not accept a Compose bundled font resource. The prototype draws just the two digits with Android Paint using the local Doto font and its weight and roundness axes. A bounded bitmap with a spoken label is tinted by the host. This costs allocation and RemoteViews payload and lacks native font scaling. All other text stays native. An original vector shower replaces the Compose Canvas sprite. Validate tint, glyph edges, contrast and 24 dp background corners on hardware. Prefer native numerals if the bitmap is unreliable.
- The body launches MainActivity. The 48 dp plus invokes SimulateLog. Only a simulated tap count lives in Glance's default per-ID preferences. The callback edits the supplied GlanceId's state and requests update for that ID. The sample starts at 02 days and twice this week. Each tap adds one to the weekly count and sets elapsed days to 00. No activity records, date logic, periodic updates or app-scheduled work. Check independent instances, rapid taps, process restart, resize and removal/re-add. Confirm that plus does not launch the app and body does not increment. Host refresh timing is unverified.

**M6 recommendation.** [Glance state](https://developer.android.com/develop/ui/compose/glance/manage-state) can use per-widget preferences or a custom state definition. Avoid relying on process memory. Replace the demo count with an activity UUID binding per widget. Derive all values from the shared repository, dispatch real logging through it, deep-link to details and handle missing or archived activities. Refresh affected instances after writes and restore. Test best-effort local date changes and process restart before deciding whether scheduled work is justified. Do not promise exact midnight delivery.

## Verification
Unit test date/statistics rules and backup validation. Room/instrumented tests for persistence, cascades and atomic restore. Test widgets and lifecycle on physical device. Keep signing secrets outside repository.

## M3 grouped history presentation
ActivityDestination collects the selected activity flow and groups off the main thread. HistoryDay sorts original recorded dates descending, then entries by occurrence descending and UUID ascending. The weekday comes from the stored date. Android's 24-hour preference selects the clock format. Use the original zone at the occurrence for wall time and offset, including DST. Entry details shows seconds, zone, offset and full note.

The shared historyRows builder renders groups with the device clock preference and entry callbacks. Date keys identify sticky headings. UUID keys identify lazy rows, inline expansion and menu targets. Rows draw adjoining portions of the daily tile so large days remain lazy. No changes to Room, statistics, writes or the debug widget.

## M3 final interactions

DatePickerState was already remembered with no external mode writer. Material animates both mode content and size inside the dialog. Key the DatePicker subtree by display mode to avoid overlapping outgoing input and incoming calendar transitions. Keep state outside the key, including selected UTC calendar millis and displayed month. This is a targeted mitigation. Automated switching did not establish the precise visual flicker cause or implicate the keyboard.

TimeDialog reads the Android clock convention at opening. Numeric draft fields convert to LocalTime only for valid input. The existing shared form retains the original offset and sub-minute precision when time is unchanged. The repository still validates occurrence time and DST.

## M4.1 calendar
HomeViewModel owns CalendarController. A null date follows the M3 local day flow across midnight, resume and zone changes. Explicit dates stay fixed until Today. LocalDate.plusMonths handles clamping. ViewModel state survives tab changes and ordinary configuration changes, with no disk preferences. A null UUID set matches all eligible activities. An empty set matches none. Intersect explicit sets with existing UUIDs to drop deletions, and apply archive eligibility separately.

Room v1 observes ordered activity metadata, distinct recordedDate/activityId pairs in a half-open month range and individual selected-day entries ordered by occurredAt descending then UUID ascending. The recordedDate index supports both queries. Flow switches subscriptions as dates change. Background processing combines the snapshots, applies the same filter to both projections and sorts indicators by UUID. No per-cell queries or new statistics tables.

Calendar reuses the original-zone clock formatter, note expansion, menu, details and confirmation dialog, LogController and Undo. New drafts take the selected day and current local minute. Historical times resolve under the existing gap and overlap rules. Only active activities are offered for additions. M4.2 shares lazy history rows and entry actions.

## M4.2 Activity destinations
Navigation Compose 2.9.7 hosts the existing tab shell, details/{id} and history/{id}. Only the UUID travels between destinations. Back restores the previous lazy list and tab state. An absent row returns to tabs. Navigation Compose was absent from the M4.1 catalog and is the only new direct library.

HomeViewModel exposes a lifecycle-collected flow combining a single Room activity, its ordered logs and the existing local day flow. Grouping and calculateStats run on Dispatchers.Default. The latest occurrence uses the latest recorded date for tied instants. Daily grouping feeds both the preview and complete history. All selected activity logs are loaded in memory, with lazy rendering and no persisted counters. Consider paging if very large histories warrant it.

A shared LazyListScope builder renders keyed logs and sticky dates in each single scrolling container. EntryDialog and LogController preserve original-zone display, exact UUID edits and confirmed deletion. The existing management, quick log, custom form and snackbar actions remain shared. Full history uses no sheet resizing.

## M4.2 consolidated refinement
DetailsState selects the first three distinct descending recorded-date groups after groupHistory sorts logs. The Details destination passes only these groups to historyRows. Saveable expansion keys are ISO recorded dates scoped to the activity. Drop keys leaving the preview. New dates start collapsed. UUID-keyed entries use the same rendering and actions as full history. Full history receives all groups, always expanded, with sticky dates.

Management dismisses before calling the same history/{id} route as View All History. The origin remains below history on the back stack, including archived management. HistorySheet, its handle and controller selection were removed. EntryDialog is independent of presentation. TD-001 resolved through architectural replacement on 2027-01-02 after physical acceptance. The removed sheet has no remaining consumers.

The previous preview already used `take(3)` after grouping by recorded date. Testing did not reproduce a fourth date in the preview. All entries in each selected group were expanded, and management opened a separate complete history. The accepted design clarifies that distinction through collapsed dates and a single full-history destination.

## M5.1 preferences and organisation
AppContainer supplies StoredSettings using one application-context preferencesDataStore delegate. DataStore Preferences 1.0.0 was already resolved in debug and is now a direct dependency for all variants. The Settings snapshot uses SYSTEM, GRID, CREATION_ORDER, haptics on, an empty pin set and creation order by default. Missing and unknown enum keys fall back independently. Writes edit changed keys only. HomeViewModel collects settings eagerly and defers first themed content until a value arrives. Read errors report and retry with defaults. Write errors surface without optimistic success. LocalHapticFeedback gates Compose feedback including combined clicks. No direct vibrator calls.

The creation-ordered Room stream includes archived rows. On ID changes and startup, intersect pins with valid IDs, deduplicate the comma-separated UUID sequence, remove deleted IDs and append missing ones. Reorder saves against fresh rows, replacing only matching active group slots and preserving archived positions. One DataStore edit sets order and mode. Room v1 stays authoritative for existence. Room and DataStore have no shared transaction. Stale references cannot hide rows. Reconciliation runs again after restart or membership change.

Home combines active rows, existing statistics and preferences off the main thread. Pinned first, then selected comparison, then ascending creation timestamp and UUID. Recently added reverses timestamp only. Recency uses latest occurrence milliseconds with nulls last descending and first ascending. Alphabetical uses String.CASE_INSENSITIVE_ORDER. Frequency counts individual Monday to Sunday logs, highest first.

## M5.2 backup
AppContainer owns BackupManager, LocalData and the session gate. A session binds activity repository writes and DataStore updates to a shared mutex. HomeViewModel only receives gated preferences. Restore invalidates the session and starts a new ViewModel store generation after readback, so pending Undo, navigation, drafts and queued old reconciliation cannot target restored records. Automatic reconciliation is inactive during replay. Startup blocks on journal inspection. Backup work runs on IO. Room and DataStore remain separate stores with durable recovery, not one transaction.

The Backup screen subscribes to Room invalidations and DataStore while visible. The estimated size comes from the actual indented UTF-8 representation rounded up to KiB. Last export is an operational DataStore key updated after external stream close only. The retained snapshot and journal are in noBackupFilesDir. The existing debug widget remains independent.

## M5.3 compatibility checks
The Room snapshot transaction checks combined record count and a lower bound on text bytes before loading rows. A bounded encoding remains decisive. Both external paths use portableBytes and the v1 decoder with a common captured clock. Private safety staging and replay retain their clock exception. An unrepresentable safety copy aborts before replacement. See [backup capacity policy](BACKUP.md). No schema, dependency or session protocol change.

## M6.1 single-activity widget
The main manifest registers one non-exported ActivityWidgetReceiver and the exported WidgetConfigurationActivity. Provider metadata requests reconfiguration and no periodic updates. Glance moved from debug to implementation without a version change. Its WorkManager dependency retains the approved WAKE_LOCK and RECEIVE_BOOT_COMPLETED permissions. Network-state and foreground-service declarations are removed. No application scheduler or separate process.

The configuration result starts cancelled. Check the positive ID against the provider in this package. Reuse active Home ordering, pins and statistics. Generate initial RemoteViews before committing. Under the current recovery session gate recheck ownership, the selected snapshot and prior binding. Write only activity_uuid to Glance preferences per instance, publish and return success. A synchronous publish failure attempts to restore the previous selection. Android host publication and preference writes cannot be atomic. Retry configuration after an interruption. Removal clears that instance.

A bounded startup wait precedes resolution. A short-lived shared frame per Glance session reads the binding and queries one activity and its recorded-date aggregates on IO through the current session mutex. Shared calculateStats retains recorded dates, elapsed-day rules and Monday weeks. Missing and archived rows keep the UUID. Inactive or failed recovery yields a notice without private details. The launcher can retain a previous frame until it receives an update. Configuration, host update and resize can render fresh data. No permanent database observers. Mutation refresh, rollover, quick logging, feedback and Details links belong to M6.2.
