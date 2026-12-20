# Architecture
One Android app module, Kotlin, Compose Material 3, Navigation Compose, lightweight MVVM, Flow/StateFlow, Room, DataStore, Glance, java.time, manual application container. Package com.pulkit.last, proposed minSdk 26; verify generated project before changing anything. Keep existing compatible Gradle/Kotlin/Compose versions. Add dependencies only when needed.

## Data model (implementation defaults)
ActivityEntity: id UUID string primary key, name, iconKey, colorKey, preferredIntervalDays nullable positive Int, createdAt epoch millis, archived Boolean. ActivityLogEntity: id UUID string primary key, activityId foreign key cascade delete, occurredAt epoch millis, recordedDate ISO LocalDate, recordedZoneId, note nullable. Index activityId and recordedDate; consider composite index for queries. No unique constraint on activity/date. Use stable IDs for undo, widget bindings and backups. Room schema export and explicit migrations; never destructive fallback.

## Time semantics
Store occurrence instant and original local calendar date/zone; backdated entries use chosen local date/time and zone. Reject future dates/instants; handle DST safely. Today uses device local date. Elapsed days = calendar-day difference (clamp negative after timezone travel); never logged has no numeric value. Week Monday–Sunday; month calendar month. Counts include every log. Average interval = mean of gaps between sorted distinct recorded dates, unavailable for fewer than two dates. Preferred interval measured from latest recorded date; due at equality, overdue beyond, no status if never logged or interval absent. Inject Clock/zone for deterministic tests. Refresh app on resume/date changes; widget refresh best effort.

## Flow and packages
ui/{home,calendar,activity,settings,components,navigation,theme}; data/{local,repository,preferences,backup}; widget; util. UI observes ViewModel state; ViewModel calls repository; repository owns shared Room writes and queries. Widget uses same repository and requests refresh after mutations. No duplicated persistent counters. DataStore stores theme, layout, sort, haptics and widget configuration as appropriate. Use lifecycle-aware collection and IO dispatch for file operations.

## Backup
Versioned JSON envelope with schemaVersion, exportedAt, activities and logs. Validate required fields, IDs, foreign keys, date/time, enum keys, intervals and supported version before mutation; reject duplicates/orphans. Import in a single Room transaction; rollback on failure. Preserve IDs, refresh widgets. Use SAF streams, no broad storage permission. Export/import activity data only in V1. Explicitly disable automatic cloud backup or configure exclusions for personal data; verify platform behavior. Never log personal data or backup contents.

## Verification
Unit test date/statistics rules and backup validation. Room/instrumented tests for persistence, cascades and atomic restore. Test widgets and lifecycle on physical device. Keep signing secrets outside repository.
