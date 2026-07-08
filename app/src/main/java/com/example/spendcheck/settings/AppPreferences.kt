package com.example.spendcheck.settings

import android.content.Context
import android.content.SharedPreferences

/** The three theme choices exposed on the Settings screen. */
enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

/**
 * AppPreferences wraps a plain Android SharedPreferences file for the handful of tiny,
 * simple settings this app needs: the chosen theme, and whether the one-time SMS backfill
 * scan has already run. This is intentionally simpler than DataStore (which would be
 * overkill for two small values) and requires no extra dependency.
 */
class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("spendcheck_prefs", Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)!!)
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value.name).apply()

    var hasRunInitialBackfill: Boolean
        get() = prefs.getBoolean(KEY_BACKFILL_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_BACKFILL_DONE, value).apply()

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_BACKFILL_DONE = "backfill_done"
    }
}
