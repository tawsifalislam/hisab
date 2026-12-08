package com.hisab.app.data.repository

import com.hisab.app.data.local.HisabDatabase
import com.hisab.app.data.local.entity.PaymentMethod
import com.hisab.app.data.local.entity.Supplier
import com.hisab.app.data.local.entity.SupplierEntry
import com.hisab.app.data.local.entity.SupplierEntryType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

data class SupplierSummary(
    val supplier: Supplier,
    val totalDena: Double
)

data class SupplierEntryWithBalance(
    val entry: SupplierEntry,
    val runningBalance: Double
)

data class SupplierLedgerDetail(
    val supplier: Supplier?,
    val entries: List<SupplierEntryWithBalance>,
    val totalDena: Double
)

class SupplierRepository(database: HisabDatabase) {
    private val supplierDao = database.supplierDao()
    private val entryDao = database.supplierEntryDao()

    fun observeSupplierSummaries(): Flow<List<SupplierSummary>> {
        return combine(supplierDao.observeAll(), entryDao.observeAll()) { suppliers, entries ->
            val grouped = entries.groupBy { it.supplierId }
            suppliers.map { supplier ->
                val supplierEntries = grouped[supplier.id].orEmpty()
                val totalDena = supplierEntries.sumOf {
                    if (it.type == SupplierEntryType.DENA) it.amount else -it.amount
                }
                SupplierSummary(supplier = supplier, totalDena = totalDena)
            }
        }
    }

    fun observeSupplierDetail(supplierId: Long): Flow<SupplierLedgerDetail> {
        return combine(
            supplierDao.observeById(supplierId),
            entryDao.observeForSupplier(supplierId)
        ) { supplier, entries ->
            val calc = LedgerCalculator.compute(
                entries.map {
                    LedgerCalculator.RawItem(
                        item = it,
                        date = it.date,
                        isDebit = it.type == SupplierEntryType.DENA,
                        amount = it.amount
                    )
                }
            )
            SupplierLedgerDetail(
                supplier = supplier,
                entries = calc.runningItems.map { SupplierEntryWithBalance(it.item, it.runningBalance) },
                totalDena = calc.totalBalance
            )
        }
    }

    fun observeTotalDena(): Flow<Double> {
        return entryDao.observeAll().map { entries ->
            entries.sumOf { if (it.type == SupplierEntryType.DENA) it.amount else -it.amount }
        }
    }

    suspend fun addSupplier(name: String, phone: String, village: String): Long {
        return supplierDao.insert(
            Supplier(
                name = name.trim(),
                phone = phone.trim(),
                village = village.trim()
            )
        )
    }

    suspend fun updateSupplier(supplier: Supplier) {
        supplierDao.update(
            supplier.copy(
                name = supplier.name.trim(),
                phone = supplier.phone.trim(),
                village = supplier.village.trim()
            )
        )
    }

    suspend fun deleteSupplier(supplier: Supplier) {
        supplierDao.delete(supplier)
    }

    suspend fun addEntry(
        supplierId: Long,
        date: Long,
        type: SupplierEntryType,
        amount: Double,
        description: String,
        paymentMethod: PaymentMethod
    ): Long {
        return entryDao.insert(
            SupplierEntry(
                supplierId = supplierId,
                date = date,
                type = type,
                amount = amount,
                description = description.trim(),
                paymentMethod = paymentMethod
            )
        )
    }

    suspend fun updateEntry(entry: SupplierEntry) {
        entryDao.update(entry.copy(description = entry.description.trim()))
    }

    suspend fun deleteEntry(entry: SupplierEntry) {
        entryDao.delete(entry)
    }
}
