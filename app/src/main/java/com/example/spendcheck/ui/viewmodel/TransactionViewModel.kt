package com.example.spendcheck.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.spendcheck.data.Transaction
import com.example.spendcheck.data.TransactionRepository
import com.example.spendcheck.data.TransactionSource
import com.example.spendcheck.data.TransactionType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * TransactionViewModel is the bridge between the UI (Compose screens) and the
 * [TransactionRepository]. Screens never talk to Room or the repository directly - they
 * observe [transactions] and call the functions here, which keeps all screens simple and
 * keeps database/coroutine details out of the UI code.
 *
 * There's no dependency-injection framework in this project, so the repository is passed
 * in directly via the constructor and built manually where the ViewModel is created
 * (see TransactionViewModelFactory below, used from MainActivity).
 */
class TransactionViewModel(private val repository: TransactionRepository) : ViewModel() {

    // stateIn() turns the repository's "cold" Flow into a "hot" StateFlow that keeps the
    // latest list in memory and survives configuration changes (e.g. screen rotation)
    // without re-querying the database.
    val transactions: StateFlow<List<Transaction>> = repository.getAllTransactions()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addTransaction(
        amount: Double,
        type: TransactionType,
        counterparty: String,
        category: String?,
        timestampMillis: Long,
        note: String?
    ) {
        viewModelScope.launch {
            repository.insert(
                Transaction(
                    amount = amount,
                    type = type,
                    counterparty = counterparty,
                    category = category,
                    timestampMillis = timestampMillis,
                    source = TransactionSource.MANUAL,
                    note = note
                )
            )
        }
    }

    fun updateTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.update(transaction)
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.delete(transaction)
        }
    }

    suspend fun getTransactionById(id: Long): Transaction? = repository.getTransactionById(id)

    /**
     * Wipes every stored transaction (SMS-parsed and manually-entered alike). [transactions]
     * is backed by a Room Flow, so the list/charts screens pick up the now-empty state on
     * their own - no manual refresh call needed. User settings (theme, etc.) live in
     * AppPreferences/SharedPreferences, which this never touches.
     */
    fun deleteAllTransactions() {
        viewModelScope.launch {
            repository.deleteAllTransactions()
        }
    }
}
