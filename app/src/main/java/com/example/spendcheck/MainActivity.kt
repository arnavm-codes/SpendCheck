package com.example.spendcheck

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.spendcheck.data.AppDatabase
import com.example.spendcheck.data.TransactionRepository
import com.example.spendcheck.settings.AppPreferences
import com.example.spendcheck.settings.ThemeMode
import com.example.spendcheck.sms.SmsBackfillScanner
import com.example.spendcheck.ui.nav.SpendCheckNavGraph
import com.example.spendcheck.ui.screens.LoadingScreen
import com.example.spendcheck.ui.screens.PermissionRationaleDialog
import com.example.spendcheck.ui.screens.SplashScreen
import com.example.spendcheck.ui.theme.SpendCheckTheme
import com.example.spendcheck.ui.viewmodel.TransactionViewModel
import com.example.spendcheck.ui.viewmodel.TransactionViewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * MainActivity is the app's single entry point (this app has only one Activity - all
 * "screens" are Composable functions navigated between via Navigation Compose, not
 * separate Activities).
 *
 * Its jobs, in order, on every launch:
 *   1. Show a splash screen ("Initialising SpendCheck") while lightweight startup work
 *      (opening the Room database) happens off the main thread.
 *   2. On first launch only: show a rationale dialog explaining why SMS permissions are
 *      needed, request RECEIVE_SMS + READ_SMS via the modern Activity Result API, and if
 *      granted, run the one-time SMS backfill scan (only ever runs once - see
 *      AppPreferences.hasRunInitialBackfill).
 *   3. Display the app's UI (list/add-edit/charts/settings) via the nav graph.
 *
 * On every subsequent launch, permissions are already granted and the backfill flag is
 * already set, so the permission/backfill steps are skipped entirely and the app just
 * shows the splash screen briefly, then the UI.
 */
class MainActivity : ComponentActivity() {

    // Manual dependency wiring (no DI framework): build the database, repository, and
    // preferences once here, then hand them down to whatever needs them.
    private val database by lazy { AppDatabase.getInstance(applicationContext) }
    private val repository by lazy { TransactionRepository(database.transactionDao()) }
    private val preferences by lazy { AppPreferences(applicationContext) }

    // Registers the system SMS-permission prompt. The result callback fires once the user
    // taps Allow/Deny on that system dialog.
    private lateinit var permissionResultState: (Boolean) -> Unit

    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.all { it }
        permissionResultState(granted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var themeMode by remember { mutableStateOf(preferences.themeMode) }
            val useDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // enableEdgeToEdge() alone only reacts to the system theme - since this app lets
            // the user override the theme independently of the system setting, we also need
            // to explicitly set the status/nav bar icon color to match whichever theme is
            // actually active, otherwise light-theme users get white-on-white icons.
            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDarkTheme
                controller.isAppearanceLightNavigationBars = !useDarkTheme
            }

            SpendCheckTheme(darkTheme = useDarkTheme) {
                // Shown on every launch while the app does its (currently very fast, but
                // potentially slower on old devices) startup work - namely opening the Room
                // database - off the main thread. This is separate from the one-time SMS
                // backfill LoadingScreen below, which only ever appears on first launch.
                var isInitializing by remember { mutableStateOf(true) }
                LaunchedEffect(Unit) {
                    withContext(Dispatchers.IO) { database.transactionDao() }
                    isInitializing = false
                }

                if (isInitializing) {
                    SplashScreen()
                } else {
                    val viewModel: TransactionViewModel = viewModel(
                        factory = TransactionViewModelFactory(repository)
                    )

                    var showRationale by remember { mutableStateOf(!hasSmsPermissions() && !preferences.hasRunInitialBackfill) }
                    // True only while the one-time SMS backfill scan is actually running, so we
                    // can block the UI behind LoadingScreen for that (normally sub-second, but
                    // can take longer on a device with a large SMS inbox) instead of showing an
                    // empty transaction list that then jumps once the scan finishes.
                    var isBackfilling by remember { mutableStateOf(false) }
                    val coroutineScope = rememberCoroutineScopeCompat()

                    // Wire the permission-request callback so it can be triggered from Compose.
                    LaunchedEffect(Unit) {
                        permissionResultState = { granted ->
                            if (granted) {
                                coroutineScope.launch {
                                    isBackfilling = true
                                    try {
                                        SmsBackfillScanner.scanAndImport(applicationContext, repository, installTimeMillis())
                                    } finally {
                                        preferences.hasRunInitialBackfill = true
                                        isBackfilling = false
                                    }
                                }
                            } else {
                                // Even if denied, don't ask again automatically - mark backfill
                                // as "handled" so we don't nag the user every launch. They can
                                // still use the app fully via manual entry.
                                preferences.hasRunInitialBackfill = true
                            }
                        }

                        // If permissions were already granted in a previous session but the
                        // backfill somehow never ran, run it now.
                        if (hasSmsPermissions() && !preferences.hasRunInitialBackfill) {
                            isBackfilling = true
                            try {
                                SmsBackfillScanner.scanAndImport(applicationContext, repository, installTimeMillis())
                            } finally {
                                preferences.hasRunInitialBackfill = true
                                isBackfilling = false
                            }
                        }
                    }

                    if (showRationale) {
                        PermissionRationaleDialog(
                            onConfirm = {
                                showRationale = false
                                requestPermissionsLauncher.launch(
                                    arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
                                )
                            },
                            onDismiss = {
                                showRationale = false
                                preferences.hasRunInitialBackfill = true
                            }
                        )
                    }

                    if (isBackfilling) {
                        LoadingScreen()
                    } else {
                        SpendCheckNavGraph(
                            viewModel = viewModel,
                            preferences = preferences,
                            onThemeChanged = { newMode -> themeMode = newMode }
                        )
                    }
                }
            }
        }
    }

    private fun hasSmsPermissions(): Boolean {
        val receive = ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS)
        val read = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS)
        return receive == PackageManager.PERMISSION_GRANTED && read == PackageManager.PERMISSION_GRANTED
    }

    /**
     * The lower bound for SMS backfill: the start of the calendar month in which the app
     * was installed (not the exact install day), so a user who installs mid-month still
     * gets that whole month's transactions imported.
     */
    @Suppress("DEPRECATION")
    private fun installTimeMillis(): Long {
        val firstInstallTime = packageManager.getPackageInfo(packageName, 0).firstInstallTime
        return java.time.Instant.ofEpochMilli(firstInstallTime)
            .atZone(java.time.ZoneId.systemDefault())
            .toLocalDate()
            .withDayOfMonth(1)
            .atStartOfDay(java.time.ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }
}

/**
 * Small helper so we can launch a coroutine tied to the Activity's lifecycle from inside
 * a Composable without pulling in an extra dependency - equivalent to
 * androidx.lifecycle.lifecycleScope, exposed as a rememberable CoroutineScope.
 */
@Composable
private fun rememberCoroutineScopeCompat() = androidx.compose.runtime.rememberCoroutineScope()
