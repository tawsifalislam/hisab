package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisab.app.data.repository.CustomerRepository
import com.hisab.app.data.repository.SaleExpenseRepository
import com.hisab.app.data.repository.SettingsRepository
import com.hisab.app.data.repository.SupplierRepository
import com.hisab.app.util.BengaliFormat
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val shopName: String = "হিসাব",
    val todaySales: Double = 0.0,
    val todayExpenses: Double = 0.0,
    val todayBakiCollection: Double = 0.0,
    val cashInHand: Double = 0.0,
    val totalBaki: Double = 0.0,
    val totalDena: Double = 0.0,
    val overdueCount: Int = 0
)

class HomeViewModel(
    saleExpenseRepository: SaleExpenseRepository,
    customerRepository: CustomerRepository,
    supplierRepository: SupplierRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val todayRange = BengaliFormat.dayRange(System.currentTimeMillis())

    val uiState: StateFlow<HomeUiState> = combine(
        saleExpenseRepository.observeDailySummary(todayRange.first, todayRange.second),
        customerRepository.observeCustomerSummaries(),
        supplierRepository.observeTotalDena(),
        settingsRepository.observeSettings()
    ) { daily, customers, totalDena, settings ->
        val totalBaki = customers.sumOf { it.totalBaki }
        val overdueCount = customers.count { it.isOverdue30Days }
        HomeUiState(
            shopName = settings.shopName.ifBlank { "হিসাব" },
            todaySales = daily.totalSales,
            todayExpenses = daily.totalExpenses,
            todayBakiCollection = daily.totalJoma,
            cashInHand = daily.expectedCash,
            totalBaki = totalBaki,
            totalDena = totalDena,
            overdueCount = overdueCount
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())
}
