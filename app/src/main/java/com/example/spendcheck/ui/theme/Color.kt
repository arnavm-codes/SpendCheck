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
