package com.hisab.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hisab.app.data.local.entity.LedgerEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface LedgerDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: LedgerEntry): Long

    @Update
    suspend fun update(entry: LedgerEntry)

    @Delete
    suspend fun delete(entry: LedgerEntry)

    @Query("DELETE FROM ledger_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM ledger_entries WHERE id = :id")
    suspend fun getById(id: Long): LedgerEntry?

    @Query("SELECT * FROM ledger_entries ORDER BY date ASC, id ASC")
    fun observeAll(): Flow<List<LedgerEntry>>

    @Query("SELECT * FROM ledger_entries ORDER BY date ASC, id ASC")
    suspend fun getAllOnce(): List<LedgerEntry>

    @Query("SELECT * FROM ledger_entries WHERE customerId = :customerId ORDER BY date ASC, id ASC")
    fun observeForCustomer(customerId: Long): Flow<List<LedgerEntry>>

    @Query("SELECT * FROM ledger_entries WHERE customerId = :customerId ORDER BY date ASC, id ASC")
    suspend fun getForCustomerOnce(customerId: Long): List<LedgerEntry>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM ledger_entries WHERE type = 'JOMA' AND date >= :startMillis AND date < :endMillis")
    fun observeJomaSumInRange(startMillis: Long, endMillis: Long): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM ledger_entries WHERE type = 'JOMA' AND paymentMethod = 'CASH' AND date >= :startMillis AND date < :endMillis")
    fun observeCashJomaSumInRange(startMillis: Long, endMillis: Long): Flow<Double>
}
