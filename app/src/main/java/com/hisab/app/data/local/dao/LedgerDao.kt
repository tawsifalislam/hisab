package com.hisab.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hisab.app.data.local.entity.LedgerEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: LedgerEntry): Long

    @Query("UPDATE ledger_entries SET customerId=:customerId, date=:date, type=:type, amount=:amount, description=:description, product=:product, paymentMethod=:paymentMethod, syncId=:syncId, updatedAt=:updatedAt WHERE id=:id AND ownerId=:ownerId")
    suspend fun updateOwned(id: Long, ownerId: String, customerId: Long, date: Long, type: com.hisab.app.data.local.entity.EntryType, amount: Double, description: String, product: String?, paymentMethod: com.hisab.app.data.local.entity.PaymentMethod, syncId: String, updatedAt: Long)

    suspend fun update(entry: LedgerEntry, ownerId: String) =
        updateOwned(entry.id, ownerId, entry.customerId, entry.date, entry.type, entry.amount, entry.description, entry.product, entry.paymentMethod, entry.syncId, System.currentTimeMillis())

    @Query("DELETE FROM ledger_entries WHERE id=:id AND ownerId=:ownerId")
    suspend fun deleteById(id: Long, ownerId: String)

    @Query("DELETE FROM ledger_entries WHERE ownerId=:ownerId")
    suspend fun deleteForOwner(ownerId: String)

    @Query("SELECT * FROM ledger_entries WHERE id=:id AND ownerId=:ownerId")
    suspend fun getById(id: Long, ownerId: String): LedgerEntry?

    @Query("SELECT * FROM ledger_entries WHERE ownerId=:ownerId ORDER BY date ASC, id ASC")
    fun observeAll(ownerId: String): Flow<List<LedgerEntry>>

    @Query("SELECT * FROM ledger_entries WHERE ownerId=:ownerId ORDER BY date ASC, id ASC")
    suspend fun getAllOnce(ownerId: String): List<LedgerEntry>

    @Query("SELECT * FROM ledger_entries WHERE ownerId=:ownerId AND customerId=:customerId ORDER BY date ASC, id ASC")
    fun observeForCustomer(customerId: Long, ownerId: String): Flow<List<LedgerEntry>>

    @Query("SELECT * FROM ledger_entries WHERE ownerId=:ownerId AND customerId=:customerId ORDER BY date ASC, id ASC")
    suspend fun getForCustomerOnce(customerId: Long, ownerId: String): List<LedgerEntry>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM ledger_entries WHERE ownerId=:ownerId AND type='JOMA' AND date>=:startMillis AND date<:endMillis")
    fun observeJomaSumInRange(startMillis: Long, endMillis: Long, ownerId: String): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM ledger_entries WHERE ownerId=:ownerId AND type='JOMA' AND paymentMethod='CASH' AND date>=:startMillis AND date<:endMillis")
    fun observeCashJomaSumInRange(startMillis: Long, endMillis: Long, ownerId: String): Flow<Double>

    @Query("UPDATE ledger_entries SET ownerId=:newOwnerId WHERE ownerId=:oldOwnerId")
    suspend fun transferOwner(oldOwnerId: String, newOwnerId: String)
}
