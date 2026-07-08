package com.example.spendcheck.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

// Exposes whether dark theme is ACTIVE (after resolving the user's Light/Dark/System
// choice) to anywhere in the Compose tree, so TransactionColors below can pick the right
// green/red shade without every screen needing to pass darkTheme around manually.
private val LocalIsDarkTheme = compositionLocalOf { false }

/**
 * Semantic colors that don't come from Material's color scheme - specifically the
 * green/red used to color-code credit vs debit transactions everywhere in the app.
 * Exposed as a small object (rather than hardcoding hex values in every screen) so the
 * exact shade can be tuned once, here, for both light and dark mode.
 */
object TransactionColors {
    val credit: Color
        @Composable get() = if (LocalIsDarkTheme.current) CreditGreenDark else CreditGreenLight

    val debit: Color
        @Composable get() = if (LocalIsDarkTheme.current) DebitRedDark else DebitRedLight
}

/**
 * App-wide theme wrapper. [darkTheme] defaults to following the system setting, but the
 * Settings screen can pass an explicit true/false to force Light or Dark regardless of
 * the system setting (see ThemeMode in AppPreferences).
 */
@Composable
fun SpendCheckTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color (Material You) is available on Android 12+.
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
