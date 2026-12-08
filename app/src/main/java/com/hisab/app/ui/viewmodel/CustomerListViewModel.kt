package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisab.app.data.local.entity.EntryType
import com.hisab.app.data.local.entity.Settings
import com.hisab.app.data.repository.CustomerRepository
import com.hisab.app.data.repository.CustomerSummary
import com.hisab.app.data.repository.SettingsRepository
import com.hisab.app.util.BengaliFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class VillageTotal(
    val village: String,
    val totalBaki: Double,
    val count: Int
)

data class CustomerListUiState(
    val customers: List<CustomerSummary> = emptyList(),
    val filteredCustomers: List<CustomerSummary> = emptyList(),
    val villageTotals: List<VillageTotal> = emptyList(),
    val selectedVillage: String? = null,
    val searchQuery: String = "",
    val totalAllBaki: Double = 0.0,
    val filteredTotalBaki: Double = 0.0,
    val settings: Settings = Settings()
)

class CustomerListViewModel(
    private val customerRepository: CustomerRepository,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedVillage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<CustomerListUiState> = combine(
        customerRepository.observeCustomerSummaries(),
        searchQuery,
        selectedVillage,
        settingsRepository.observeSettings()
    ) { allCustomers, query, village, settings ->
        val villageTotals = allCustomers
            .groupBy { it.customer.village.ifBlank { "অন্যান্য" } }
            .map { (v, list) ->
                VillageTotal(
                    village = v,
                    totalBaki = list.sumOf { it.totalBaki },
                    count = list.size
                )
            }
            .sortedByDescending { it.totalBaki }

        val cleanQuery = BengaliFormat.fromBengaliDigits(query).trim().lowercase()
        val filtered = allCustomers.filter { summary ->
            val vName = summary.customer.village.ifBlank { "অন্যান্য" }
            val matchesVillage = village == null || vName == village
            val matchesQuery = cleanQuery.isBlank() ||
                summary.customer.name.lowercase().contains(cleanQuery) ||
                BengaliFormat.fromBengaliDigits(summary.customer.phone).lowercase().contains(cleanQuery) ||
                summary.customer.village.lowercase().contains(cleanQuery)
            matchesVillage && matchesQuery
        }.sortedWith(compareBy<CustomerSummary> { it.customer.village.ifBlank { "অন্যান্য" } }.thenBy { it.customer.name })

        CustomerListUiState(
            customers = allCustomers,
            filteredCustomers = filtered,
            villageTotals = villageTotals,
            selectedVillage = village,
            searchQuery = query,
            totalAllBaki = allCustomers.sumOf { it.totalBaki },
            filteredTotalBaki = filtered.sumOf { it.totalBaki },
            settings = settings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CustomerListUiState())

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onVillageSelected(village: String?) {
        selectedVillage.value = village
    }

    fun addCustomer(name: String, phone: String, village: String, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = customerRepository.addCustomer(name, phone, village)
            onDone(id)
        }
    }

    suspend fun findMatchingCustomer(name: String, village: String) =
        customerRepository.findMatchingCustomer(name, village)

    fun saveVoiceEntry(
        name: String,
        village: String,
        phone: String,
        amount: Double,
        type: EntryType,
        date: Long,
        description: String,
        onDone: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val customerId = customerRepository.saveVoiceEntry(
                name = name,
                village = village,
                phone = phone,
                amount = amount,
                type = type,
                date = date,
                description = description
            )
            onDone(customerId)
        }
    }
}
