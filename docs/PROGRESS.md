# Progress
Updated 2027-01-02.
- Approved: name/tagline, product decisions, architecture in principle, visual identity and boards A/B/C.
- Owner reports Android Studio installed, USB debugging enabled, generated Compose project built and Hello Android launched on Nothing Phone.
- M0 complete. Independent debug build and unit test passed. Owner confirmed the template launched on a physical phone.
- M1 complete and accepted on 2026-12-21. M2 complete and accepted on 2026-12-24. M3 complete and accepted on 2026-12-31. M4 accepted 2027-01-02. TD-001 resolved. M4 pushed at dad6927. M5.1 accepted (67/67). M5.2 accepted (11/11 walkthrough). M5.3 integration complete. M5 merged at d1fc195. M6.1 accepted. M6.2 initial physical review 41/44 passed, zero failed and three pending. M6.3 and M7 not started.
- Open decisions include the final app icon, public licence and future dependency versions. Production widget work remains in M6.

## 2026-12-20 — M0 verification
- Only docs/PROGRESS.md edited. Git main was clean at existing checkpoint 40f4003. README, AGENTS.md, all five docs and three readable PNG boards are tracked.
- Java CLI 21.0.10, Gradle 9.6.0, AGP 9.5.3, Kotlin/Compose plugin catalog 2.2.10, Compose BOM 2026.02.01, Activity Compose 1.13.1. Android min 26, compile/target 37.
- `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest` succeeded in 40s after granting Gradle cache access. Debug APK verified. One template unit test passed, none skipped or failed. No instrumented tests or additional device checks run.
- Gradle packaged libandroidx.graphics.path.so unstripped. Before storing personal data, address template automatic backup settings. No M1 blocker. Await separate M1 request.

## 2026-12-21 — M1.1 and M1.2
- On feature/m1-design-system, updated MainActivity, theme and app label. Added Dashboard, ActivityCard, PixelIcon, SampleActivities, Doto variable font and SIL OFL 1.1 licence. No dependency changes.
- Six samples, temporary grid/list selection, four Compose previews. Layouts reflow at large font scales. Sort, quick log and New Activity are inactive. Navigation, empty state and Glance remain outside this pass.
- `.\gradlew.bat :app:assembleDebug` passed. APK contains the font and licence. `.\gradlew.bat :app:testDebugUnitTest` passed (one template arithmetic test, no UI coverage).
- Previews compiled but not visually inspected. No instrumented or device checks run. Await owner review on Nothing Phone for both layouts, themes, scrolling, type scaling, TalkBack and system bar clearance. M1 remains open. No commit or push.

## 2026-12-21 — M1.3
- MainActivity and LastApp provide temporary tab and appearance state, a Calendar placeholder and shared safe insets. Home keeps its lazy grid/list, adds an empty state and uses stable icon keys. Added the shared renderer, 117 MIT Pixelarticons paths and licence alongside the six existing activity sprites. See DESIGN_SYSTEM.md.
- Debug Settings offers sample sizes 0, 1, 6 (default), 20 and 50. Release source excludes the selector and stress datasets. No new dependencies or persistence.
- `.\gradlew.bat :app:assembleDebug` passed. Verified the icon licence in the APK. `.\gradlew.bat :app:testDebugUnitTest` passed all five tests including theme mapping, contrast, datasets and icon registry/path parsing. `:app:compileDebugAndroidTestKotlin` and `:app:compileReleaseKotlin` passed.
- DashboardDeviceTest compiled only. No device or instrumented run for M1.3. Check system theme changes, forced themes, bar contrast, tab switching, empty state, long names, font scaling, TalkBack and scrolling to New Activity in both layouts. Await owner approval before M1.4.

## 2026-12-21 — M1.4
- Added debug-only Glance AppWidget 1.2.0 via the version catalog, debug manifest, DemoWidget, launcher metadata, day/night resources, local drawables and DemoStatsTest. See ARCHITECTURE.md for the experiment and M6 recommendations. Dashboard unchanged.
- `.\gradlew.bat :app:assembleDebug` succeeded in 1m 4s. Existing native library stripping warning persisted. Checked packaged manifest and APK resources. `.\gradlew.bat :app:testDebugUnitTest` passed all 7 tests, including 2 for simulated stats.
- No launcher or instrumented run. On Nothing Phone verify picker discovery, both sizes and themes, Doto, tap routing, simulated refresh, two independent instances, process restart and removal/re-add. Await explicit device approval before M1 closure. No M2 work.

## 2026-12-21 — M1.4 final refinement
- Owner placed the original demo on Nothing Phone and approved the overall direction and Doto. Feedback concerned the footprint, darker surface and spacing. Compared both screenshots and sampled the PNG. Updated debug DemoWidget, provider XML, dark tokens, plus vector, DemoStatsTest and design/architecture notes.
- Requests 2×2 initially with 4×1 and 4×2 alternatives and a narrow one-row fallback. Both resize axes enabled. No dashboard, dependency or simulation state changes.
- `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest` passed in 26s. Nine tests passed including two layout checks. Packaged debug manifest retains DemoReceiver and no internet or network-state permission.
- Refined build not run on device. Verify actual resize stops, both themes, label fit, independent counters, quick-log refresh and body taps. Launcher constraints and production content sizing remain M6 concerns. M1 stays open pending owner approval.

## 2026-12-21 — M1 final acceptance
- The owner previously approved M1.1–M1.3 visually. On the Nothing Phone, all tested dimensions of the refined widget resized correctly and the #1B1B1B dark surface matched the surrounding Nothing widgets. The owner approved the widget appearance and implementation and accepted M1. No further visual changes requested.
- The owner did not enumerate individual sizes or report separate results for each interaction or lifecycle case. See ARCHITECTURE.md for M6 checks. No instrumented tests ran during closure.
- `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest --rerun-tasks` passed in 21s. All 43 tasks executed. Nine JVM tests passed with no failures, errors or skips. Gradle packaged libandroidx.graphics.path.so unstripped as before.
- Closure updated only PROGRESS.md, DESIGN_SYSTEM.md and ARCHITECTURE.md. Reviewed tracked changes and untracked files on feature/m1-design-system. No unrelated changes, apparent credentials or out-of-scope functionality found. No commit, merge or push.

## 2026-12-21 — M2.1–M2.3
- On feature/m2-database, added Room 2.8.4 with KSP 2.3.9, schema v1, manual container, repository, lifecycle-aware dashboard and creation sheet. Added categorised icon and palette selection. Sample controls removed. No seeding, dashboard logging, editing UI or widget changes.
- Updated the manifest and both generations of backup rules. AAPT2 inspection of the debug APK and merged manifest confirmed backup disabled, exclusion rules packaged and no INTERNET or ACCESS_NETWORK_STATE permission. Vendor transfers were not tested.
- `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:compileReleaseKotlin` succeeded. 13 JVM tests passed. The exported schema also passed a host SQLite check for reopen, repeated dates, rename, archive, cascade and orphan rejection.
- `.\gradlew.bat :app:connectedDebugAndroidTest` passed all six tests on the approved Android 17 device. Isolated Room tests covered reactive changes, database reopen, archive/restore, rename and foreign keys. Compose tests covered blank-name feedback, creation, selected icon/colour, interval, never-logged display, disabled quick-log and fixture scrolling. The test runner left LAST. uninstalled. Future device tests should use a dedicated test install to avoid removing local data or widget placement.
- Manual review remains for both themes, keyboard and rotation, rapid taps, cancellation, save errors and full process restart. No manual approval claimed. M2 remains open.

## 2026-12-21 — M2.4–M2.5
- Owner reported creation, customisation and dashboard each passed 5/5 on Nothing Phone. Cancel and light/dark appearance passed. Details and logging were deferred. The previously inaccessible interval was not a confirmed persistence defect.
- Added long-press and icon management in grid/list, shared prefilled editor, Settings archive and restore, and confirmed deletion. No changes to the approved debug widget. Audited schema v1 against the documented model. No pin/manual-order requirement found and no migration needed. See ARCHITECTURE.md for isolation and schema decisions.
- Debug build, 13 JVM tests, release Kotlin compilation and release manifest processing passed. AAPT2 and merged manifest checks confirmed automatic backup disabled and neither network permission. The exported schema passed a separate SQLite check for indexes, archive, repeat dates and cascading deletion.
- Verified separate app and runner IDs before installation. All eight isolated instrumentation tests passed on the approved phone via adb shell am instrument. Coverage includes both layouts, long names and scrolling, empty states, edit prefill and removal of interval, cancellation and confirmed deletion, UUID and timestamp stability, history and cascade. The separate restart check read the saved 13-day interval in a fresh process and displayed it in Edit after unlocking the phone.
- Removed only the two temporary test packages with approval. Confirmed com.pulkit.last remained installed. No normal app installation, data reset, commit, merge or push. Manual verification of the updated normal app, including full restart, remains pending.

## 2026-12-24 — M2 final acceptance
- The owner completed the physical-device review of Part 2, reported that the implementation works well and accepted M2 overall. No additional individual manual test results were reported.
- `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:compileReleaseKotlin --rerun-tasks` passed in 44s. All 52 tasks executed. All 13 JVM tests passed with no errors, failures or skips. No device commands ran during closure.
- Room schema v1 and the separate com.pulkit.last.isolated instrumentation target remain unchanged. See ARCHITECTURE.md for test isolation and backup exclusions.
- Reconsider pinning and manual ordering in M5. Unsaved activity drafts may be lost after process death. OEM-specific automatic device transfer remains unverified. Production widgets remain scheduled for M6.

## 2026-12-24 — M3 Part 1
- Added transactional quick logging, exact-ID Undo, grouped daily Room queries, calendar statistics and date refresh. Dashboard buttons retain their size and position and now use the red accent. The latest completed result replaces the previous snackbar. No schema, dependency, backup, widget or management workflow changes.
- Gradle tasks `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:compileReleaseKotlin`, `:app:processReleaseMainManifest`, `:app:assembleIsolated` and `:app:assembleIsolatedAndroidTest` passed. 19 JVM tests passed. Debug APK and merged debug/release manifests retain backup exclusions and neither network permission.
- Verified isolated package identities. All 16 device tests passed via adb instrumentation, including rapid writes, exact deletion, error and stale actions, both layouts, a four-digit counter and archive/restore. Separate write and read instrumentation processes verified log persistence. Removed only the two temporary packages with approval and confirmed the normal installation remained present.
- Date boundaries and zone changes were tested with deterministic inputs. Live overnight rollover, changing the phone clock or zone, screen reader use and owner acceptance remain unverified. No Part 2 work, commit, merge or push.

## 2026-12-24 - M3 Part 2
- Owner accepted Part 1 functionality on Nothing Phone. Quick logging 6/6, Undo 4/4, persistence 3/3 and UX 4/5. Only requested change was the button colour.
- Added adaptive monochrome dashboard plus, long-press and menu custom logging, date/time and note validation, reactive history, edit and confirmed single-entry deletion. Existing Undo and statistics are shared. No schema, dependency or debug widget changes.
- Gradle :app:assembleDebug :app:testDebugUnitTest :app:compileReleaseKotlin :app:assembleIsolated :app:assembleIsolatedAndroidTest :app:processReleaseMainManifest passed. All 21 JVM tests passed after fixing missing offset validation during repeated hours.
- Verified isolated APK and runner target before installation. All 20 isolated tests passed including gesture separation, theme and layout pixel checks, history, duplicate submission, deletion, archive/restore and statistics. Separate write/read processes recovered the custom date and note. Removed both temporary packages with approval and confirmed com.pulkit.last remained installed.
- Debug APK and merged debug/release manifests retain backup exclusions and no network permissions. Device transfer enforcement by OEMs remains unverified.
- Pending owner review of both themes, picker ergonomics, custom Undo, note edits, deletion and restart. DST cases were tested with fixed dates. Live travel and screen reader checks remain open. No M4 work or Git checkpoint.

## 2026-12-31 - M3 history refinement
- Owner reported 23/23 device acceptance checks passed and approved monochrome logging. Functionality accepted, earlier history appearance rejected.
- Replaced flat rows with recorded-date groups, sticky headers, adaptive sheet, local clock display, expandable notes, overflow actions and entry details. Preserved editing, confirmed UUID deletion and Room v1.
- Gradle :app:assembleDebug :app:testDebugUnitTest :app:compileReleaseKotlin :app:assembleIsolated :app:assembleIsolatedAndroidTest :app:processReleaseMainManifest succeeded. All 24 JVM tests passed. Debug APK and both merged manifests retain disabled backup and no network permissions. Database exclusions remain packaged. Verified isolated application and runner identities.
- After an initial screen lock interrupted a snackbar test, the full isolated suite passed 22/22, including both new history cases (large name, 102 entries, 140% font scale, theme switch, sheet expansion, sticky dates, same-minute actions and notes). Removed only the two approved temporary packages and verified the normal installation remained present.
- Physical review still needed for sheet spacing and drag behaviour, motion, insets, contrast and readability in both themes. M3 remains open. No M4 work or Git checkpoint.

## 2026-12-31 - M3 final interaction refinement
- Owner approved history visuals. Aesthetics 5/5, interactions 3/5, final checks 5/5 (13/15). Reported list versus sheet motion, sticky header inconsistency, date flicker and time input issues.
- Reproduced a list swipe moving the header from 1504 to 306 px on a 12-entry history. Disabled sheet-wide gestures and added a tap/drag handle. Kept existing date groups and sticky headers. Isolated Material date modes and added a monochrome keyboard-only time dialog following Android clock settings.
- Gradle :app:assembleDebug :app:testDebugUnitTest :app:compileReleaseKotlin :app:assembleIsolated :app:assembleIsolatedAndroidTest :app:processReleaseMainManifest passed. 26 JVM and 26 isolated tests passed including boundary swipes, sticky dates, handle resizing, picker cancellation, repeated date switches, manual leap day, invalid input and both time modes. Checked debug APK and merged manifests for backup rules and absence of network permissions. Verified isolated runner target. Removed both approved temporary packages and confirmed the normal app remained installed.
- Pending physical review of calendar flicker with and without keyboard, sticky header smoothness, handle comfort, actual system clock preference changes, keyboard clearance and focus colours. M3 remains open. No M4 work or Git checkpoint.

## 2026-12-31 - M3 time picker Design B
- Owner confirmed date picker, device clock detection, AM/PM, timestamp accuracy and logging. History handle expansion and collapse remain inconsistent on hardware. Deferred to M7 per owner decision. History code unchanged.
- Updated TimeDialog and QuickLogDeviceTest for the unified Doto module, leading zero on blur, monochrome focus and Confirm. No changes to persistence, date picker or logging.
- Gradle :app:assembleDebug :app:testDebugUnitTest :app:compileReleaseKotlin and isolated APK builds passed. 26 JVM and 26 isolated phone tests passed, including leading-zero editing and conversion at 140% font scale. Removed only the approved test packages and confirmed normal LAST. remains installed.
- Pending owner review of typography, spacing, keyboard clearance and small-width readability. M3 remains open.

## 2026-12-31 - M3 accepted and complete
- Delivered one-tap and historical logging, optional notes, exact UUID Undo, editing and confirmed single-entry deletion. Reactive statistics derive elapsed days, weekly and monthly counts, totals and average intervals from recorded dates.
- Approved history groups entries in daily containers with sticky dates, expandable notes and contextual actions. The date picker retains calendar and manual entry. The unified keyboard-only time picker follows Android clock settings.
- Owner passed all 7 final criteria on the Nothing Phone, approving Doto readability, module appearance, focus underline, AM/PM integration, spacing and Confirm, natural editing, and both themes and clock formats.
- TD-001 remains open for M7. Ordinary history scrolling and sticky headings work. Handle-controlled expansion and collapse are inconsistent on the phone. No fix attempted during closure.
- Final Gradle rerun passed :app:assembleDebug, :app:testDebugUnitTest (26/26) and :app:compileReleaseKotlin. Latest isolated device run passed 26/26 before closure. Room v1, backup exclusions and offline permissions verified. No normal phone installation or data operations during closure.
- Next milestone is M4 Calendar and details. Implementation has not started.

## 2026-12-31 - M4.1 calendar implemented, pending review
- Verified M3 merge fb06b97 on main, origin/main and remote before branching to feature/m4-calendar. Baseline 26 JVM tests passed.
- Added monthly navigation and indicators, UUID filters with optional archives, individual daily timeline and selected-date logging. Shared M3 edit, details, confirmed deletion and Undo. No schema, dependency, picker or widget changes.
- Gradle :app:assembleDebug :app:testDebugUnitTest :app:compileReleaseKotlin and isolated APK builds passed. 30 JVM tests (26 existing, 4 new) and 31 isolated device tests (26 existing, 5 new) passed. Checked leap-day navigation, swipe clamping, tab state, filters, archived edit/delete, hidden insertion and Undo, original dates and empty states.
- Verified isolated target, debug APK and merged debug/release manifests. No network permissions. Automatic backup disabled with database exclusions. Removed only the two approved temporary packages and confirmed the normal app remained installed.
- Owner review pending for layout, themes, large fonts, landscape, scrolling, accessibility and live rollover. TD-001 remains deferred to M7. No M4.2 or M4.3 work and no commit.

## 2026-12-31 - M4.1 Calendar Add Log placement
- Owner passed all 28 original Calendar checks. Implemented Design F1 in CalendarScreen and LastApp. One centred floating pill stays above navigation while the list scrolls. Snackbars appear above it. Future dates hide the action.
- Gradle :app:assembleDebug :app:testDebugUnitTest :app:compileReleaseKotlin and isolated APK builds passed. 30 JVM and 32 isolated device tests passed. CalendarDeviceTest covers fixed position across a theme change and 40 entries, last-row clearance, empty dates, future visibility, filtered logging, date prefill and Undo. Removed both approved temporary packages and verified the normal app remained installed.
- F1 awaits visual feedback. TD-001 deferred to M7. M4.2 and M4.3 pending.

## 2026-12-31 - Home New Activity Option B
- Owner accepted Calendar F1 (8/8). Extracted FloatingPillLayout with filled Calendar Add Log and outlined Home New Activity. Grid, list and empty state use the same single creation action. Padding allows the last card to scroll clear of the pill and snackbar.
- Post-F1 baseline 30 JVM and 32 isolated tests. Final :app:assembleDebug, :app:testDebugUnitTest and :app:compileReleaseKotlin passed. 30 JVM and 33 isolated device tests passed including new long-dashboard quick log, Undo and creation sheet coverage. Calendar F1 regression passed.
- Room v1, offline permissions and backup exclusions unchanged. Removed both approved isolated packages and verified normal app remained installed. Home visual acceptance pending. M4.2 and M4.3 pending. TD-001 deferred to M7.

## 2027-01-02 - M4.2 Activity Details and full-screen history
- Owner accepted M4.1 (50/50). Preflight feature/m4-calendar and live remote matched db93bb3. Working tree clean. Baseline 30 JVM and 33 isolated tests.
- Navigation Compose 2.9.7 added for UUID destinations. Home card tap opens reactive Details. Icon, long press and nested plus retain their own actions. Details shares activity management, date calculations, custom and quick logging and Undo. Full history and three-date preview share lazy rows and entry actions. TD-001 remains deferred to M7.
- Gradle :app:assembleDebug :app:testDebugUnitTest :app:compileReleaseKotlin and both isolated APK builds passed. 32/32 JVM tests and 36/36 isolated phone tests passed after unlocking the phone. New coverage includes distinct-date preview, interval wording and counts, both card layouts, nested actions, custom and quick logging, Undo, reactive metadata and archive changes, missing IDs, full history scrolling, note editing and exact deletion.
- Room v1 and exported schema unchanged. Debug APK and debug/release manifests checked for offline permissions and backup exclusions. Only the two approved temporary packages removed. Normal installation confirmed present.
- Pending physical acceptance of visual hierarchy, themes, large type, long names, scroll restoration and live date rollover. M4.3 has not started. No commit, merge or push.

## 2027-01-02 - M4.2 consolidated refinement
- Owner reported 36/37 earlier checks passed. Before production edits the five-date device fixture showed the newest three dates and excluded the older two. No leak reproduced. All selected entries previously rendered expanded and the separate management sheet showed all dates.
- Recent groups now start collapsed, expand independently by recorded date and discard obsolete keys. Full history remains expanded with sticky headers. Management History and View All use one UUID destination with Back to origin. Removed the history sheet, drag handle and controller selection. TD-001 replacement implemented, awaiting physical acceptance.
- Both dashboard layouts use circular quick-log buttons. Grid names use a single ellipsized line and retain full accessible names. List wrapping remains unchanged.
- Baseline 32 JVM and 36 isolated. Final 33 JVM and 40 isolated tests passed. Gradle :app:assembleDebug :app:testDebugUnitTest :app:compileReleaseKotlin and isolated APK builds passed. Room v1, offline permissions, backup exclusions and whitespace verified.
- Replaced longHistorySupportsExpansionAndStickyDates with longFullHistorySupportsStickyDates and mediumHistoryListDoesNotResizeSheet with directHistoryKeepsFixedHeaderAndReturnsHome. Updated short-history picker cancellation and log management assertions for full-screen Back. New tests cover date replacement, collapsed groups, archive return, full list boundaries and long names.
- Pending owner confirmation of these four refinements, especially large-font grid alignment and retirement of all old history routes. M4.3 has not started. No commit, merge or push.

## 2027-01-02 - M4.3 complete and M4 accepted
- M4.1 owner checks passed 50/50 (28 Calendar, 8 filled Add Log, 14 outlined New Activity). M4.2 passed 36/37 initially and 23/23 refinement checks. Owner accepted all four refinements.
- The original take(3) grouped selection did not reproduce a fourth-date leak. Expanded entries and the separate complete management history contributed to the reported experience. Recent dates now start collapsed. TD-001 resolved 2027-01-02 through physically accepted full-screen replacement. No old sheet consumers remain.
- Audited Home, Calendar, Details, History and archived management. Added one isolated test for Calendar creation of a log, Home and Details consistency, same-day quick logging and exact Undo back to Calendar. No production changes during M4.3.
- Baseline 33 JVM and 40 isolated. Gradle :app:assembleDebug :app:testDebugUnitTest :app:compileReleaseKotlin and isolated builds passed. Three setup timeouts while the phone was locked. Complete unlocked rerun passed 41/41 isolated tests plus 33/33 JVM, 74 total. Removed only approved temporary packages and confirmed normal installation.
- Room v1 unchanged. No M4.3 dependencies. Verified offline merged manifests, packaged database exclusions and Git whitespace. No targeted physical retest needed.
- Manual checkpoint pending on feature/m4-calendar after db93bb3. No commit, merge or push. M5 Settings, Preferences and Backup is next and not started.

## Session log template
Date / milestone / changed files / commands and observed results / device checks / unresolved issues / next action / checkpoint (if approved).

## M5.1 � Settings and activity organisation
- Verified remote M4 commit 5c9c346 and main merge dad6927 before creating feature/m5-settings from clean main.
- Grouped Settings and About, typed DataStore preferences, shared theme and layout, seven Home sorts, pins, handle and arrow reordering, archived slot preservation, haptic gating and local licence texts. Backup & restore is labelled Coming next. No M5.2 or M5.3 work.
- Baseline 33 JVM and 41 device tests. One baseline Details test hit intermittent Compose SnapshotStateObserver thread access and passed on individual retry. Locked phone interrupted early focused checks. Final unlocked suite passed in one run.
- Gradle :app:assembleDebug :app:testDebugUnitTest :app:compileReleaseKotlin :app:assembleIsolated :app:assembleIsolatedAndroidTest passed. 38 JVM and 46 isolated tests passed (84 total, five new in each suite). Separate restart write/read instrumentation also passed with theme, layout, haptics, manual sorting, pin and order checks. These two phases are not counted again.
- Room schema v1 and backup rules unchanged. Debug APK excludes network and vibration permissions and retains disabled automatic backup. Removed both temporary packages with approval and confirmed com.pulkit.last remains installed. No normal application data touched.
- Awaiting physical checks of theme previews and system following, large type, tactile feedback, reorder across longer lists, archived positions, restart and About. DataStore and Room recovery for backup replacement remains M5.2. TD-001 remains resolved.

## M5.2 - Complete backup and recovery
- Verified clean feature/m5-settings and matching local and remote M5.1 commit 231df56. Owner confirmed 67/67 physical checks.
- Added Data Management, SAF export/import, version 1 validation, preview, whole-state replacement and one private previous copy. See [format and recovery protocol](BACKUP.md). Automatic backup stays disabled. Exported files are unencrypted. Room v1, dependencies, offline permissions, exclusions and widget unchanged.
- Baseline 38 JVM and 46 isolated. Two QuickLog setup timeouts while locked passed on retry. First expanded run had two Compose setup failures in gridManagement and emptyAndSingleActivity. Both passed individually and in the complete rerun. Cause unconfirmed.
- Final Gradle :app:assembleDebug :app:testDebugUnitTest :app:compileReleaseKotlin :app:assembleIsolated :app:assembleIsolatedAndroidTest passed. 43 JVM plus 51 isolated tests passed (94 total). Added five in each suite. Separate restart write/read and real isolated process stops after Room replacement and after commit passed. Fresh processes recovered old and committed new data respectively. No normal app data accessed. Removed only the approved temporary pair and verified com.pulkit.last remains installed.
- Pending physical review on disposable data only. Check Android file providers and cancellation, unencrypted export, preview and empty warnings, preferences and history after replacement, previous-copy reversal, export and confirmed deletion. Check large text and both themes. Provider outages, catastrophic media loss and OEM transfer behaviour remain limitations. M5.3 and M6 not started. TD-001 remains resolved.

## M5.3 - Final integration audit
- Owner confirmed M5.1 physical acceptance 67/67 and M5.2 walkthrough 11/11. All five synthetic fixtures behaved as expected and restored counts and values matched. No additional checklist results inferred.
- Found a clock-policy mismatch. Live and retained exports previously bypassed future-time validation. Both now validate and decode their exact bytes at a common time before writing. Room checks counts and a text-size lower bound before loading all rows. The final 8 MiB formatted UTF-8 and 40,000 combined limits are inclusive and independent. No truncation. Oversized current data blocks replacement before PREPARED, preserving the old copy. See BACKUP.md.
- Baseline 43 JVM and 51 isolated. Added one JVM combined-count test and three phone tests for byte boundaries, clock policy and safety preflight. Final 44/44 JVM and 54/54 isolated passed. Debug, release Kotlin, isolated builds and release manifest checks passed. Recovery fault matrix passed including interrupted rollback. Both real process stops recovered correctly. No physical power-loss claim.
- First separate restart read exposed an isolated test assumption of a single activity after the acceptance walkthrough. Room contained four additional synthetic activities. Updated the fixture and exact expected order to include all active and archived IDs. The original read retry and both fresh write/read phases passed. Both full phone runs passed. Focused Grid, empty dashboard and Details reruns passed. No recurrence of historical Compose setup or thread issues. The earlier snapshot-observer failure remains unexplained.
- No changes to accepted layouts, ordinary logging, schema v1, dependencies, offline permissions or backup exclusions. No normal app records accessed. TD-001 remains resolved. No new physical walkthrough required for unchanged flows. Clock rollback and over-capacity refusal were verified with synthetic inputs only. JSON remains unencrypted. Provider durability, OEM transfer and media failure limitations remain.
- M5 integration complete. Manual Git checkpoint pending. M6 and M7 not started.
- With owner approval, removed both isolated packages and the five named synthetic documents and their empty folder. Verified the folder was absent and the normal package remained installed.

## M6.1 - Accepted
- Verified remote and local M5 implementation aa330f3 and main merge d1fc195. Started feature/m6-widget from clean main. Baseline 44 JVM and 54 isolated phone tests passed.
- Replaced the debug simulation with one Glance 1.2.0 provider per variant. Added mandatory activity configuration, native reconfiguration metadata, instance-specific UUID preferences, shared real statistics, recovery-aware resolution, system appearance and four responsive layouts. No widget logging or automatic write/date refresh. TD-001 remains resolved.
- Gradle assembleDebug, testDebugUnitTest, compileReleaseKotlin, processReleaseMainManifest, assembleIsolated and assembleIsolatedAndroidTest passed. Final 46 JVM and 61 isolated phone tests passed (107 total). Ported the four demo tests to real presentation and layout coverage, added two picker JVM tests and seven phone tests. Extended the restore regression to check exclusion, stale session safety, missing UUID and reconnection. Two Settings waits timed out in an earlier short run. Both passed in the two complete final runs without weakened assertions. Cause unconfirmed.
- Separate write/read instrumentation invocations passed for binding persistence and application restart. Synthetic IDs exercised independent selection, rollback and removal. RemoteViews inflated at all four sizes under both resource themes. Verified provider registration, package isolation, Room v1, backup exclusions and offline permissions. No normal installation or personal launcher changes.
- Original Nothing Launcher review plan for LAST. Test. Check cancel and empty setup, pinned order, duplicate and distinct targets, reconfiguration and removal, body and inactive plus, long names, large counters, resize stops, system theme changes with opposite app override, restart and reboot, missing and archived targets after a host update. Native configuration support and refresh timing depend on host.

## M6.2 - Implemented, awaiting physical acceptance
- Preflight confirmed clean feature/m6-widget, local HEAD, tracking ref and live origin branch at 99fb304f15ce32ff062a4b3caa5cdbc88b1669c6 with aa330f3 and d1fc195 in its ancestry. Owner confirmed 11/11 M6.1 practical checks including layouts, system appearance, reconfiguration, restart, reboot and unavailable states. No individual results inferred for the longer checklist.
- Enabled real quick logs and per-instance feedback, validated UUID Details navigation, targeted post-commit refresh, global restore revalidation and a single inexact local rollover alarm. See ARCHITECTURE.md and BACKUP.md for timing, identity and recovery limits. No dependency or permission additions. TD-001 remains resolved.
- Baseline 46 JVM (rerun) and 61 previously passing phone tests. Final assembleDebug, testDebugUnitTest, compileReleaseKotlin, processReleaseMainManifest, assembleIsolated and assembleIsolatedAndroidTest passed. 50 JVM and 68 isolated phone tests passed (118 total). Two complete phone runs passed. Added four JVM and seven phone tests and strengthened existing checks. Separate instrumentation write/read verified UUID-only M6.1 binding compatibility after process recreation. Android returned zero installed isolated widget IDs before and after the in-place upgrade. No actual placed binding was available to compare.
- Automated checks cover identity, concurrent writes, repository notifications, feedback expiry, local date scheduling, route handling, recovery and translated RemoteViews with clickable plus and tick in both themes and all layouts. Corrected new test issues during development (JUnit return type, Glance click wrapper and incomplete fixture order). No recurring Settings timeout or snapshot-observer failure. Backup tests now use separate storage and the regular restart test preserves prior preferences.
- Debug, isolated and release manifests retain one widget provider and private log and clock receivers. Room v1, backup rules, offline permissions and portable v1 unchanged. Git whitespace check passed. LAST. Test and its instrumentation runner remain installed. No launcher instances created or removed.
- Physical review on LAST. Test only. Place two instances for one active activity and a third for another. Check one record per tap, repeat taps during tick, initiating tick only, matching refresh, unrelated stability, body links cold and warm and Back. Compare Home, Calendar, Details and History. Exercise app Undo, entry edits, rename, archive, restore, delete and reconfiguration. Check all sizes with opposite app and system themes. Review natural midnight and Monday rollover when practical. Android may delay or skip brief feedback and defer background delivery. No exact timing or launcher-delivery claim. M6.3 and M7 remain pending.

## M6.2 - Widget Back refinement
- Owner reported 41/44 passed, zero failed, three pending or unverified. The original Details route deliberately put Home beneath widget entries. Updated the product decision to return to the external task directly. Reuse the shared Details and History UI in a private widget task. Leave normal dashboard navigation alone.
- Targeted checks on LAST. Test only. First Log Test was added with no logs because Read Fiction already had entries. Tap its widget plus once and verify today, one weekly entry and one total. Vitamin D had one log on 19 Dec 2026. Add a custom log for yesterday and verify one elapsed day and two total, with the weekly count determined by Monday boundaries. Check cold and warm launcher entry, both Back controls, History, modal dismissal, repeated and different targets, then reopen LAST. Test to check normal app state.

- Final verification passed 50 JVM and 71 isolated tests (121 total, previous 118). Debug and isolated APKs, instrumentation APK, release Kotlin and release manifest processing passed. Debug, release and isolated manifests show the private task and unchanged permissions. Git whitespace check passed. No schema or portable backup changes.
- An initial invalid-target test hit a Toast call without a main Looper under Compose instrumentation. Dispatch validation completion to the Android UI thread and recheck the request and session. Both focused checks and the full suite passed afterward.
- The phone test observed a separate task ID, repeated intent delivery during a held recovery gate and return to the same Settings activity after rejecting an invalid target. Compose tests exercised valid synthetic Details roots, History, system and top Back, target changes, repeated visits and saved-state restoration. No placed isolated widgets were reported. Actual launcher return with a valid binding, OEM gesture behaviour and real process death during a visit remain unverified. No widgets placed or removed. M6.3 and M7 remain unstarted.
