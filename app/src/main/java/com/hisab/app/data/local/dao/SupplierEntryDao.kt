package com.hisab.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hisab.app.data.local.entity.SupplierEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface SupplierEntryDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: SupplierEntry): Long

    @Query("UPDATE supplier_entries SET supplierId=:supplierId, date=:date, type=:type, amount=:amount, description=:description, paymentMethod=:paymentMethod, syncId=:syncId, updatedAt=:updatedAt WHERE id=:id AND ownerId=:ownerId")
    suspend fun updateOwned(id: Long, ownerId: String, supplierId: Long, date: Long, type: com.hisab.app.data.local.entity.SupplierEntryType, amount: Double, description: String, paymentMethod: com.hisab.app.data.local.entity.PaymentMethod, syncId: String, updatedAt: Long)

    suspend fun update(entry: SupplierEntry, ownerId: String) =
        updateOwned(entry.id, ownerId, entry.supplierId, entry.date, entry.type, entry.amount, entry.description, entry.paymentMethod, entry.syncId, System.currentTimeMillis())

    @Query("DELETE FROM supplier_entries WHERE id=:id AND ownerId=:ownerId")
    suspend fun deleteById(id: Long, ownerId: String)

    @Query("DELETE FROM supplier_entries WHERE ownerId=:ownerId")
    suspend fun deleteForOwner(ownerId: String)

    @Query("SELECT * FROM supplier_entries WHERE ownerId=:ownerId ORDER BY date ASC, id ASC")
    fun observeAll(ownerId: String): Flow<List<SupplierEntry>>

    @Query("SELECT * FROM supplier_entries WHERE ownerId=:ownerId ORDER BY date ASC, id ASC")
    suspend fun getAllOnce(ownerId: String): List<SupplierEntry>

    @Query("SELECT * FROM supplier_entries WHERE ownerId=:ownerId AND supplierId=:supplierId ORDER BY date ASC, id ASC")
    fun observeForSupplier(supplierId: Long, ownerId: String): Flow<List<SupplierEntry>>

    @Query("UPDATE supplier_entries SET ownerId=:newOwnerId WHERE ownerId=:oldOwnerId")
    suspend fun transferOwner(oldOwnerId: String, newOwnerId: String)
}
