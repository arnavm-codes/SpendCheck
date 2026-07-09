package com.example.spendcheck.ui.theme

import androidx.compose.ui.graphics.Color

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

// Semantic colors for transactions - used everywhere money in/out needs to be color coded.
// Kept separate from Material's primary/secondary colors since they carry fixed meaning
// (green = credit, red = debit) regardless of the light/dark theme or dynamic color palette.
val CreditGreenLight = Color(0xFF1B8A3E)
val CreditGreenDark = Color(0xFF7DDA9A)

val DebitRedLight = Color(0xFFB3261E)
val DebitRedDark = Color(0xFFFFB4AB)

// Fixed-order categorical palette for the category breakdown donut chart (ChartsScreen).
// Order matters for colorblind-safety - it must stay stable regardless of which categories
// are present (a hue is assigned by its slot, never reassigned when the series count
// changes), and slots must not be reordered or a 9th category should fold into "Other"
// rather than generating a new hue.
val CategoryBlueLight = Color(0xFF2A78D6)
val CategoryBlueDark = Color(0xFF3987E5)
val CategoryAquaLight = Color(0xFF1BAF7A)
val CategoryAquaDark = Color(0xFF199E70)
val CategoryYellowLight = Color(0xFFEDA100)
val CategoryYellowDark = Color(0xFFC98500)
val CategoryGreenLight = Color(0xFF008300)
val CategoryGreenDark = Color(0xFF008300)
val CategoryVioletLight = Color(0xFF4A3AA7)
val CategoryVioletDark = Color(0xFF9085E9)
val CategoryRedLight = Color(0xFFE34948)
val CategoryRedDark = Color(0xFFE66767)
val CategoryMagentaLight = Color(0xFFE87BA4)
val CategoryMagentaDark = Color(0xFFD55181)
val CategoryOtherLight = Color(0xFF898781)
val CategoryOtherDark = Color(0xFF898781)

// Brand palette: a deep indigo/navy dark theme with a warm orange accent. Per product
// decision, the orange accent (below) is fixed across both themes; only the neutral
// background/surface tones swap between the indigo dark theme and a plain white light
// theme - see SpendCheckTheme's color schemes.
val IndigoBackgroundDark = Color(0xFF0A1022)
val IndigoSurfaceVariantDark = Color(0xFF141C36)

val AccentOrange = Color(0xFFF2790A)
val AccentOrangeGradientStart = Color(0xFFF5A623)
val AccentOrangeGradientEnd = Color(0xFFD35200)

// Fixed-order palette for the small colored circle behind each transaction's icon in the
// list (TransactionRow). Deliberately theme-independent (unlike CategoryColors, which
// adapts per theme for donut-chart contrast) - these sit inside a solid filled circle with
// a white glyph on top, so contrast doesn't depend on the surrounding surface color, and
// staying fixed keeps a given transaction's badge color from jumping when the user
// switches theme. Assigned to a row by hashing (see transactionBadgeColor), not by
// category, so it's purely a visual "avatar color" rather than a category legend.
val BadgeBlue = Color(0xFF3A55D9)
val BadgeIndigo = Color(0xFF6C5CE7)
val BadgePurple = Color(0xFF8E44AD)
val BadgeGreen = Color(0xFF2FAE63)
val BadgeCoral = Color(0xFFE8555F)
val BadgeTeal = Color(0xFF17A2B8)

// The "Net" overview stat card (ChartsScreen) uses a fixed blue accent rather than the
// green/red earning/expense colors - its sign is already conveyed by the +/- in the value
// text, so the card color stays a neutral, theme-independent "brand blue" like the badge
// palette above.
val NetBlue = Color(0xFF2F8CF5)
