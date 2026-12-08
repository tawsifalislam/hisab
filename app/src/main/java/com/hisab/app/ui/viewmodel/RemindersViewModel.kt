package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisab.app.data.local.entity.Settings
import com.hisab.app.data.repository.CustomerRepository
import com.hisab.app.data.repository.CustomerSummary
import com.hisab.app.data.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class RemindersUiState(
    val overdueCustomers: List<CustomerSummary> = emptyList(),
    val totalOverdueAmount: Double = 0.0,
    val settings: Settings = Settings()
)

class RemindersViewModel(
    customerRepository: CustomerRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<RemindersUiState> = combine(
        customerRepository.observeCustomerSummaries(),
        settingsRepository.observeSettings()
    ) { customers, settings ->
        val overdue = customers
            .filter { it.isOverdue30Days }
            .sortedByDescending { it.overdueDays }
        RemindersUiState(
            overdueCustomers = overdue,
            totalOverdueAmount = overdue.sumOf { it.totalBaki },
            settings = settings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RemindersUiState())
}
