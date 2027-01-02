# Design system
Approved industrial + modular Nothing-inspired identity. LAST. branding, tagline Life, remembered. Reference boards in design/mockups: A dashboard, B list/calendar/details/create, C widgets. They are not pixel-perfect requirements; inconsistent colors, labels and sample statistics are illustrative only.

## Tokens
Light: background #F5F5F5, surface #FFFFFF, text #111111, secondary #666666, border #E0E0E0, accent #D71921. Dark: #000000, #141414, #F5F5F5, #A0A0A0, #292929, #FF343B respectively. Activity palette red #E5484D, green #46A758, blue #3E8BDE, purple #8E6CD1, orange #E89532, yellow #D4B83F, pink #D66A9B, gray #909090. Use accents sparingly; don't rely on color alone. Disable dynamic color to preserve identity. Check contrast.
Doto for headings/counters; readable system sans for body. Bundle licensed font with attribution after verifying licence; no proprietary Nothing assets. Consistent original/licensed pixel icons. 16dp screen padding, 12dp spacing, 24dp cards, 16dp buttons, >=48dp touch targets, 150–250ms purposeful animations. Respect font scaling, system insets, accessibility labels and reduced animation settings.

## Screens
Home: date, ACTIVITY. heading, grid/list toggle, count/sort, cards, New Activity action, minimal Home/Calendar/Settings bar. Grid default. Card icon/name, color marker, large counter, weekly count and distinct plus. Today and Never logged states. List uses same state.
Calendar: CALENDAR., month arrows, filter panel, seven-column grid, daily timeline, Add Log. Details: back/menu, heading, elapsed counter, last date, week/month stats, average interval, optional interval progress, history, Log Now. Create/edit: bottom sheet with name, icon/color selectors, optional interval and save. Settings: grouped rows. Empty/error states consistent.
Widget: start with single-activity horizontal card inspired by board C; test size, contrast, tap targets and typography on Nothing launcher. Use system font fallback if custom dot-matrix rendering is impractical. No fake live weather or OS branding.

## M2 activity management
In grid and list, long-press a card or tap its pixel icon to open management. The icon has a named button action and the card offers a Manage activity accessibility action. Leave the rest of the card's short tap for future details. The grid and list plus uses a 38 dp onSurface tile inside the original 48 dp target. Dark mode pairs #F5F5F5 with a #141414 glyph. Light mode pairs #111111 with white. Preserve red accents elsewhere and retain activity colours. Apply this monochrome treatment to M6 production widgets while leaving the debug simulation unchanged.

Tap once to log now. Long-press the plus or select Log activity from management for a sheet with date, device-format time, zone, Today, Yesterday and optional multiline note. History opens a scrollable list with entry editing and confirmed deletion. Reuse this list in M4. The confirmation snackbar offers Undo above the navigation bar.

Edit reuses the creation sheet, opening the chosen icon category and prefilling the name, colour and interval. Clear the interval to remove it. Settings → Archived Activities lists archived rows with Edit, Restore and Delete via Manage. An empty list explains how to restore. Delete always names the activity, warns that history will be lost and requires Delete permanently. Cancel leaves the activity unchanged.

## M1.3 appearance and navigation
Home, Calendar and Settings share a bottom bar and safe drawing insets. A red dot and selected tab semantics identify the current page. Settings uses System default, Light or Dark for the whole app, including system bar icon brightness. System default follows Compose system dark mode. DataStore retains the selection across restarts.

## Activity icons
Use `IconRegistry.categories` for the 123 activity choices across 12 groups. Keep the lowercase string keys stable across label, group and artwork changes. Store only the key in future activity records. Unknown keys render as `circle`. Grid, list and plus are reserved controls outside the activity catalogue. Use `PixelGlyph(key)` for all icons, with the accessible name on the adjacent text or parent control.

The six original activity sprites remain in Essentials. The other 117 icons are local 24×24 SVG path data in `ui/components/PixelPaths.kt`, converted from the svg directory of [Pixelarticons 1.8.1](https://www.npmjs.com/package/pixelarticons/v/1.8.1). Copyright 2019 Gerrit Halfmann, MIT. Keep the full notice in `app/src/main/assets/Pixelarticons-LICENSE.txt`. Compose parses the selected path locally and tints it with the current content colour. No network or icon dependency is needed.

## M1.4 responsive widget — approved
The owner approved the Doto counter but found the first Nothing Phone prototype oversized and slightly dark. The supplied PNG sampled #141414 on LAST. and #1B1B1B on the adjacent weather, timer and photo surfaces. Use #1B1B1B for the debug widget dark surface and #FFFFFF for light, independently of the app theme. Tint the shower activity blue instead of adding a dot. The circular 38 dp action sits inside a 48 dp target.

Compact (default, about 2×2) stacks the name, counter/action row and demo frequency. Slim (about 4×1) uses a single horizontal row with frequency under the name. Expanded (about 4×2) separates weekly frequency with a single-line THIS WEEK label. The narrow one-row fallback retains the name, elapsed days and plus. All prototype layouts retain DEMO.

The owner confirmed that all tested dimensions resized correctly on the Nothing Phone and that #1B1B1B matched the surrounding widgets. Preserve this visual baseline for M6. Actual cell sizes depend on the launcher.

## M3 history refinement (visual design approved)
The full-screen history header uses the activity colour only on its pixel icon, a two-line Doto name, a 48 dp Back button and HISTORY. opposite the total. Show 01 LOG or plural LOGS with at least two digits. The daily heading is an opaque sticky surface with a fixed-width, font-scaled inverted weekday badge, DD MMM YYYY and individual count. A shared monochrome tile has rounded outer corners and inset dividers. Use sans-serif times and secondary notes. Show more appears only after three lines overflow. Use monochrome options and reserve red for destructive actions.


The calendar retains its manual pencil toggle.

## M3 time picker - Design B (approved)
SET TIME uses sans-serif and a monochrome pixel clock. One subtly elevated rounded module contains the Doto hour, colon and minute with centred muted HOUR and MINUTE labels. A short foreground underline marks focus. Show two digits initially and pad a single digit on blur so typing and cursor movement remain natural.

Follow Android's clock preference. In 12-hour mode use an inverted selected AM/PM segment, stacked vertically beside the numbers or horizontally below when width or font scale requires it. In 24-hour mode centre the numbers without period controls. Keep the keyboard-only interaction, text Cancel and filled monochrome Confirm. No separate clock preference.

## M4.1 Calendar
Use a Doto CALENDAR. heading, pixel filter control, rounded month surface, monochrome arrows, summary and Today shortcut. The Monday-first grid crossfades on horizontal swipes. Empty edge cells stay blank. A filled date marks selection and a thin ring marks today. Show up to three activity dots and compact overflow (+N, or + above nine extra). Date semantics include the full activity count. A single lazy vertical list contains the month and timeline. Use sans-serif times, activity markers on a thin line, rounded modules, coloured pixel icons, optional notes and overflow menus. Design F1 places one fixed Add Log pill at bottom centre, 16 dp above navigation. Use a pixel plus, medium sans-serif label, 20 dp horizontal padding, at least 48 dp height and 2 dp elevation. Use onSurface for the pill and surface for its contents. Place snackbars above it and reserve measured space for both at the end of the timeline. Show on today and historical dates even when filters hide entries. Disable when no activities are eligible and hide on future dates. Filter and activity selection use scrollable sheets.

M4.2 uses a compact back and management bar, centred activity-coloured pixel icon, name, large Doto elapsed counter and exact last local date and time. Never logged uses dashes, today uses 00. Show weekly, monthly, average interval and total modules in two columns with adaptive Doto figures. Only overdue interval text uses red. A fixed 56 dp monochrome plus at bottom right supports quick and custom logging with Undo above it. Hide it for archived activities.

Recent history includes every entry on the latest three recorded dates. View All History opens an independent full-screen list with activity identity, total count, sticky dates and shared note and entry actions. TD-001 resolved on 2027-01-02 through accepted full-screen history navigation.

## M4.1 floating actions
FloatingPillLayout places both actions 16 dp above the bottom tabs inside the existing safe area. It measures the pill and snackbar together for scrollable bottom clearance. Use a 48 dp minimum height, 20 dp horizontal padding, medium sans-serif label, pixel plus and 2 dp elevation.

Home uses Option B for New Activity, an opaque surface with onSurface text and icon and a neutral 1 dp outline. This is the single creation action in grid, list and empty states. Calendar retains the approved F1 filled Add Log treatment for its primary action.

## M4.2 refinement
Recent History uses up to three rounded date headers. Keep the weekday badge, date, daily count and rotating chevron together. The whole header toggles its own group with spoken expansion state. All start collapsed. Full history remains expanded and sticky, reached by View All History or management History.

Home uses 38 dp monochrome circular plus surfaces inside 48 dp targets in grid and list. Keep the Details action at 56 dp. Grid names occupy remaining header width on one line with trailing ellipsis. Preserve full accessible names and list wrapping. Keep aligned counters and footer actions without fixed card heights.

## M5.1 Settings
SETTINGS. uses stacked rounded sections with pixel glyphs, dividers and full-row targets. Appearance opens miniature theme and layout choices. Activity organisation offers sort and REORDER. Preferences has an inline haptics switch. Data management shows Archived Activities with a count and Backup & restore. About LAST. opens the wordmark, tagline, attribution, version, source and local licences.

Home keeps both layouts, circular plus controls and the outlined pill. A monochrome pin overlays the icon corner. Reorder uses pinned and other sections with 48dp handles, outlined drop target and up/down controls. Drop changes the draft only. The calendar pill, pickers, history and widget retain their M4 appearance.

## M5.2 Data Management
BACKUP. uses �Your history belongs to you.� and grouped Local Data, Backup & Restore and Recovery modules. Doto counters show active and archived activities, individual logs and estimated KiB. Export uses a filled monochrome pill, import an outlined pill. The scrollable preview keeps Cancel and Export current data first separate from the red Restore backup confirmation. Recovery progress is indeterminate. Retry is the only recovery error action. The privacy text covers destination choice, lack of encryption and loss of private copies on uninstall or device loss.

## M5.3 audit
Retain the accepted Backup screen. Capacity or clock errors use the existing feedback dialog. Counts remain visible when size exceeds the supported limit. A failed safety snapshot explains why replacement was stopped. Keep unencrypted export and local recovery disclosures visible.

## M6.1 production widget
Keep the M1 rounded white and #1B1B1B surfaces. The picker follows app appearance, while the module preview and widget use system appearance. Use the registry pixel mask with contrast-adjusted activity tint and a locally measured Doto mask bounded to 384 by 128 pixels. Use two digits minimum, a dash pair for never and an accessible elapsed label. M6.1 used a disabled plus until interaction support arrived.

Glance responsive thresholds in dp are compact 110 by 96 (default target 2 by 2), slim 230 by 48, expanded 230 by 96 and minimal 110 by 48. Compact stacks identity, counter and last date. Slim fits these horizontally. Expanded adds weekly frequency. Minimal prioritises name and elapsed state. Launcher cells, truncation, host padding and live theme updates need physical review. Older hosts may need a fresh render for tints.

## M6.2 widget controls
Preserve all four accepted sizes, Doto masks, registry tint and system-driven surfaces. Use a 38 dp monochrome circle in the same 48 dp area. Invert ink and surface for both the plus and the tick. Only the initiating circle changes after commit. The tick still offers Log again. Target 1.7 seconds from commit with actual display time dependent on the launcher. No body touch triggers a log. An uncertain failure uses a short generic message with no activity details.

## M6.2 Back behaviour after physical review
Keep the same Details and History visuals. A widget visit ends directly from Details via the system gesture or top back control. Full History returns to Details first. Dismiss a modal before its underlying screen. In-app Details continues to return to the dashboard.

## M6.3 interaction audit
Keep the accepted responsive layouts and system appearance. Body and plus have distinct click targets. Only the initiating instance shows the temporary checkmark after persistence. It remains tappable. Unavailable states have no logging control. Host scheduling can shorten or prolong visible feedback. The independent Details visit keeps normal modal and History Back behaviour.
