# Product specification — V1.0
LAST. / Life, remembered. Android-first, personal, fully offline, free. Target 7–14 days, not a guarantee. No onboarding, accounts, backend, streaks or productivity scores.

## Home
Default two-column grid, switchable compact list. Home and Settings share the persistent layout choice. Each card shows name, pixel icon, activity color, elapsed calendar days and current-week log count. Tap card for details; plus logs now, with snackbar Undo targeting that exact log. Multiple logs per day allowed. Long press plus opens date/time and optional note entry; provide a discoverable alternative in details. Creation order is the default. Pinned activities precede others in both layouts. Empty state offers creation.

## Activity management
Create/edit name (only required field, nonblank), icon, color, optional positive integer preferred interval in days. Rename preserves history. Archive hides from dashboard but preserves history; restore in Settings. Permanent deletion requires confirmation and removes associated logs. Details shows last occurrence, week/month counts, average interval, optional interval status, history, log now and add/edit/delete historical entry. Confirm log deletion. No future entries. Optional notes never block quick logging.

## Calendar
Monthly navigation, Monday-first, All or multiple selected activity filters; one colored dot per distinct activity per date, max three plus overflow count. Selecting date lists all matching logs including repeated entries, times and notes. Add historical entry from selected date; future dates cannot be logged. Archived activities remain available in history. Weekly/monthly counts count entries, not distinct dates.

## Settings and data
Light/dark/system, grid/list, sort, haptics, archived activities, JSON export/import, About. Use system file picker. Validate entire backup before confirmation; replace all records and persistent preferences with interruption recovery, no merge. Invalid or unsupported backup leaves data untouched. Explain replacement and recommend exporting current data first. Include preferences, pins and manual order. Exclude widget instance IDs and derived statistics. No automatic cloud backup.

## Widget
M6.1 replaces the M1 demo. Select one active UUID per instance in Home order. Confirm to bind or go back to cancel. An empty collection offers Open LAST. A supported launcher can reopen configuration with the previous active choice selected. An unbound, missing or archived target offers configuration without silently choosing a replacement. Multiple widgets can share a target. M6.2 enables the separate body and plus targets.

Single activity, multiple independently configured instances; name, elapsed days, week count and plus. Tap body opens details, plus logs without opening app. Refresh after writes and on best-effort date changes. Missing/archived activity displays reconfiguration guidance. Prototype typography early. No guarantee of exact Nothing styling or midnight refresh.

## Deferred
Multi-activity/weekly widgets, reminders, CSV, advanced customization. No cloud, AI features, social or subscriptions.

## M4 Calendar and details decisions
Calendar opens on the local day. Arrows and grid swipes preserve the day where possible and clamp to month end. Today resumes following the local date. Browse future dates without adding logs. Filters default to all active activities. Include archived makes archived rows eligible for inspection and log management. Uncheck All for none, select multiple activities or reset. Dots count distinct activities and the newest-first timeline counts individual occurrences. Add Log offers every active activity and reports successful entries hidden by filters without resetting selection.

M4.2 was accepted on 2027-01-02. Tapping a Home card opens its UUID-based Details screen. The plus and management gestures stay independent. Details shows an icon, large centred Doto counter, exact last occurrence, weekly, monthly, average interval and total statistics, and simple interval text in red only when overdue. No charts. The floating circular plus supports tap for quick log and long press for custom entry. A preferred interval starts on the first log. Before the interval show remaining days, at equality show Due today, and after it show overdue days in red. Archived activities retain history and management without a logging action. Recent history includes every entry on the latest three distinct recorded dates. View All opens dedicated full-screen history using the shared grouped component.

### M4.2 refinement
Recent History starts collapsed for the latest three distinct recorded dates or fewer if unavailable. Multiple groups may open independently, each revealing every entry on that date. History from any management menu and View All History open the same fully expanded screen. Back returns directly to the origin. Home quick-log controls are circular. Only grid names use single-line ellipsis, without changing stored names.

## M5.1 activity organisation
Settings defaults to System, Grid, creation order, feedback enabled and no pins. Select creation order, recently added, recently logged, least recently logged, alphabetical, most frequently logged this week or manual order. Never logged sorts last for recent and first for least recent. Each pin group sorts independently. Management from the icon, card hold or Details pins and unpins active activities.

Reorder Activities shows active rows only. Drag a handle or use the arrows within a group. Reset stages creation order without clearing pins. Back asks before discarding edits. Save activates manual sorting. Other sorts retain the saved sequence. Archive retains positions and pins, deletion removes them and new activities append. About shows the installed version, attribution and an external source link. Backup & restore opens Data Management.

## M5.2 backup and restoration
Export current data or the previous local copy through the Android document picker. The preview displays the source, backup timestamp, validation status, record counts and included preferences. A valid empty backup explicitly warns of removal. Cancel leaves live data unchanged. Exporting current data first never authorises replacement. Restore backup requires an explicit destructive tap. Retain one previous snapshot privately after success. Reversing a restore uses the same validation and confirmation and swaps the safety copy. Deleting it requires confirmation and leaves current records intact. No automatic uploads or encryption.

## M5.3 portable backup limits
External backups must pass the same v1 validation as import, including the clock check. Both 8 MiB of formatted UTF-8 and 40,000 total records are upper bounds. A complete safety copy is required before replacement. Never silently omit data. Exported JSON is unencrypted and the user chooses the provider.

## Widget interactions (M6.2)
Each valid delivered plus action records one current local occurrence, including repeat taps on the same day. Only its initiating instance briefly acknowledges the commit. A failure can show a short message. Check History before retrying an uncertain result. Manage accidental entries in existing history. Widget taps do not add notes, custom dates, Undo controls or independent vibration.

Body taps open the bound active UUID after recovery. Repeated links do not stack duplicates. The launcher widget opens Details as the root of a separate visit. System Back and the Details back control end that visit and return to the prior external task, normally the launcher. Full History returns to Details first, and modal dismissal takes precedence. Switching widget targets opens the latest validated target without stacking previous visits. An invalid link closes with feedback. Normal Dashboard entry still returns to Dashboard. Missing or archived tiles retain configuration access without logging. Restoration revalidates all instances against their original UUIDs. The system controls launcher timing and can defer updates.

## Widget reliability decisions (M6.3)
A widget opens an independent Details visit. History returns to Details and closing that visit returns control to Android, normally to the launcher. Ordinary dashboard navigation remains independent. Reconfiguring back to the same activity still creates a new binding. A stale choice must not overwrite it. An obsolete tap must not clear a newer binding's feedback. Each valid delivered action can add a distinct log, including during feedback. Android does not supply a reliable unique physical tap ID.
