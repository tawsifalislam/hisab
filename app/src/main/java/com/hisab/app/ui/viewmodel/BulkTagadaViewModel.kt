package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisab.app.data.local.entity.Settings
import com.hisab.app.data.repository.CustomerRepository
import com.hisab.app.data.repository.CustomerSummary
import com.hisab.app.data.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BulkTagadaUiState(
    val bakiCustomers: List<CustomerSummary> = emptyList(),
    val totalBaki: Double = 0.0,
    val settings: Settings = Settings(),
    val selectedCustomerIds: Set<Long> = emptySet()
)

class BulkTagadaViewModel(
    customerRepository: CustomerRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val selectedCustomerIds = MutableStateFlow<Set<Long>?>(null)
    private var previousPhoneCustomerIds = emptySet<Long>()
    private var hasObservedCustomers = false

    val uiState: StateFlow<BulkTagadaUiState> = combine(
        customerRepository.observeCustomerSummaries(),
        settingsRepository.observeSettings(),
        selectedCustomerIds
    ) { customers, settings, selected ->
        val withBaki = customers
            .filter { it.totalBaki > 0.005 }
            .sortedByDescending { it.totalBaki }
        val eligibleIds = withBaki
            .filter { it.customer.phone.isNotBlank() }
            .mapTo(mutableSetOf()) { it.customer.id }
        BulkTagadaUiState(
            bakiCustomers = withBaki,
            totalBaki = withBaki.sumOf { it.totalBaki },
            settings = settings,
            selectedCustomerIds = (selected ?: eligibleIds).intersect(eligibleIds)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BulkTagadaUiState())

    init {
        viewModelScope.launch {
            customerRepository.observeCustomerSummaries().collect { customers ->
                val phoneIds = customers
                    .filter { it.totalBaki > 0.005 && it.customer.phone.isNotBlank() }
                    .mapTo(mutableSetOf()) { it.customer.id }
                val current = selectedCustomerIds.value
                selectedCustomerIds.value = if (current == null) {
                    phoneIds
                } else if (!hasObservedCustomers) {
                    current.intersect(phoneIds)
                } else {
                    current.intersect(phoneIds) + phoneIds.subtract(previousPhoneCustomerIds)
                }
                previousPhoneCustomerIds = phoneIds
                hasObservedCustomers = true
            }
        }
    }

    fun setCustomerSelected(customerId: Long, selected: Boolean) {
        val updated = (selectedCustomerIds.value ?: uiState.value.selectedCustomerIds).toMutableSet()
        if (selected) updated.add(customerId) else updated.remove(customerId)
        selectedCustomerIds.value = updated
    }

    fun selectAllWithPhone() {
        selectedCustomerIds.value = uiState.value.bakiCustomers
            .filter { it.customer.phone.isNotBlank() }
            .mapTo(mutableSetOf()) { it.customer.id }
    }

    fun clearSelection() {
        selectedCustomerIds.value = emptySet()
    }
}
