package com.example.spendcheck.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.spendcheck.data.TransactionRepository

/**
 * Since this project uses no DI framework, ViewModels that need constructor arguments
 * (here, a TransactionRepository) need a small factory like this so the Compose
 * `viewModel()` helper knows how to construct one. This is the standard, minimal way to
 * do manual dependency wiring for a single ViewModel.
 */
class TransactionViewModelFactory(
    private val repository: TransactionRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return TransactionViewModel(repository) as T
    }
}
