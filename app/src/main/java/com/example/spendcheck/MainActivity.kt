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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.spendcheck.data.AppDatabase
import com.example.spendcheck.data.TransactionRepository
import com.example.spendcheck.settings.AppPreferences
import com.example.spendcheck.settings.ThemeMode
import com.example.spendcheck.sms.SmsBackfillScanner
import com.example.spendcheck.ui.nav.SpendCheckNavGraph
import com.example.spendcheck.ui.screens.PermissionRationaleDialog
import com.example.spendcheck.ui.theme.SpendCheckTheme
import com.example.spendcheck.ui.viewmodel.TransactionViewModel
import com.example.spendcheck.ui.viewmodel.TransactionViewModelFactory
import kotlinx.coroutines.launch

/**
 * MainActivity is the app's single entry point (this app has only one Activity - all
 * "screens" are Composable functions navigated between via Navigation Compose, not
 * separate Activities).
 *
 * Its jobs, in order, on first launch:
 *   1. Show a rationale dialog explaining why SMS permissions are needed.
 *   2. Request RECEIVE_SMS + READ_SMS via the modern Activity Result API.
 *   3. If granted, run the one-time SMS backfill scan (only ever runs once - see
 *      AppPreferences.hasRunInitialBackfill).
 *   4. Display the app's UI (list/add-edit/charts/settings) via the nav graph.
 *
 * On every subsequent launch, permissions are already granted and the backfill flag is
 * already set, so steps 1-3 are skipped entirely and the app just shows the UI.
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

            SpendCheckTheme(darkTheme = useDarkTheme) {
                val viewModel: TransactionViewModel = viewModel(
                    factory = TransactionViewModelFactory(repository)
                )

                var showRationale by remember { mutableStateOf(!hasSmsPermissions() && !preferences.hasRunInitialBackfill) }
                val coroutineScope = rememberCoroutineScopeCompat()

                // Wire the permission-request callback so it can be triggered from Compose.
                LaunchedEffect(Unit) {
                    permissionResultState = { granted ->
                        if (granted) {
                            coroutineScope.launch {
                                SmsBackfillScanner.scanAndImport(applicationContext, repository)
                                preferences.hasRunInitialBackfill = true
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
                        SmsBackfillScanner.scanAndImport(applicationContext, repository)
                        preferences.hasRunInitialBackfill = true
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

                SpendCheckNavGraph(
                    viewModel = viewModel,
                    preferences = preferences,
                    onThemeChanged = { newMode -> themeMode = newMode }
                )
            }
        }
    }

    private fun hasSmsPermissions(): Boolean {
        val receive = ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS)
        val read = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS)
        return receive == PackageManager.PERMISSION_GRANTED && read == PackageManager.PERMISSION_GRANTED
    }
}

/**
 * Small helper so we can launch a coroutine tied to the Activity's lifecycle from inside
 * a Composable without pulling in an extra dependency - equivalent to
 * androidx.lifecycle.lifecycleScope, exposed as a rememberable CoroutineScope.
 */
@Composable
private fun rememberCoroutineScopeCompat() = androidx.compose.runtime.rememberCoroutineScope()
