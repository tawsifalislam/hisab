package com.hisab.app.data.repository

import androidx.room.withTransaction
import com.hisab.app.data.local.HisabDatabase
import com.hisab.app.data.local.entity.Customer
import com.hisab.app.data.local.entity.EntryType
import com.hisab.app.data.local.entity.LedgerEntry
import com.hisab.app.data.local.entity.PaymentMethod
import com.hisab.app.data.local.entity.SyncTombstone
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

class CustomerRepository(private val database: HisabDatabase, private val ownerId: String) {
    private val customerDao = database.customerDao()
    private val ledgerDao = database.ledgerDao()
    private val tombstoneDao = database.syncTombstoneDao()

    fun observeCustomerSummaries(): Flow<List<CustomerSummary>> {
        return combine(customerDao.observeAll(ownerId), ledgerDao.observeAll(ownerId)) { customers, allEntries ->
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
            customerDao.observeById(customerId, ownerId),
            ledgerDao.observeForCustomer(customerId, ownerId)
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

    fun observeAllCustomers(): Flow<List<Customer>> = customerDao.observeAll(ownerId)

    fun observeAllLedgerEntries(): Flow<List<LedgerEntry>> = ledgerDao.observeAll(ownerId)

    suspend fun getCustomerById(customerId: Long): Customer? = customerDao.getById(customerId, ownerId)

    fun observeTotalBaki(): Flow<Double> {
        return ledgerDao.observeAll(ownerId).map { entries ->
            entries.sumOf { if (it.type == EntryType.BAKI) it.amount else -it.amount }
        }
    }

    fun observeJomaInRange(startMillis: Long, endMillis: Long): Flow<Double> =
        ledgerDao.observeJomaSumInRange(startMillis, endMillis, ownerId)

    fun observeCashJomaInRange(startMillis: Long, endMillis: Long): Flow<Double> =
        ledgerDao.observeCashJomaSumInRange(startMillis, endMillis, ownerId)

    suspend fun getOverdueCustomersSnapshot(nowMillis: Long = System.currentTimeMillis()): List<CustomerSummary> {
        val customers = customerDao.getAllOnce(ownerId)
        val entriesByCustomer = ledgerDao.getAllOnce(ownerId).groupBy { it.customerId }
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
                village = village.trim(),
                ownerId = ownerId
            )
        )
    }

    suspend fun updateCustomer(customer: Customer) {
        customerDao.update(
            customer.copy(
                name = customer.name.trim(),
                phone = customer.phone.trim(),
                village = customer.village.trim(),
                ownerId = ownerId,
                updatedAt = System.currentTimeMillis()
            )
            , ownerId
        )
    }

    suspend fun deleteCustomer(customer: Customer) {
        database.withTransaction {
            val stored = customerDao.getById(customer.id, ownerId) ?: return@withTransaction
            ledgerDao.getForCustomerOnce(stored.id, ownerId).forEach {
                tombstoneDao.insert(SyncTombstone(ownerId, "baki_ledger_entries", it.syncId))
            }
            tombstoneDao.insert(SyncTombstone(ownerId, "customers", stored.syncId))
            customerDao.deleteById(stored.id, ownerId)
        }
    }

    suspend fun findMatchingCustomer(name: String, village: String): Customer? {
        val trimmedName = name.trim()
        val trimmedVillage = village.trim()
        if (trimmedName.isBlank()) return null
        if (trimmedVillage.isNotBlank()) {
            customerDao.findByNameAndVillage(trimmedName, trimmedVillage, ownerId)?.let { return it }
        }
        return if (trimmedVillage.isBlank()) customerDao.findByName(trimmedName, ownerId) else null
    }

    suspend fun addLedgerEntry(
        customerId: Long,
        date: Long,
        type: EntryType,
        amount: Double,
        description: String,
        product: String? = null,
        paymentMethod: PaymentMethod
    ): Long {
        require(customerDao.getById(customerId, ownerId) != null) {
            "Customer does not belong to the active account."
        }
        return ledgerDao.insert(
            LedgerEntry(
                customerId = customerId,
                date = date,
                type = type,
                amount = amount,
                description = description.trim(),
                product = product?.trim()?.takeIf { it.isNotEmpty() },
                paymentMethod = paymentMethod,
                ownerId = ownerId
            )
        )
    }

    suspend fun updateLedgerEntry(entry: LedgerEntry) {
        ledgerDao.update(
            entry.copy(
                description = entry.description.trim(),
                product = entry.product?.trim()?.takeIf { it.isNotEmpty() },
                ownerId = ownerId
            ),
            ownerId
        )
    }

    suspend fun deleteLedgerEntry(entry: LedgerEntry) {
        val stored = ledgerDao.getById(entry.id, ownerId) ?: return
        tombstoneDao.insert(SyncTombstone(ownerId, "baki_ledger_entries", stored.syncId))
        ledgerDao.deleteById(stored.id, ownerId)
    }

    suspend fun saveVoiceEntry(
        name: String,
        village: String,
        phone: String,
        amount: Double,
        type: EntryType,
        date: Long,
        description: String,
        product: String = ""
    ): Long {
        return database.withTransaction {
            val existing = findMatchingCustomer(name, village)
            val customerId = existing?.id ?: customerDao.insert(
                Customer(
                    name = name.trim(),
                    phone = phone.trim(),
                    village = village.trim(),
                    ownerId = ownerId
                )
            )
            ledgerDao.insert(
                LedgerEntry(
                    customerId = customerId,
                    date = date,
                    type = type,
                    amount = amount,
                    description = description.trim().ifBlank { "ভয়েস এন্ট্রি" },
                    product = product.trim().takeIf { it.isNotEmpty() },
                    paymentMethod = PaymentMethod.CASH,
                    ownerId = ownerId
                )
            )
            customerId
        }

        suspend fun transferLocalDataToAccount() {
            database.withTransaction {
                customerDao.transferOwner("local", ownerId)
                ledgerDao.transferOwner("local", ownerId)
            }
        }
    }
}
