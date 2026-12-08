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

data class BulkTagadaUiState(
    val bakiCustomers: List<CustomerSummary> = emptyList(),
    val totalBaki: Double = 0.0,
    val settings: Settings = Settings()
)

class BulkTagadaViewModel(
    customerRepository: CustomerRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<BulkTagadaUiState> = combine(
        customerRepository.observeCustomerSummaries(),
        settingsRepository.observeSettings()
    ) { customers, settings ->
        val withBaki = customers
            .filter { it.totalBaki > 0.005 }
            .sortedByDescending { it.totalBaki }
        BulkTagadaUiState(
            bakiCustomers = withBaki,
            totalBaki = withBaki.sumOf { it.totalBaki },
            settings = settings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BulkTagadaUiState())
}
