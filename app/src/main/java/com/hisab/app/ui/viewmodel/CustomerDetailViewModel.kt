package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisab.app.data.local.entity.Customer
import com.hisab.app.data.local.entity.EntryType
import com.hisab.app.data.local.entity.LedgerEntry
import com.hisab.app.data.local.entity.PaymentMethod
import com.hisab.app.data.local.entity.Settings
import com.hisab.app.data.repository.CustomerRepository
import com.hisab.app.data.repository.LedgerEntryWithBalance
import com.hisab.app.data.repository.SettingsRepository
import com.hisab.app.util.BengaliFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CustomerDetailUiState(
    val customer: Customer? = null,
    val allEntries: List<LedgerEntryWithBalance> = emptyList(),
    val visibleEntries: List<LedgerEntryWithBalance> = emptyList(),
    val availableMonths: List<Pair<Long, String>> = emptyList(),
    val selectedMonthKey: Long? = null,
    val searchQuery: String = "",
    val totalBaki: Double = 0.0,
    val isOverdue30Days: Boolean = false,
    val settings: Settings = Settings()
)

class CustomerDetailViewModel(
    private val customerId: Long,
    private val customerRepository: CustomerRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedMonthKey = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<CustomerDetailUiState> = combine(
        customerRepository.observeCustomerDetail(customerId),
        searchQuery,
        selectedMonthKey,
        settingsRepository.observeSettings()
    ) { detail, query, monthKey, settings ->
        val months = detail.entries
            .map { BengaliFormat.monthKey(it.entry.date) }
            .distinct()
            .sortedDescending()
            .map { it to BengaliFormat.formatMonthYear(it) }

        val cleanQuery = BengaliFormat.fromBengaliDigits(query).trim().lowercase()
        val filtered = detail.entries.filter { row ->
            val matchesMonth = monthKey == null || BengaliFormat.monthKey(row.entry.date) == monthKey
            val dateFormatted = BengaliFormat.formatDate(row.entry.date).lowercase()
            val matchesQuery = cleanQuery.isBlank() ||
                row.entry.description.lowercase().contains(cleanQuery) ||
                dateFormatted.contains(cleanQuery) ||
                BengaliFormat.fromBengaliDigits(dateFormatted).contains(cleanQuery)
            matchesMonth && matchesQuery
        }

        CustomerDetailUiState(
            customer = detail.customer,
            allEntries = detail.entries,
            visibleEntries = filtered,
            availableMonths = months,
            selectedMonthKey = monthKey,
            searchQuery = query,
            totalBaki = detail.totalBaki,
            isOverdue30Days = detail.isOverdue30Days,
            settings = settings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CustomerDetailUiState())

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onMonthSelected(monthKey: Long?) {
        selectedMonthKey.value = monthKey
    }

    fun addEntry(
        date: Long,
        type: EntryType,
        amount: Double,
        description: String,
        product: String,
        paymentMethod: PaymentMethod
    ) {
        viewModelScope.launch {
            customerRepository.addLedgerEntry(customerId, date, type, amount, description, product, paymentMethod)
        }
    }

    fun updateEntry(entry: LedgerEntry) {
        viewModelScope.launch {
            customerRepository.updateLedgerEntry(entry)
        }
    }

    fun deleteEntry(entry: LedgerEntry) {
        viewModelScope.launch {
            customerRepository.deleteLedgerEntry(entry)
        }
    }

    fun updateCustomer(customer: Customer) {
        viewModelScope.launch {
            customerRepository.updateCustomer(customer)
        }
    }

    fun deleteCustomer(customer: Customer, onDeleted: () -> Unit) {
        viewModelScope.launch {
            customerRepository.deleteCustomer(customer)
            onDeleted()
        }
    }
}
