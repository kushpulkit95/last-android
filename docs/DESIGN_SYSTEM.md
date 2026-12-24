# Design system
Approved industrial + modular Nothing-inspired identity. LAST. branding, tagline Life, remembered. Reference boards in design/mockups: A dashboard, B list/calendar/details/create, C widgets. They are not pixel-perfect requirements; inconsistent colors, labels and sample statistics are illustrative only.

## Tokens
Light: background #F5F5F5, surface #FFFFFF, text #111111, secondary #666666, border #E0E0E0, accent #D71921. Dark: #000000, #141414, #F5F5F5, #A0A0A0, #292929, #FF343B respectively. Activity palette red #E5484D, green #46A758, blue #3E8BDE, purple #8E6CD1, orange #E89532, yellow #D4B83F, pink #D66A9B, gray #909090. Use accents sparingly; don't rely on color alone. Disable dynamic color to preserve identity. Check contrast.
Doto for headings/counters; readable system sans for body. Bundle licensed font with attribution after verifying licence; no proprietary Nothing assets. Consistent original/licensed pixel icons. 16dp screen padding, 12dp spacing, 24dp cards, 16dp buttons, >=48dp touch targets, 150–250ms purposeful animations. Respect font scaling, system insets, accessibility labels and reduced animation settings.

## Screens
Home: date, ACTIVITY. heading, grid/list toggle, count/sort, cards, New Activity action, minimal Home/Calendar/Settings bar. Grid default. Card icon/name, color marker, large counter, weekly count and distinct plus. Today and Never logged states. List uses same state.
Calendar: HISTORY., month arrows, filter chips, seven-column grid, dots, selected date logs, Add Entry. Details: back/menu, heading, elapsed counter, last date, week/month stats, average interval, optional interval progress, history, Log Now. Create/edit: bottom sheet with name, icon/color selectors, optional interval and save. Settings: grouped rows. Empty/error states consistent.
Widget: start with single-activity horizontal card inspired by board C; test size, contrast, tap targets and typography on Nothing launcher. Use system font fallback if custom dot-matrix rendering is impractical. No fake live weather or OS branding.

## M2 activity management
In grid and list, long-press a card or tap its pixel icon to open management. The icon has a named button action and the card offers a Manage activity accessibility action. Leave the rest of the card's short tap for future details and the plus disabled until M3.

Edit reuses the creation sheet, opening the chosen icon category and prefilling the name, colour and interval. Clear the interval to remove it. Settings → Archived Activities lists archived rows with Edit, Restore and Delete via Manage. An empty list explains how to restore. Delete always names the activity, warns that history will be lost and requires Delete permanently. Cancel leaves the activity unchanged.

## M1.3 appearance and navigation
Home, Calendar and Settings share a bottom bar and safe drawing insets. A red dot and selected tab semantics identify the current page. Calendar is a placeholder. Settings uses System default, Light or Dark for the whole app, including system bar icon brightness. System default follows Compose system dark mode. The selection survives configuration changes via saved UI state. Durable preferences wait for M5.

## Activity icons
Use `IconRegistry.categories` for the 123 activity choices across 12 groups. Keep the lowercase string keys stable across label, group and artwork changes. Store only the key in future activity records. Unknown keys render as `circle`. Grid, list and plus are reserved controls outside the activity catalogue. Use `PixelGlyph(key)` for all icons, with the accessible name on the adjacent text or parent control.

The six original activity sprites remain in Essentials. The other 117 icons are local 24×24 SVG path data in `ui/components/PixelPaths.kt`, converted from the svg directory of [Pixelarticons 1.8.1](https://www.npmjs.com/package/pixelarticons/v/1.8.1). Copyright 2019 Gerrit Halfmann, MIT. Keep the full notice in `app/src/main/assets/Pixelarticons-LICENSE.txt`. Compose parses the selected path locally and tints it with the current content colour. No network or icon dependency is needed.

## M1.4 responsive widget — approved
The owner approved the Doto counter but found the first Nothing Phone prototype oversized and slightly dark. The supplied PNG sampled #141414 on LAST. and #1B1B1B on the adjacent weather, timer and photo surfaces. Use #1B1B1B for the debug widget dark surface and #FFFFFF for light, independently of the app theme. Tint the shower activity blue instead of adding a dot. The circular 38 dp action sits inside a 48 dp target.

Compact (default, about 2×2) stacks the name, counter/action row and demo frequency. Slim (about 4×1) uses a single horizontal row with frequency under the name. Expanded (about 4×2) separates weekly frequency with a single-line THIS WEEK label. The narrow one-row fallback retains the name, elapsed days and plus. All prototype layouts retain DEMO.

The owner confirmed that all tested dimensions resized correctly on the Nothing Phone and that #1B1B1B matched the surrounding widgets. Preserve this visual baseline for M6. Actual cell sizes depend on the launcher.
