package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisab.app.data.local.entity.EntryType
import com.hisab.app.data.local.entity.ExpenseCategory
import com.hisab.app.data.repository.CustomerRepository
import com.hisab.app.data.repository.SaleExpenseRepository
import com.hisab.app.data.repository.SettingsRepository
import com.hisab.app.data.repository.SupplierRepository
import com.hisab.app.util.DashboardVoiceAction
import com.hisab.app.util.DashboardVoiceDraft
import com.hisab.app.util.BengaliFormat
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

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
    private val saleExpenseRepository: SaleExpenseRepository,
    private val customerRepository: CustomerRepository,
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

    fun saveDashboardVoiceCommand(
        draft: DashboardVoiceDraft,
        amount: Double,
        name: String,
        village: String,
        description: String,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            try {
                when (draft.action) {
                    DashboardVoiceAction.BAKI -> customerRepository.saveVoiceEntry(
                        name = name,
                        village = village,
                        phone = "",
                        amount = amount,
                        type = EntryType.BAKI,
                        date = System.currentTimeMillis(),
                        description = description
                    )
                    DashboardVoiceAction.SALE -> saleExpenseRepository.addSale(
                        date = System.currentTimeMillis(),
                        amount = amount,
                        isBaki = false,
                        customerId = null,
                        description = description
                    )
                    DashboardVoiceAction.EXPENSE -> saleExpenseRepository.addExpense(
                        date = System.currentTimeMillis(),
                        amount = amount,
                        description = description,
                        category = ExpenseCategory.OTHER
                    )
                    null -> {
                        onResult("কাজের ধরন ঠিক করে নিন।")
                        return@launch
                    }
                }
                onResult(null)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                onResult("হিসাবটি সংরক্ষণ করা যায়নি। আবার চেষ্টা করুন।")
            }
        }
    }
}
