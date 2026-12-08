package com.hisab.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hisab.app.data.local.entity.Sale
import kotlinx.coroutines.flow.Flow

@Dao
interface SaleDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(sale: Sale): Long

    @Update
    suspend fun update(sale: Sale)

    @Delete
    suspend fun delete(sale: Sale)

    @Query("SELECT * FROM sales ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<Sale>>

    @Query("SELECT * FROM sales WHERE date >= :startMillis AND date < :endMillis ORDER BY date DESC, id DESC")
    fun observeInRange(startMillis: Long, endMillis: Long): Flow<List<Sale>>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM sales WHERE date >= :startMillis AND date < :endMillis")
    fun observeTotalSalesInRange(startMillis: Long, endMillis: Long): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM sales WHERE isBaki = 0 AND date >= :startMillis AND date < :endMillis")
    fun observeCashSalesInRange(startMillis: Long, endMillis: Long): Flow<Double>
}
