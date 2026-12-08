package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisab.app.data.local.entity.Expense
import com.hisab.app.data.local.entity.ExpenseCategory
import com.hisab.app.data.repository.SaleExpenseRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ExpenseViewModel(
    private val saleExpenseRepository: SaleExpenseRepository
) : ViewModel() {

    val expenses: StateFlow<List<Expense>> = saleExpenseRepository.observeAllExpenses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addExpense(
        date: Long,
        amount: Double,
        description: String,
        category: ExpenseCategory,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            saleExpenseRepository.addExpense(date, amount, description, category)
            onComplete()
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            saleExpenseRepository.deleteExpense(expense)
        }
    }
}
