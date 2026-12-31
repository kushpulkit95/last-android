# Roadmap and acceptance criteria
One milestone per Codex task. Build and relevant tests must pass; owner confirms device checks before milestone closure. No automatic commits or pushes.

- M0 Foundation: inspect template, versions, Git and wrapper; debug build succeeds; owner confirms default app runs; docs present; initial Git checkpoint after approval.
- M1 Design: reusable theme, typography/icons, grid/list dashboard with sample data, empty state and navigation skeleton; light/dark previews and phone check. Prototype Glance layout/refresh feasibility without pretending it is production. No real logging yet.
- M2 Persistence: Room entities/DAOs/repository, manual container, reactive activity CRUD/archive; survives restart; rename preserves logs; deletion confirmed; schema tests. Replace dashboard sample data with real data.
- M3 Logging (complete and accepted, TD-001 deferred): one tap, multiple entries, exact undo, historical entry and notes, edit/delete log, elapsed and weekly/monthly/average statistics; deterministic tests for midnight, Monday, month boundaries, repeated dates, never logged and timezone.
- M4 Calendar/details (in progress): month navigation, filters, dots/overflow, selected day entries, add entry, detail stats/history and optional interval; verify same data across screens.
  - M4.1 Calendar and daily timeline implemented, awaiting physical acceptance.
  - M4.2 Activity details and dedicated full-screen history pending.
  - M4.3 Integration, regression and final acceptance pending.
- M5 Settings/backup: persistent theme/layout/sort/haptics, archive management, SAF JSON export/import; valid round trip, invalid file no change, confirmed atomic replacement, restart persistence.
- M6 Widget: independently configured instances, quick log, deep link, shared repository, refresh after changes and date rollover best effort, missing activity state; physical device test including multiple widgets and process restart.
- M7 Release: resolve TD-001, remove demo data, verify accessibility and edge cases, regression build/tests, app icon, licence and attribution, README install instructions, signed APK; preserve signing key securely; GitHub release only with owner approval.

Target 17–32 focused implementation hours is optimistic; prioritize usable core and avoid scope expansion. If widget styling is blocked, ship a simpler functional widget or obtain owner approval to defer.

## TD-001 - Adaptive history sheet (open, deferred to M7)
Ordinary scrolling and sticky headings work. Handle-controlled expansion and collapse remain inconsistent on the Nothing Phone. Revisit during final polish and release, checking different list lengths and font scales while preserving independent scrolling.
