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
    primary = AccentOrange,
    onPrimary = Color.White,
    secondary = PurpleGrey80,
    tertiary = Pink80,
    background = IndigoBackgroundDark,
    onBackground = Color.White,
    surface = IndigoBackgroundDark,
    onSurface = Color.White,
    surfaceVariant = IndigoSurfaceVariantDark,
    onSurfaceVariant = Color(0xFFC7CCDB)
)

private val LightColorScheme = lightColorScheme(
    primary = AccentOrange,
    onPrimary = Color.White,
    secondary = PurpleGrey40,
    tertiary = Pink40,
    background = Color.White,
    onBackground = Color(0xFF1A1A1A),
    surface = Color.White,
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFF1F1F4),
    onSurfaceVariant = Color(0xFF49454F)
)

// Exposes whether dark theme is ACTIVE (after resolving the user's Light/Dark/System
// choice) to anywhere in the Compose tree, so TransactionColors below can pick the right
// green/red shade without every screen needing to pass darkTheme around manually.
private val LocalIsDarkTheme = compositionLocalOf { false }

/**
 * Semantic colors that don't come from Material's color scheme - specifically the
 * green/red used to color-code earning vs expense transactions everywhere in the app.
 * Exposed as a small object (rather than hardcoding hex values in every screen) so the
 * exact shade can be tuned once, here, for both light and dark mode.
 */
object TransactionColors {
    val earning: Color
        @Composable get() = if (LocalIsDarkTheme.current) CreditGreenDark else CreditGreenLight

    val expense: Color
        @Composable get() = if (LocalIsDarkTheme.current) DebitRedDark else DebitRedLight
}

/**
 * Fixed-order categorical palette used to color-code transaction categories in the
 * charts screen's donut chart. Always index into [slots] by position (never by hashing
 * a category name) - the order itself is what keeps adjacent slices distinguishable for
 * colorblind users. [other] is reserved for the "everything past the top slots" bucket.
 */
object CategoryColors {
    val slots: List<Color>
        @Composable get() {
            val dark = LocalIsDarkTheme.current
            return listOf(
                if (dark) CategoryBlueDark else CategoryBlueLight,
                if (dark) CategoryAquaDark else CategoryAquaLight,
                if (dark) CategoryYellowDark else CategoryYellowLight,
                if (dark) CategoryGreenDark else CategoryGreenLight,
                if (dark) CategoryVioletDark else CategoryVioletLight,
                if (dark) CategoryRedDark else CategoryRedLight,
                if (dark) CategoryMagentaDark else CategoryMagentaLight
            )
        }

    val other: Color
        @Composable get() = if (LocalIsDarkTheme.current) CategoryOtherDark else CategoryOtherLight
}

/**
 * The fixed, theme-independent "avatar color" palette used behind each transaction row's
 * icon - see [BadgeBlue] etc. for why these don't vary between light/dark like
 * [CategoryColors] does.
 */
object TransactionBadgeColors {
    val palette: List<Color> = listOf(BadgeBlue, BadgeIndigo, BadgePurple, BadgeGreen, BadgeCoral, BadgeTeal)
}

/**
 * App-wide theme wrapper. [darkTheme] defaults to following the system setting, but the
 * Settings screen can pass an explicit true/false to force Light or Dark regardless of
 * the system setting (see ThemeMode in AppPreferences).
 */
@Composable
fun SpendCheckTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color (Material You) is available on Android 12+, but defaults OFF here:
    // the app has its own fixed indigo/orange brand palette (see DarkColorScheme/
    // LightColorScheme above) that a wallpaper-derived Material You palette would override.
    dynamicColor: Boolean = false,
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
