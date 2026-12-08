package com.hisab.app.data.repository

import androidx.room.withTransaction
import com.hisab.app.data.local.HisabDatabase
import com.hisab.app.data.local.entity.PaymentMethod
import com.hisab.app.data.local.entity.Supplier
import com.hisab.app.data.local.entity.SupplierEntry
import com.hisab.app.data.local.entity.SupplierEntryType
import com.hisab.app.data.local.entity.SyncTombstone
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

class SupplierRepository(private val database: HisabDatabase, private val ownerId: String) {
    private val supplierDao = database.supplierDao()
    private val entryDao = database.supplierEntryDao()
    private val tombstoneDao = database.syncTombstoneDao()

    fun observeSupplierSummaries(): Flow<List<SupplierSummary>> {
        return combine(supplierDao.observeAll(ownerId), entryDao.observeAll(ownerId)) { suppliers, entries ->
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
            supplierDao.observeById(supplierId, ownerId),
            entryDao.observeForSupplier(supplierId, ownerId)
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
        return entryDao.observeAll(ownerId).map { entries ->
            entries.sumOf { if (it.type == SupplierEntryType.DENA) it.amount else -it.amount }
        }
    }

    suspend fun addSupplier(name: String, phone: String, village: String): Long {
        return supplierDao.insert(
            Supplier(
                name = name.trim(),
                phone = phone.trim(),
                village = village.trim(),
                ownerId = ownerId
            )
        )
    }

    suspend fun updateSupplier(supplier: Supplier) {
        supplierDao.update(
            supplier.copy(
                name = supplier.name.trim(),
                phone = supplier.phone.trim(),
                village = supplier.village.trim(),
                ownerId = ownerId,
                updatedAt = System.currentTimeMillis()
            )
            , ownerId
        )
    }

    suspend fun deleteSupplier(supplier: Supplier) {
        database.withTransaction {
            val stored = supplierDao.getById(supplier.id, ownerId) ?: return@withTransaction
            entryDao.getAllOnce(ownerId).filter { it.supplierId == stored.id }.forEach {
                tombstoneDao.insert(SyncTombstone(ownerId, "dena_entries", it.syncId))
            }
            tombstoneDao.insert(SyncTombstone(ownerId, "suppliers", stored.syncId))
            supplierDao.deleteById(stored.id, ownerId)
        }
    }

    suspend fun addEntry(
        supplierId: Long,
        date: Long,
        type: SupplierEntryType,
        amount: Double,
        description: String,
        paymentMethod: PaymentMethod
    ): Long {
        require(supplierDao.getById(supplierId, ownerId) != null) {
            "Supplier does not belong to the active account."
        }
        return entryDao.insert(
            SupplierEntry(
                supplierId = supplierId,
                date = date,
                type = type,
                amount = amount,
                description = description.trim(),
                paymentMethod = paymentMethod,
                ownerId = ownerId
            )
        )
    }

    suspend fun updateEntry(entry: SupplierEntry) {
        entryDao.update(entry.copy(description = entry.description.trim(), ownerId = ownerId), ownerId)
    }

    suspend fun deleteEntry(entry: SupplierEntry) {
        val stored = entryDao.getAllOnce(ownerId).firstOrNull { it.id == entry.id } ?: return
        tombstoneDao.insert(SyncTombstone(ownerId, "dena_entries", stored.syncId))
        entryDao.deleteById(stored.id, ownerId)
    }
}
