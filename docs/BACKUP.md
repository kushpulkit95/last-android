# LAST. portable backup and recovery

## Recovery protocol decided before implementation

Room and DataStore cannot commit together. One application mutex serialises every ordinary repository write, including preference reconciliation, with snapshot capture and replacement. A UI session has a generation. Invalidate it before replacement, reject obsolete writers even if queued, and rebuild the Home, Calendar, navigation and Undo owners after consistency returns. Block normal startup until journal inspection and any recovery finish. Future widget writers must use the same gate.

1. Validate the exact in-memory candidate again. Under the mutex capture Room activities and logs in one transaction, then preferences reconciled against all IDs. Never wait for a picker while holding the mutex.
2. Check storage headroom. Stage complete old and new JSON in noBackupFilesDir. Sync file contents, replace by same-directory rename and sync the directory. Verify staged files before publishing PREPARED with their checksums. No live store changes until this succeeds.
3. Replace Room in one transaction, children removed by cascade, parents inserted before logs. Replace all six portable settings in one DataStore edit. Read both stores back and compare exactly.
4. Atomically rename PREPARED to COMMITTED and sync the directory. This is the decision point. PREPARED always means restore old. COMMITTED always means finish new, including publishing old as the one retained copy. Never change that copy for an uncommitted operation.
5. Replay is idempotent. Verify both stores, publish and verify the previous copy if committed, remove the marker durably, then remove expendable staging files. Keep evidence and gate the app behind Retry if recovery cannot finish. An interrupted cleanup without a marker has no live work left.
6. Recovery replays verified private snapshots even after clock changes. New imports must pass the future-time rule at confirmation. Catastrophic media loss, broken filesystem durability, unavailable space or loss of app storage cannot be made recoverable by a local journal alone.

## Portable format 1

One UTF-8 JSON object, two-space indentation. Field order is insignificant. Field names and types are exact. Reject unknown, duplicate and missing keys. New versions require explicit support. Both source and canonical output must fit 8 MiB. At most 40,000 combined activities and logs. The bounded stream does not trust provider lengths. The reader only descends through known schema positions.

- format equals com.pulkit.last.backup, version is integer 1, createdAt is the export snapshot epoch millisecond, appVersion is the installed version name.
- activities contains id, name, iconKey, colorKey, preferredIntervalDays (null or positive Int), createdAt (epoch milliseconds) and archived (boolean). Export in creation then ID order.
- logs contains id, activityId, occurredAt (epoch milliseconds), recordedDate (ISO local date), recordedZoneId and note (null or trimmed nonblank string). Export by ID. Dates must match the instant in the recorded zone using installed Android zone rules. Preserve aliases recognised by ZoneId and repeated times, including DST overlaps. Logs before activity creation are valid.
- preferences contains theme (SYSTEM, LIGHT, DARK), layout (GRID, LIST), sort (CREATION_ORDER, RECENTLY_ADDED, RECENTLY_LOGGED, LEAST_RECENTLY_LOGGED, ALPHABETICAL, MOST_FREQUENTLY_LOGGED, MANUAL_ORDER), haptics (boolean), pins and order (arrays of activity IDs). Include archived IDs. Pins are unique and order is a complete permutation. IDs are canonical lowercase UUIDs, unique within each record type. Reject orphan logs, unknown activity icons and colours, and invalid fields.
- Exclude statistics, credentials, device identifiers, drafts, navigation, widgets, internal files, journals, last export metadata and earlier backups. The format is unencrypted and unauthenticated. Structural validation cannot prove who created a file.

Import checks future occurrences against the current clock at preview and confirmation. If the clock moved backwards, correct it or wait before importing. Both current and retained external exports now reject future occurrences. Private preparation and replay preserve stored instants even when the clock is behind. Changed zone rules can invalidate historical dates on a different device.

CreateDocument uses application/json. OpenDocument accepts generic providers and validates contents regardless of MIME type. Only a completed external write and close advances last export. Provider acceptance cannot guarantee remote sync. A failed or interrupted write may leave a partial external file. Inspect and remove it manually. The app does not delete a provider-selected URI because a provider could reference an existing user document. Import preview is in memory only. If lost, select and validate again. A private copy is local only and cannot protect against uninstall or device loss.

## Operational details

The private restore directory uses synced temporary writes and same-directory renames. Before preparation, require free bytes greater than four times the two encoded payloads combined plus 8 MiB. This is a conservative headroom check, not a reservation. Storage can still fill during writes. Stage old and new, verify exact bytes and decoded content, then publish a marker containing the SHA-256 digests of both. An atomic rename changes the marker name from PREPARED to COMMITTED. The directory sync makes the decision durable. After a crash the surviving name determines replay. Missing or inconsistent evidence with an active marker blocks use and offers retry. A digest detects accidental changes but is not authentication. Cleanup of unreferenced files is best effort after durable marker removal.

The retained previous file is separate from the journal. A committed replay can republish it repeatedly without changing the result. A failed preparation, cancelled preview or rollback leaves the existing copy alone. A subsequent restore from that copy validates it into memory before staging and rotating. Export copy writes that snapshot, preserving original metadata. Delete copy requires confirmation and targets only the retained file. No journal or snapshot is put in a widget, log or exported operational field.

## Isolated verification

Use only the verified com.pulkit.last.isolated target and synthetic fixtures. BackupDeviceTest tests capture failure, staging failure, failure after PREPARED, transaction rollback, interruption after Room, failure inside a DataStore edit, pre-commit readback failure, publication failure, cleanup failure and interrupted rollback. Replay twice checks idempotence. BackupUiTest uses an isolated-only private FileProvider with synthetic picker results. It changes the source after validation, verifies confirmation uses the original preview and checks stale session rejection.

For process verification, the instrumentation-only durableReplay test uses a separate isolated Room file and private test directory. Start it with the boundary argument Prepared or Committed. When the matching waiting signal appears, force-stop only the isolated package and invoke the same test in a fresh process with readPrepared or readCommitted. The former stops after Room replacement before preferences, the latter after durable commit before copy publication. Both phases exercised real process loss and the recovery engine. They do not simulate power loss, physical storage failure or OEM transfer behaviour.

## M5.3 compatibility audit

The limits are simultaneous ceilings, not a guarantee that 40,000 records will fit. Check 40,000 combined activities and logs, including archived data. Measure 8,388,608 bytes inclusive, counting UTF-8, escaping, indentation, metadata and preferences. Both the input document and the indented representation must fit. An empty dataset remains valid. No partial export or truncation is allowed.

Before loading all rows, Room checks counts and the combined byte length of names and notes in the snapshot transaction. This lower bound avoids loading clearly oversized data. The bounded writer checks actual encoded bytes. Both external export paths run the exact bytes back through the importer and compare the decoded snapshot before opening the output stream. This also closes the previous clock-check gap. Last export advances only on successful external delivery. Compatibility assumes unchanged zone rules, a clock at or after the last occurrence, intact provider bytes and sufficient storage. An export blocked after document creation may leave an empty provider file.

Restoration never evicts data to fit a limit. If a complete existing snapshot cannot fit, validate or round-trip, stop before PREPARED and leave both stores and the retained copy untouched. Recovery of prepared operations uses the same verified v1 representation and ignores the current clock. Do not tighten replay limits for outstanding journals in future versions. The storage headroom check is separate from the document limits.

Tests isolate the combined count rule at 39,999, 40,000 and 40,001. The phone tested actual indented UTF-8 with multiline Unicode notes at 8,388,607, 8,388,608 and 8,388,609 bytes, an oversized current dataset, retained copy preservation and clock rollback. Both real process-stop checks were repeated successfully. These checks do not simulate physical power loss.

## Widget boundary (M6.1)
Glance bindings are private per-installation state outside Room and portable preferences. Neither export nor restore transfers launcher IDs or rewrites widget selections. After replacement the next render resolves the same UUID against the current session. Missing rows offer configuration. Restoring that UUID can reconnect it. An existing host image may remain until refreshed.

## M6.2 action validity across replacement
The shared session mutex guards widget actions and restore. Before a restore can reach PREPARED, publish a fresh random widgetEpoch in the private no-backup journal directory. Keep it through cleanup, rollback and committed replay. Actions rendered with a previous epoch cannot write to the restored session even when an activity UUID survives. The epoch can change on an aborted preparation. The previous activity data remains authoritative in that case.

Refresh the installed set at invalidation and after restore or recovery, including reversal from the private copy. A cached tile may outlive its validity. Action checks consult the current session and never rely on that image. Refresh errors cannot reverse a transaction or cause log replay. Portable JSON v1 excludes instance IDs, binding generations, feedback and epoch. Test restores use a separate Room database, preference store and journal directory.

## Widget recovery verification (M6.3)
Widget bindings stay device-local and outside portable JSON v1. Revalidate against the recovered database and invalidate old action epochs. Separate isolated process terminations after Room replacement under PREPARED and after COMMITTED before publication recovered the old and new snapshots respectively. The harness staged the replacement epoch in a test journal and checked binding retention, stale action rejection and idempotent replay. These tests do not simulate sudden power loss. Portable JSON is unencrypted and provider durability is outside the app's control.
