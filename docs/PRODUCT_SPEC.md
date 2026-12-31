# Product specification — V1.0
LAST. / Life, remembered. Android-first, personal, fully offline, free. Target 7–14 days, not a guarantee. No onboarding, accounts, backend, streaks or productivity scores.

## Home
Default two-column grid, switchable compact list; persist layout and sorting. Each card shows name, pixel icon, activity color, elapsed calendar days and current-week log count. Tap card for details; plus logs now, with snackbar Undo targeting that exact log. Multiple logs per day allowed. Long press plus opens date/time and optional note entry; provide a discoverable alternative in details. Sort by name, most recent or longest since; never-logged first in longest-since sort (proposed default). Empty state offers creation.

## Activity management
Create/edit name (only required field, nonblank), icon, color, optional positive integer preferred interval in days. Rename preserves history. Archive hides from dashboard but preserves history; restore in Settings. Permanent deletion requires confirmation and removes associated logs. Details shows last occurrence, week/month counts, average interval, optional interval status, history, log now and add/edit/delete historical entry. Confirm log deletion. No future entries. Optional notes never block quick logging.

## Calendar
Monthly navigation, Monday-first, All or multiple selected activity filters; one colored dot per distinct activity per date, max three plus overflow count. Selecting date lists all matching logs including repeated entries, times and notes. Add historical entry from selected date; future dates cannot be logged. Archived activities remain available in history. Weekly/monthly counts count entries, not distinct dates.

## Settings and data
Light/dark/system, grid/list, sort, haptics, archived activities, JSON export/import, About. Use system file picker. Validate entire backup before confirmation; replace activities/logs atomically, no merge. Invalid or unsupported backup leaves data untouched. Explain replacement and recommend exporting current data first. Preferences and widget bindings remain device-local (proposed V1 default); reconcile widgets after import. No automatic cloud backup.

## Widget
Single activity, multiple independently configured instances; name, elapsed days, week count and plus. Tap body opens details, plus logs without opening app. Refresh after writes and on best-effort date changes. Missing/archived activity displays reconfiguration guidance. Prototype typography early. No guarantee of exact Nothing styling or midnight refresh.

## Deferred
Multi-activity/weekly widgets, reminders, CSV, advanced customization. No cloud, AI features, social or subscriptions.

## M4 Calendar and details decisions
Calendar opens on the local day. Arrows and grid swipes preserve the day where possible and clamp to month end. Today resumes following the local date. Browse future dates without adding logs. Filters default to all active activities. Include archived makes archived rows eligible for inspection and log management. Uncheck All for none, select multiple activities or reset. Dots count distinct activities and the newest-first timeline counts individual occurrences. Add Log offers every active activity and reports successful entries hidden by filters without resetting selection.

M4.2 is pending. Details will show an icon, large centred Doto counter, exact last occurrence, weekly, monthly, average interval and total statistics, and simple interval text in red only when overdue. No charts. The floating circular plus supports tap for quick log and long press for custom entry. Recent history includes every entry on the latest three distinct recorded dates. View All opens dedicated full-screen history using the shared grouped component.
