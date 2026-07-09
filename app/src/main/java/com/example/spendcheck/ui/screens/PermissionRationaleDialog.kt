package com.example.spendcheck.ui.screens

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/**
 * A one-time dialog explaining WHY the app needs SMS permissions before the system
 * permission prompt appears. Android doesn't require this, but showing your own
 * explanation first (rather than surprising the user with a system dialog) is considered
 * good practice and satisfies requirement #1 ("clear rationale dialog").
 */
@Composable
fun PermissionRationaleDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("SMS Access Needed") },
        text = {
            Text(
                "SpendCheck reads your SMS messages to automatically detect bank/UPI " +
                    "transactions (expenses and earnings) and turn them into a spending log.\n\n" +
                    "Everything happens entirely on this device: no message content or " +
                    "transaction data ever leaves your phone, is uploaded anywhere, or is " +
                    "shared with any third party. You can also add/edit transactions " +
                    "manually without granting this permission, but automatic detection " +
                    "requires it."
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Continue") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Not now") }
        }
    )
}
