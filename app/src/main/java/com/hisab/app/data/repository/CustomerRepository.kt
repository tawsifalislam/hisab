package com.hisab.app.data.repository

import androidx.room.withTransaction
import com.hisab.app.data.local.HisabDatabase
import com.hisab.app.data.local.entity.Customer
import com.hisab.app.data.local.entity.EntryType
import com.hisab.app.data.local.entity.LedgerEntry
import com.hisab.app.data.local.entity.PaymentMethod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

data class CustomerSummary(
    val customer: Customer,
    val totalBaki: Double,
    val oldestUnpaidDate: Long?,
    val isOverdue30Days: Boolean,
    val overdueDays: Int
)

data class LedgerEntryWithBalance(
    val entry: LedgerEntry,
    val runningBalance: Double
)

data class CustomerLedgerDetail(
    val customer: Customer?,
    val entries: List<LedgerEntryWithBalance>,
    val totalBaki: Double,
    val oldestUnpaidDate: Long?,
    val isOverdue30Days: Boolean
)

class CustomerRepository(private val database: HisabDatabase) {
    private val customerDao = database.customerDao()
    private val ledgerDao = database.ledgerDao()

    fun observeCustomerSummaries(): Flow<List<CustomerSummary>> {
        return combine(customerDao.observeAll(), ledgerDao.observeAll()) { customers, allEntries ->
            val grouped = allEntries.groupBy { it.customerId }
            val now = System.currentTimeMillis()
            customers.map { customer ->
                val entries = grouped[customer.id].orEmpty()
                val calc = LedgerCalculator.compute(
                    entries.map {
                        LedgerCalculator.RawItem(
                            item = it,
                            date = it.date,
                            isDebit = it.type == EntryType.BAKI,
                            amount = it.amount
                        )
                    }
                )
                val overdue = LedgerCalculator.isOverdue30Days(calc.oldestUnpaidDebitDate, now)
                CustomerSummary(
                    customer = customer,
                    totalBaki = calc.totalBalance,
                    oldestUnpaidDate = calc.oldestUnpaidDebitDate,
                    isOverdue30Days = overdue,
                    overdueDays = if (calc.oldestUnpaidDebitDate != null) {
                        LedgerCalculator.daysSince(calc.oldestUnpaidDebitDate, now)
                    } else 0
                )
            }
        }
    }

    fun observeCustomerDetail(customerId: Long): Flow<CustomerLedgerDetail> {
        return combine(
            customerDao.observeById(customerId),
            ledgerDao.observeForCustomer(customerId)
        ) { customer, entries ->
            val calc = LedgerCalculator.compute(
                entries.map {
                    LedgerCalculator.RawItem(
                        item = it,
                        date = it.date,
                        isDebit = it.type == EntryType.BAKI,
                        amount = it.amount
                    )
                }
            )
            val now = System.currentTimeMillis()
            CustomerLedgerDetail(
                customer = customer,
                entries = calc.runningItems.map { LedgerEntryWithBalance(it.item, it.runningBalance) },
                totalBaki = calc.totalBalance,
                oldestUnpaidDate = calc.oldestUnpaidDebitDate,
                isOverdue30Days = LedgerCalculator.isOverdue30Days(calc.oldestUnpaidDebitDate, now)
            )
        }
    }

    fun observeAllCustomers(): Flow<List<Customer>> = customerDao.observeAll()

    suspend fun getCustomerById(customerId: Long): Customer? = customerDao.getById(customerId)

    fun observeTotalBaki(): Flow<Double> {
        return ledgerDao.observeAll().map { entries ->
            entries.sumOf { if (it.type == EntryType.BAKI) it.amount else -it.amount }
        }
    }

    fun observeJomaInRange(startMillis: Long, endMillis: Long): Flow<Double> =
        ledgerDao.observeJomaSumInRange(startMillis, endMillis)

    fun observeCashJomaInRange(startMillis: Long, endMillis: Long): Flow<Double> =
        ledgerDao.observeCashJomaSumInRange(startMillis, endMillis)

    suspend fun getOverdueCustomersSnapshot(nowMillis: Long = System.currentTimeMillis()): List<CustomerSummary> {
        val customers = customerDao.getAllOnce()
        val entriesByCustomer = ledgerDao.getAllOnce().groupBy { it.customerId }
        return customers.mapNotNull { customer ->
            val calc = LedgerCalculator.compute(
                entriesByCustomer[customer.id].orEmpty().map {
                    LedgerCalculator.RawItem(
                        item = it,
                        date = it.date,
                        isDebit = it.type == EntryType.BAKI,
                        amount = it.amount
                    )
                }
            )
            if (LedgerCalculator.isOverdue30Days(calc.oldestUnpaidDebitDate, nowMillis)) {
                CustomerSummary(
                    customer = customer,
                    totalBaki = calc.totalBalance,
                    oldestUnpaidDate = calc.oldestUnpaidDebitDate,
                    isOverdue30Days = true,
                    overdueDays = LedgerCalculator.daysSince(calc.oldestUnpaidDebitDate, nowMillis)
                )
            } else {
                null
            }
        }
    }

    suspend fun addCustomer(name: String, phone: String, village: String): Long {
        return customerDao.insert(
            Customer(
                name = name.trim(),
                phone = phone.trim(),
                village = village.trim()
            )
        )
    }

    suspend fun updateCustomer(customer: Customer) {
        customerDao.update(
            customer.copy(
                name = customer.name.trim(),
                phone = customer.phone.trim(),
                village = customer.village.trim()
            )
        )
    }

    suspend fun deleteCustomer(customer: Customer) {
        customerDao.delete(customer)
    }

    suspend fun findMatchingCustomer(name: String, village: String): Customer? {
        val trimmedName = name.trim()
        val trimmedVillage = village.trim()
        if (trimmedName.isBlank()) return null
        if (trimmedVillage.isNotBlank()) {
            customerDao.findByNameAndVillage(trimmedName, trimmedVillage)?.let { return it }
        }
        return if (trimmedVillage.isBlank()) customerDao.findByName(trimmedName) else null
    }

    suspend fun addLedgerEntry(
        customerId: Long,
        date: Long,
        type: EntryType,
        amount: Double,
        description: String,
        paymentMethod: PaymentMethod
    ): Long {
        return ledgerDao.insert(
            LedgerEntry(
                customerId = customerId,
                date = date,
                type = type,
                amount = amount,
                description = description.trim(),
                paymentMethod = paymentMethod
            )
        )
    }

    suspend fun updateLedgerEntry(entry: LedgerEntry) {
        ledgerDao.update(entry.copy(description = entry.description.trim()))
    }

    suspend fun deleteLedgerEntry(entry: LedgerEntry) {
        ledgerDao.delete(entry)
    }

    suspend fun saveVoiceEntry(
        name: String,
        village: String,
        phone: String,
        amount: Double,
        type: EntryType,
        date: Long,
        description: String
    ): Long {
        return database.withTransaction {
            val existing = findMatchingCustomer(name, village)
            val customerId = existing?.id ?: customerDao.insert(
                Customer(
                    name = name.trim(),
                    phone = phone.trim(),
                    village = village.trim()
                )
            )
            ledgerDao.insert(
                LedgerEntry(
                    customerId = customerId,
                    date = date,
                    type = type,
                    amount = amount,
                    description = description.trim().ifBlank { "ভয়েস এন্ট্রি" },
                    paymentMethod = PaymentMethod.CASH
                )
            )
            customerId
        }
    }
}
