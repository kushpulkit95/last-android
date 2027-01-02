# Roadmap and acceptance criteria
One milestone per Codex task. Build and relevant tests must pass; owner confirms device checks before milestone closure. No automatic commits or pushes.

- M0 Foundation: inspect template, versions, Git and wrapper; debug build succeeds; owner confirms default app runs; docs present; initial Git checkpoint after approval.
- M1 Design: reusable theme, typography/icons, grid/list dashboard with sample data, empty state and navigation skeleton; light/dark previews and phone check. Prototype Glance layout/refresh feasibility without pretending it is production. No real logging yet.
- M2 Persistence: Room entities/DAOs/repository, manual container, reactive activity CRUD/archive; survives restart; rename preserves logs; deletion confirmed; schema tests. Replace dashboard sample data with real data.
- M3 Logging (complete and accepted, TD-001 resolved in M4): one tap, multiple entries, exact undo, historical entry and notes, edit/delete log, elapsed and weekly/monthly/average statistics; deterministic tests for midnight, Monday, month boundaries, repeated dates, never logged and timezone.
- M4 Calendar/details (accepted and pushed at dad6927): month navigation, filters, dots/overflow, selected day entries, add entry, detail stats/history and optional interval; verify same data across screens.
  - M4.1 Calendar and both floating actions accepted (50/50).
  - M4.2 Collapsed recent dates, unified full-screen history, circular quick logs and aligned grid accepted (36/37 initially, then 23/23 refinement checks).
  - M4.3 Integration complete. 33 JVM and 41 isolated tests passed.
- M5 Settings, Preferences and Backup (complete, merged at d1fc195)
  - M5.1 accepted 67/67 and pushed at 231df56. Grouped Settings, persistent appearance, layout, seven sorts, pinning, manual order, haptics and About.
  - M5.2 accepted (11/11 walkthrough, five fixtures). Data Management, SAF JSON v1, validated replacement, one private safety copy and durable cross-store recovery.
  - M5.3 integration complete. 44 JVM and 54 isolated tests passed. Separate restart and interruption checks passed.
- M6 Widget
  - M6.1 accepted at 99fb304. All 11 practical checks passed, including reboot, native reconfiguration and responsive rendering.
  - M6.2 accepted at 76337f9. Initial 41/44 with no failures, then 44/44 after first log, historical logging and dedicated widget Back checks.
  - M6.3 implemented and verified, awaiting final acceptance. In-place isolated upgrade preserved the placed widget. M7 not started.
- M7 Release (not started): remove demo data, verify accessibility and edge cases, regression build/tests, app icon, licence and attribution, README install instructions, signed APK; preserve signing key securely; GitHub release only with owner approval.

Target 17–32 focused implementation hours is optimistic; prioritize usable core and avoid scope expansion. If widget styling is blocked, ship a simpler functional widget or obtain owner approval to defer.

## TD-001 - Resolved 2027-01-02
The owner accepted the unified full-screen history replacement. The adaptive sheet, handle, resizing logic and presentation state are removed. All management shortcuts and View All History open the same UUID destination with Back to the actual origin.
