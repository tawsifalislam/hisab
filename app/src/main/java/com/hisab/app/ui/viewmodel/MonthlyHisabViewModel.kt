package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisab.app.data.local.entity.Customer
import com.hisab.app.data.local.entity.EntryType
import com.hisab.app.data.local.entity.LedgerEntry
import com.hisab.app.data.local.entity.Sale
import com.hisab.app.data.repository.CustomerRepository
import com.hisab.app.data.repository.SaleExpenseRepository
import com.hisab.app.util.BengaliFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class MonthlyHisabRow(
    val id: String,
    val date: Long,
    val customerName: String,
    val product: String,
    val amount: Double,
    val type: String
)

data class MonthlyHisabUiState(
    val selectedMonth: Long = BengaliFormat.monthKey(System.currentTimeMillis()),
    val monthOptions: List<Long> = listOf(BengaliFormat.monthKey(System.currentTimeMillis())),
    val selectedCustomerId: Long? = null,
    val customers: List<Customer> = emptyList(),
    val rows: List<MonthlyHisabRow> = emptyList(),
    val totalSales: Double = 0.0,
    val totalBaki: Double = 0.0,
    val totalJoma: Double = 0.0
)

class MonthlyHisabViewModel(
    saleExpenseRepository: SaleExpenseRepository,
    customerRepository: CustomerRepository
) : ViewModel() {
    private val selectedMonth = MutableStateFlow(BengaliFormat.monthKey(System.currentTimeMillis()))
    private val selectedCustomerId = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<MonthlyHisabUiState> = combine(
        saleExpenseRepository.observeAllSales(),
        customerRepository.observeAllLedgerEntries(),
        customerRepository.observeAllCustomers(),
        selectedMonth,
        selectedCustomerId
    ) { sales, ledgerEntries, customers, month, customerId ->
        val customerNames = customers.associate { it.id to it.name }
        val monthOptions = (sales.map { BengaliFormat.monthKey(it.date) } +
            ledgerEntries.map { BengaliFormat.monthKey(it.date) } + month)
            .distinct()
            .sortedDescending()
        val monthSales = sales.filter {
            BengaliFormat.monthKey(it.date) == month &&
                (customerId == null || it.customerId == customerId)
        }
        val monthLedger = ledgerEntries.filter {
            BengaliFormat.monthKey(it.date) == month &&
                (customerId == null || it.customerId == customerId)
        }
        val rows = buildList {
            monthSales.filterNot { it.isBaki }.forEach { sale ->
                add(sale.toMonthlyRow(customerNames))
            }
            monthLedger.forEach { entry ->
                add(entry.toMonthlyRow(customerNames))
            }
        }.sortedWith(compareBy<MonthlyHisabRow> { it.date }.thenBy { it.id })

        MonthlyHisabUiState(
            selectedMonth = month,
            monthOptions = monthOptions,
            selectedCustomerId = customerId,
            customers = customers,
            rows = rows,
            totalSales = monthSales.sumOf(Sale::amount),
            totalBaki = monthLedger.filter { it.type == EntryType.BAKI }.sumOf(LedgerEntry::amount),
            totalJoma = monthLedger.filter { it.type == EntryType.JOMA }.sumOf(LedgerEntry::amount)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MonthlyHisabUiState())

    fun selectMonth(month: Long) {
        selectedMonth.value = month
    }

    fun selectCustomer(customerId: Long?) {
        selectedCustomerId.value = customerId
    }

    private fun Sale.toMonthlyRow(customerNames: Map<Long, String>) = MonthlyHisabRow(
        id = "sale-$id",
        date = date,
        customerName = customerId?.let(customerNames::get).orEmpty().ifBlank { "—" },
        product = product.orEmpty(),
        amount = amount,
        type = "বিক্রি"
    )

    private fun LedgerEntry.toMonthlyRow(customerNames: Map<Long, String>) = MonthlyHisabRow(
        id = "ledger-$id",
        date = date,
        customerName = customerNames[customerId].orEmpty().ifBlank { "—" },
        product = product.orEmpty(),
        amount = amount,
        type = if (type == EntryType.BAKI) "বাকি" else "জমা"
    )
}
