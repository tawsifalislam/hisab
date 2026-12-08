package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisab.app.data.repository.SupplierRepository
import com.hisab.app.data.repository.SupplierSummary
import com.hisab.app.util.BengaliFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SupplierListUiState(
    val suppliers: List<SupplierSummary> = emptyList(),
    val filteredSuppliers: List<SupplierSummary> = emptyList(),
    val searchQuery: String = "",
    val totalDena: Double = 0.0
)

class SupplierListViewModel(
    private val supplierRepository: SupplierRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<SupplierListUiState> = combine(
        supplierRepository.observeSupplierSummaries(),
        searchQuery
    ) { list, query ->
        val clean = BengaliFormat.fromBengaliDigits(query).trim().lowercase()
        val filtered = if (clean.isBlank()) list else list.filter {
            it.supplier.name.lowercase().contains(clean) ||
                BengaliFormat.fromBengaliDigits(it.supplier.phone).lowercase().contains(clean) ||
                it.supplier.village.lowercase().contains(clean)
        }
        SupplierListUiState(
            suppliers = list,
            filteredSuppliers = filtered,
            searchQuery = query,
            totalDena = list.sumOf { it.totalDena }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SupplierListUiState())

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun addSupplier(name: String, phone: String, village: String, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = supplierRepository.addSupplier(name, phone, village)
            onDone(id)
        }
    }
}
