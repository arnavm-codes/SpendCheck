package com.example.spendcheck.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.spendcheck.data.Transaction
import com.example.spendcheck.data.TransactionType
import com.example.spendcheck.ui.theme.TransactionColors
import com.example.spendcheck.ui.viewmodel.TransactionViewModel
import java.text.NumberFormat
import java.util.Locale

private val EXPENSE_CATEGORIES = listOf(
    "Food", "Shopping", "Bills", "Travel", "Rent", "Entertainment", "Health", "Other"
)

private val EARNING_CATEGORIES = listOf(
    "Salary", "Relatives", "Side Hustle", "Gift", "Refund", "Interest", "Other"
)

/**
 * A single screen used for BOTH adding a brand new transaction and editing an existing
 * one. [transactionId] is null when adding; when non-null we load that transaction from
 * the ViewModel and pre-fill the form.
 *
 * The amount is entered with a big on-screen number pad (whole rupees only - no decimal
 * key) rather than the system keyboard, so this is quicker to use one-handed than typing
 * digits through a regular text field. This screen exists because automated SMS parsing
 * will never catch everything (cash transactions, unusual SMS wording, etc.) - the user
 * needs a reliable manual fallback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionScreen(
    viewModel: TransactionViewModel,
    transactionId: Long?,
    onDone: () -> Unit
) {
    var existingTransaction by remember { mutableStateOf<Transaction?>(null) }

    // Digits only (no decimal point) - see the doc comment above for why.
    var amountDigits by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TransactionType.DEBIT) }
    var counterparty by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var timestampMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    // Load the existing transaction (if editing) once, and populate form fields from it.
    LaunchedEffect(transactionId) {
        if (transactionId != null) {
            val loaded = viewModel.getTransactionById(transactionId)
            existingTransaction = loaded
            if (loaded != null) {
                amountDigits = loaded.amount.toLong().toString()
                type = loaded.type
                counterparty = loaded.counterparty
                category = loaded.category ?: ""
                note = loaded.note ?: ""
                timestampMillis = loaded.timestampMillis
            }
        }
    }

    val isEditing = transactionId != null
    val amount = amountDigits.toLongOrNull()?.toDouble()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit Transaction" else "Add Amount") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isEditing) {
                        IconButton(onClick = {
                            existingTransaction?.let { viewModel.deleteTransaction(it) }
                            onDone()
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        // The number pad used fixed-size (72dp) keys, which on smaller phones pushed the
        // pad below the screen edge and forced the whole page to scroll. BoxWithConstraints
        // lets us see how much height is actually available and shrink the keys (down to a
        // still-tappable minimum) to fit it, so the pad always stays fully on-screen without
        // the page needing to scroll for it.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val keySize = (maxHeight.value / 11.5f).dp.coerceIn(52.dp, 72.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
            Spacer(Modifier.height(8.dp))

            TransactionTypeSelector(
                selected = type,
                onSelect = { newType ->
                    // The quick-pick category list is different per type (e.g. "Salary"
                    // makes sense for an earning, not an expense) - clear any selection
                    // made under the previous type so it's never silently kept as a
                    // mismatched category.
                    if (newType != type) category = ""
                    type = newType
                }
            )

            Spacer(Modifier.height(20.dp))

            Text(
                "Amount",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "₹ " + formatAmountDigits(amountDigits),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (type == TransactionType.CREDIT) TransactionColors.earning else TransactionColors.expense
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "INR",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(Modifier.height(16.dp))

            CategoryPicker(
                category = category,
                options = if (type == TransactionType.CREDIT) EARNING_CATEGORIES else EXPENSE_CATEGORIES,
                onCategorySelected = { category = it }
            )

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = counterparty,
                onValueChange = { counterparty = it },
                label = { Text("Sender / Merchant") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Description (optional)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Date: ${formatDate(timestampMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

                } // end scrollable form fields

                Spacer(Modifier.height(12.dp))

                NumberPad(
                    keySize = keySize,
                    onDigit = { digit ->
                        // Cap at 9 digits (~999,999,999) so the display never overflows the row.
                        if (amountDigits.length < 9) {
                            amountDigits = if (amountDigits == "0" || amountDigits.isEmpty()) {
                                digit.toString()
                            } else {
                                amountDigits + digit
                            }
                        }
                    },
                    onBackspace = { amountDigits = amountDigits.dropLast(1) },
                    onConfirm = {
                        val finalAmount = amount ?: return@NumberPad
                        if (isEditing && existingTransaction != null) {
                            viewModel.updateTransaction(
                                existingTransaction!!.copy(
                                    amount = finalAmount,
                                    type = type,
                                    counterparty = counterparty.ifBlank { "Unknown" },
                                    category = category.ifBlank { null },
                                    note = note.ifBlank { null },
                                    timestampMillis = timestampMillis
                                )
                            )
                        } else {
                            viewModel.addTransaction(
                                amount = finalAmount,
                                type = type,
                                counterparty = counterparty.ifBlank { "Unknown" },
                                category = category.ifBlank { null },
                                timestampMillis = timestampMillis,
                                note = note.ifBlank { null }
                            )
                        }
                        onDone()
                    },
                    confirmEnabled = amount != null && amount > 0
                )

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private fun formatAmountDigits(digits: String): String {
    val value = digits.toLongOrNull() ?: 0L
    return NumberFormat.getIntegerInstance(Locale("en", "IN")).format(value)
}

/** A simple two-button toggle for choosing Expense vs Earning. */
@Composable
private fun TransactionTypeSelector(selected: TransactionType, onSelect: (TransactionType) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TypeToggleButton(
            label = "Spent",
            selected = selected == TransactionType.DEBIT,
            onClick = { onSelect(TransactionType.DEBIT) },
            modifier = Modifier.weight(1f)
        )
        TypeToggleButton(
            label = "Received",
            selected = selected == TransactionType.CREDIT,
            onClick = { onSelect(TransactionType.CREDIT) },
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * One button in [TransactionTypeSelector]. Both buttons keep the same fixed height/shape
 * whether selected or not - only the fill (orange when selected) changes - so choosing a
 * type never reflows or resizes the row, unlike the old bullet-prefixed label that changed
 * each button's rendered width depending on which one was selected.
 */
@Composable
private fun TypeToggleButton(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier.height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text(label)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(48.dp)
        ) {
            Text(label)
        }
    }
}

/**
 * A tappable "Category" row that expands a dropdown of common categories - picking
 * "Other" reveals a free-text field underneath for anything not in the quick list.
 */
@Composable
private fun CategoryPicker(category: String, options: List<String>, onCategorySelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var showCustomField by remember(options) { mutableStateOf(category.isNotBlank() && category !in options) }

    Column {
        Text(
            "Category",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = category.ifBlank { "Select category" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Icon(Icons.Default.ExpandMore, contentDescription = "Choose category")
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            expanded = false
                            showCustomField = option == "Other"
                            onCategorySelected(if (option == "Other") "" else option)
                        }
                    )
                }
            }
        }
        if (showCustomField) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = category,
                onValueChange = onCategorySelected,
                label = { Text("Custom category") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * A large, thumb-friendly on-screen number pad: digits 1-9/0, backspace, and confirm.
 *
 * [keySize] is computed by the caller from the available screen height (see
 * [AddEditTransactionScreen]) so the pad shrinks gracefully on smaller phones instead of
 * overflowing off the bottom of the screen.
 */
@Composable
private fun NumberPad(
    keySize: Dp,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf("123", "456", "789").forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { digit ->
                    DigitKey(label = digit.toString(), size = keySize, onClick = { onDigit(digit) })
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconKey(size = keySize, onClick = onBackspace) {
                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace")
            }
            DigitKey(label = "0", size = keySize, onClick = { onDigit('0') })
            ConfirmKey(enabled = confirmEnabled, size = keySize, onClick = onConfirm)
        }
    }
}

@Composable
private fun DigitKey(label: String, size: Dp, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun IconKey(size: Dp, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        icon()
    }
}

@Composable
private fun ConfirmKey(enabled: Boolean, size: Dp, onClick: () -> Unit) {
    val backgroundColor = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val iconColor = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(backgroundColor)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Default.Check, contentDescription = "Confirm", tint = iconColor)
    }
}
