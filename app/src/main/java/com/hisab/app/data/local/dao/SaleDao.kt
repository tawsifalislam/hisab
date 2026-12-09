package com.hisab.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hisab.app.data.local.entity.Sale
import kotlinx.coroutines.flow.Flow

@Dao
interface SaleDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(sale: Sale): Long

    @Query("UPDATE sales SET date=:date, amount=:amount, isBaki=:isBaki, customerId=:customerId, description=:description, product=:product, syncId=:syncId, updatedAt=:updatedAt WHERE id=:id AND ownerId=:ownerId")
    suspend fun updateOwned(id: Long, ownerId: String, date: Long, amount: Double, isBaki: Boolean, customerId: Long?, description: String, product: String?, syncId: String, updatedAt: Long)

    suspend fun update(sale: Sale, ownerId: String) =
        updateOwned(sale.id, ownerId, sale.date, sale.amount, sale.isBaki, sale.customerId, sale.description, sale.product, sale.syncId, System.currentTimeMillis())

    @Query("DELETE FROM sales WHERE id=:id AND ownerId=:ownerId")
    suspend fun deleteById(id: Long, ownerId: String)

    @Query("DELETE FROM sales WHERE ownerId=:ownerId")
    suspend fun deleteForOwner(ownerId: String)

    @Query("SELECT * FROM sales WHERE ownerId=:ownerId ORDER BY date DESC, id DESC")
    fun observeAll(ownerId: String): Flow<List<Sale>>

    @Query("SELECT * FROM sales WHERE ownerId=:ownerId ORDER BY date DESC, id DESC")
    suspend fun getAllOnce(ownerId: String): List<Sale>

    @Query("SELECT * FROM sales WHERE ownerId=:ownerId AND date>=:startMillis AND date<:endMillis ORDER BY date DESC, id DESC")
    fun observeInRange(startMillis: Long, endMillis: Long, ownerId: String): Flow<List<Sale>>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM sales WHERE ownerId=:ownerId AND date>=:startMillis AND date<:endMillis")
    fun observeTotalSalesInRange(startMillis: Long, endMillis: Long, ownerId: String): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM sales WHERE ownerId=:ownerId AND isBaki=0 AND date>=:startMillis AND date<:endMillis")
    fun observeCashSalesInRange(startMillis: Long, endMillis: Long, ownerId: String): Flow<Double>

    @Query("UPDATE sales SET ownerId=:newOwnerId WHERE ownerId=:oldOwnerId")
    suspend fun transferOwner(oldOwnerId: String, newOwnerId: String)
}
