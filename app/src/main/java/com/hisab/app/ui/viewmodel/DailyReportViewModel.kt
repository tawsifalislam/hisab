package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

data class DailyReportUiState(
    val selectedDateMillis: Long = System.currentTimeMillis(),
    val summary: DailySummary = DailySummary(
        totalSales = 0.0,
        cashSales = 0.0,
        bakiSales = 0.0,
        totalExpenses = 0.0,
        totalJoma = 0.0,
        cashJoma = 0.0,
        profit = 0.0,
        expectedCash = 0.0,
        sales = emptyList(),
        expenses = emptyList()
    )
)

@OptIn(ExperimentalCoroutinesApi::class)
class DailyReportViewModel(
    private val saleExpenseRepository: SaleExpenseRepository
) : ViewModel() {

    private val selectedDate = MutableStateFlow(System.currentTimeMillis())

    val uiState: StateFlow<DailyReportUiState> = selectedDate
        .flatMapLatest { dateMillis ->
            val (start, end) = BengaliFormat.dayRange(dateMillis)
            combine(selectedDate, saleExpenseRepository.observeDailySummary(start, end)) { date, summary ->
                DailyReportUiState(selectedDateMillis = date, summary = summary)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyReportUiState())

    fun selectDate(millis: Long) {
        selectedDate.value = millis
    }
}
