package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisab.app.data.local.entity.Customer
import com.hisab.app.data.local.entity.Sale
import com.hisab.app.data.repository.CustomerRepository
import com.hisab.app.data.repository.SaleExpenseRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SalesUiState(
    val sales: List<Sale> = emptyList(),
    val customers: List<Customer> = emptyList()
)

class SalesViewModel(
    private val saleExpenseRepository: SaleExpenseRepository,
    private val customerRepository: CustomerRepository
) : ViewModel() {

    val uiState: StateFlow<SalesUiState> = combine(
        saleExpenseRepository.observeAllSales(),
        customerRepository.observeAllCustomers()
    ) { sales, customers ->
        SalesUiState(sales = sales, customers = customers)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SalesUiState())

    fun addSale(
        date: Long,
        amount: Double,
        isBaki: Boolean,
        customerId: Long?,
        description: String,
        product: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            saleExpenseRepository.addSale(date, amount, isBaki, customerId, description, product)
            onComplete()
        }
    }

    fun quickAddCustomer(name: String, phone: String, village: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = customerRepository.addCustomer(name, phone, village)
            onCreated(id)
        }
    }

    fun deleteSale(sale: Sale) {
        viewModelScope.launch {
            saleExpenseRepository.deleteSale(sale)
        }
    }
}
