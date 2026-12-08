package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisab.app.data.local.entity.PaymentMethod
import com.hisab.app.data.local.entity.Supplier
import com.hisab.app.data.local.entity.SupplierEntry
import com.hisab.app.data.local.entity.SupplierEntryType
import com.hisab.app.data.repository.SupplierEntryWithBalance
import com.hisab.app.data.repository.SupplierRepository
import com.hisab.app.util.BengaliFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SupplierDetailUiState(
    val supplier: Supplier? = null,
    val visibleEntries: List<SupplierEntryWithBalance> = emptyList(),
    val searchQuery: String = "",
    val totalDena: Double = 0.0
)

class SupplierDetailViewModel(
    private val supplierId: Long,
    private val supplierRepository: SupplierRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<SupplierDetailUiState> = combine(
        supplierRepository.observeSupplierDetail(supplierId),
        searchQuery
    ) { detail, query ->
        val clean = BengaliFormat.fromBengaliDigits(query).trim().lowercase()
        val filtered = if (clean.isBlank()) detail.entries else detail.entries.filter { row ->
            val dateText = BengaliFormat.formatDate(row.entry.date).lowercase()
            row.entry.description.lowercase().contains(clean) ||
                dateText.contains(clean) ||
                BengaliFormat.fromBengaliDigits(dateText).contains(clean)
        }
        SupplierDetailUiState(
            supplier = detail.supplier,
            visibleEntries = filtered,
            searchQuery = query,
            totalDena = detail.totalDena
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SupplierDetailUiState())

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun addEntry(
        date: Long,
        type: SupplierEntryType,
        amount: Double,
        description: String,
        paymentMethod: PaymentMethod
    ) {
        viewModelScope.launch {
            supplierRepository.addEntry(supplierId, date, type, amount, description, paymentMethod)
        }
    }

    fun updateEntry(entry: SupplierEntry) {
        viewModelScope.launch {
            supplierRepository.updateEntry(entry)
        }
    }

    fun deleteEntry(entry: SupplierEntry) {
        viewModelScope.launch {
            supplierRepository.deleteEntry(entry)
        }
    }

    fun updateSupplier(supplier: Supplier) {
        viewModelScope.launch {
            supplierRepository.updateSupplier(supplier)
        }
    }

    fun deleteSupplier(supplier: Supplier, onDeleted: () -> Unit) {
        viewModelScope.launch {
            supplierRepository.deleteSupplier(supplier)
            onDeleted()
        }
    }
}
