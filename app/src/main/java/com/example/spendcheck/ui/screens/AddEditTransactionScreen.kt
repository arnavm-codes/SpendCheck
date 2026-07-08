package com.example.spendcheck.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.spendcheck.data.Transaction
import com.example.spendcheck.data.TransactionType
import com.example.spendcheck.ui.viewmodel.TransactionViewModel

/**
 * A single screen used for BOTH adding a brand new transaction and editing an existing
 * one. [transactionId] is null when adding; when non-null we load that transaction from
 * the ViewModel and pre-fill the form.
 *
 * This screen exists because automated SMS parsing will never catch everything (cash
 * transactions, unusual SMS wording, etc.) - the user needs a reliable manual fallback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionScreen(
    viewModel: TransactionViewModel,
    transactionId: Long?,
    onDone: () -> Unit
) {
    var existingTransaction by remember { mutableStateOf<Transaction?>(null) }

    var amountText by remember { mutableStateOf("") }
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
                amountText = loaded.amount.toString()
                type = loaded.type
                counterparty = loaded.counterparty
                category = loaded.category ?: ""
                note = loaded.note ?: ""
                timestampMillis = loaded.timestampMillis
            }
        }
    }

    val isEditing = transactionId != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit Transaction" else "Add Transaction") },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount (Rs.)") },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer()

            TransactionTypeSelector(selected = type, onSelect = { type = it })

            Spacer()

            OutlinedTextField(
                value = counterparty,
                onValueChange = { counterparty = it },
                label = { Text("Sender / Merchant") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer()

            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Category (optional)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer()

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer()

            Text(
                text = "Date: ${formatDate(timestampMillis)}",
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer()

            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: return@Button
                    if (isEditing && existingTransaction != null) {
                        viewModel.updateTransaction(
                            existingTransaction!!.copy(
                                amount = amount,
                                type = type,
                                counterparty = counterparty.ifBlank { "Unknown" },
                                category = category.ifBlank { null },
                                note = note.ifBlank { null },
                                timestampMillis = timestampMillis
                            )
                        )
                    } else {
                        viewModel.addTransaction(
                            amount = amount,
                            type = type,
                            counterparty = counterparty.ifBlank { "Unknown" },
                            category = category.ifBlank { null },
                            timestampMillis = timestampMillis,
                            note = note.ifBlank { null }
                        )
                    }
                    onDone()
                },
                enabled = amountText.toDoubleOrNull() != null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isEditing) "Save Changes" else "Add Transaction")
            }
        }
    }
}

@Composable
private fun Spacer() = androidx.compose.foundation.layout.Spacer(Modifier.size(12.dp))

/** A simple two-button toggle for choosing Credit vs Debit. */
@Composable
private fun TransactionTypeSelector(selected: TransactionType, onSelect: (TransactionType) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth()) {
        val debitSelected = selected == TransactionType.DEBIT
        OutlinedButton(
            onClick = { onSelect(TransactionType.DEBIT) },
            modifier = Modifier.weight(1f)
        ) {
            Text(if (debitSelected) "● Debit (Spent)" else "Debit (Spent)")
        }
        Spacer()
        OutlinedButton(
            onClick = { onSelect(TransactionType.CREDIT) },
            modifier = Modifier.weight(1f)
        ) {
            Text(if (!debitSelected) "● Credit (Received)" else "Credit (Received)")
        }
    }
}
