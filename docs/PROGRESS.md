# Progress
Updated 2026-12-21.
- Approved: name/tagline, product decisions, architecture in principle, visual identity and boards A/B/C.
- Owner reports Android Studio installed, USB debugging enabled, generated Compose project built and Hello Android launched on Nothing Phone.
- M0 complete. Independent debug build and unit test passed. Owner confirmed the template launched on a physical phone.
- M1 complete and accepted by the owner on 2026-12-21. M2 persistence is ready to start on request. M2–M7 have not started.
- Open decisions include the final app icon, public licence and future dependency versions. Review the proposed schema and automatic backup settings before storing personal data. Production widget work remains in M6.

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

## Session log template
Date / milestone / changed files / commands and observed results / device checks / unresolved issues / next action / checkpoint (if approved).
