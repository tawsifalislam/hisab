package com.hisab.app.data.repository

import androidx.room.withTransaction
import com.hisab.app.data.local.HisabDatabase
import com.hisab.app.data.local.entity.EntryType
import com.hisab.app.data.local.entity.Expense
import com.hisab.app.data.local.entity.ExpenseCategory
import com.hisab.app.data.local.entity.LedgerEntry
import com.hisab.app.data.local.entity.PaymentMethod
import com.hisab.app.data.local.entity.Sale
import com.hisab.app.data.local.entity.SyncTombstone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class DailySummary(
    val totalSales: Double,
    val cashSales: Double,
    val bakiSales: Double,
    val totalExpenses: Double,
    val totalJoma: Double,
    val cashJoma: Double,
    val profit: Double,
    val expectedCash: Double,
    val sales: List<Sale>,
    val expenses: List<Expense>
)

class SaleExpenseRepository(private val database: HisabDatabase, private val ownerId: String) {
    private val saleDao = database.saleDao()
    private val customerDao = database.customerDao()
    private val expenseDao = database.expenseDao()
    private val ledgerDao = database.ledgerDao()
    private val tombstoneDao = database.syncTombstoneDao()

    fun observeAllSales(): Flow<List<Sale>> = saleDao.observeAll(ownerId)

    fun observeAllExpenses(): Flow<List<Expense>> = expenseDao.observeAll(ownerId)

    fun observeDailySummary(startMillis: Long, endMillis: Long): Flow<DailySummary> {
        return combine(
            saleDao.observeInRange(startMillis, endMillis, ownerId),
            expenseDao.observeInRange(startMillis, endMillis, ownerId),
            ledgerDao.observeJomaSumInRange(startMillis, endMillis, ownerId),
            ledgerDao.observeCashJomaSumInRange(startMillis, endMillis, ownerId)
        ) { sales, expenses, totalJoma, cashJoma ->
            val totalSales = sales.sumOf { it.amount }
            val cashSales = sales.filter { !it.isBaki }.sumOf { it.amount }
            val bakiSales = sales.filter { it.isBaki }.sumOf { it.amount }
            val totalExpenses = expenses.sumOf { it.amount }
            val profit = totalSales - totalExpenses
            val expectedCash = cashSales - totalExpenses + cashJoma
            DailySummary(
                totalSales = totalSales,
                cashSales = cashSales,
                bakiSales = bakiSales,
                totalExpenses = totalExpenses,
                totalJoma = totalJoma,
                cashJoma = cashJoma,
                profit = profit,
                expectedCash = expectedCash,
                sales = sales,
                expenses = expenses
            )
        }
    }

    suspend fun addSale(
        date: Long,
        amount: Double,
        isBaki: Boolean,
        customerId: Long?,
        description: String,
        product: String? = null
    ): Long {
        if (isBaki && customerId != null) {
            require(customerDao.getById(customerId, ownerId) != null) {
                "Customer does not belong to the active account."
            }
        }
        return database.withTransaction {
            val cleanDescription = description.trim()
            val cleanProduct = product?.trim()?.takeIf { it.isNotEmpty() }
            val saleId = saleDao.insert(
                Sale(
                    date = date,
                    amount = amount,
                    isBaki = isBaki,
                    customerId = if (isBaki) customerId else null,
                    description = cleanDescription,
                    product = cleanProduct,
                    ownerId = ownerId
                )
            )
            if (isBaki && customerId != null) {
                ledgerDao.insert(
                    LedgerEntry(
                        customerId = customerId,
                        date = date,
                        type = EntryType.BAKI,
                        amount = amount,
                        description = cleanDescription.ifBlank { "বাকি বিক্রি" },
                        product = cleanProduct,
                        paymentMethod = PaymentMethod.CASH,
                        ownerId = ownerId
                    )
                )
            }
            saleId
        }
    }

    suspend fun deleteSale(sale: Sale) {
        val stored = saleDao.getAllOnce(ownerId).firstOrNull { it.id == sale.id } ?: return
        tombstoneDao.insert(SyncTombstone(ownerId, "sales", stored.syncId))
        saleDao.deleteById(stored.id, ownerId)
    }

    suspend fun addExpense(
        date: Long,
        amount: Double,
        description: String,
        category: ExpenseCategory
    ): Long {
        return expenseDao.insert(
            Expense(
                date = date,
                amount = amount,
                description = description.trim(),
                category = category,
                ownerId = ownerId
            )
        )
    }

    suspend fun deleteExpense(expense: Expense) {
        val stored = expenseDao.getAllOnce(ownerId).firstOrNull { it.id == expense.id } ?: return
        tombstoneDao.insert(SyncTombstone(ownerId, "expenses", stored.syncId))
        expenseDao.deleteById(stored.id, ownerId)
    }
}
