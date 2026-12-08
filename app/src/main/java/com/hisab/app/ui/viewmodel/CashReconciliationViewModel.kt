package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisab.app.data.local.entity.CashSession
import com.hisab.app.data.repository.CashSessionRepository
import com.hisab.app.data.repository.DailySummary
import com.hisab.app.data.repository.SaleExpenseRepository
import com.hisab.app.util.BengaliFormat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CashReconciliationUiState(
    val selectedDateMillis: Long = System.currentTimeMillis(),
    val cashSales: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val cashJoma: Double = 0.0,
    val expectedCash: Double = 0.0,
    val sessions: List<CashSession> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class CashReconciliationViewModel(
    private val saleExpenseRepository: SaleExpenseRepository,
    private val cashSessionRepository: CashSessionRepository
) : ViewModel() {

    private val selectedDate = MutableStateFlow(System.currentTimeMillis())

    val uiState: StateFlow<CashReconciliationUiState> = selectedDate
        .flatMapLatest { dateMillis ->
            val (start, end) = BengaliFormat.dayRange(dateMillis)
            combine(
                selectedDate,
                saleExpenseRepository.observeDailySummary(start, end),
                cashSessionRepository.observeAll()
            ) { date: Long, daily: DailySummary, sessions: List<CashSession> ->
                CashReconciliationUiState(
                    selectedDateMillis = date,
                    cashSales = daily.cashSales,
                    totalExpenses = daily.totalExpenses,
                    cashJoma = daily.cashJoma,
                    expectedCash = daily.expectedCash,
                    sessions = sessions
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CashReconciliationUiState())

    fun selectDate(millis: Long) {
        selectedDate.value = millis
    }

    fun saveSession(actualCash: Double, onSaved: () -> Unit) {
        viewModelScope.launch {
            val state = uiState.value
            cashSessionRepository.saveSession(
                date = state.selectedDateMillis,
                expectedCash = state.expectedCash,
                actualCash = actualCash
            )
            onSaved()
        }
    }
}
