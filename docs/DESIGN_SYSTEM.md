# Design system
Approved industrial + modular Nothing-inspired identity. LAST. branding, tagline Life, remembered. Reference boards in design/mockups: A dashboard, B list/calendar/details/create, C widgets. They are not pixel-perfect requirements; inconsistent colors, labels and sample statistics are illustrative only.

## Tokens
Light: background #F5F5F5, surface #FFFFFF, text #111111, secondary #666666, border #E0E0E0, accent #D71921. Dark: #000000, #141414, #F5F5F5, #A0A0A0, #292929, #FF343B respectively. Activity palette red #E5484D, green #46A758, blue #3E8BDE, purple #8E6CD1, orange #E89532, yellow #D4B83F, pink #D66A9B, gray #909090. Use accents sparingly; don't rely on color alone. Disable dynamic color to preserve identity. Check contrast.
Doto for headings/counters; readable system sans for body. Bundle licensed font with attribution after verifying licence; no proprietary Nothing assets. Consistent original/licensed pixel icons. 16dp screen padding, 12dp spacing, 24dp cards, 16dp buttons, >=48dp touch targets, 150–250ms purposeful animations. Respect font scaling, system insets, accessibility labels and reduced animation settings.

## Screens
Home: date, ACTIVITY. heading, grid/list toggle, count/sort, cards, New Activity action, minimal Home/Calendar/Settings bar. Grid default. Card icon/name, color marker, large counter, weekly count and distinct plus. Today and Never logged states. List uses same state.
Calendar: HISTORY., month arrows, filter chips, seven-column grid, dots, selected date logs, Add Entry. Details: back/menu, heading, elapsed counter, last date, week/month stats, average interval, optional interval progress, history, Log Now. Create/edit: bottom sheet with name, icon/color selectors, optional interval and save. Settings: grouped rows. Empty/error states consistent.
Widget: start with single-activity horizontal card inspired by board C; test size, contrast, tap targets and typography on Nothing launcher. Use system font fallback if custom dot-matrix rendering is impractical. No fake live weather or OS branding.
