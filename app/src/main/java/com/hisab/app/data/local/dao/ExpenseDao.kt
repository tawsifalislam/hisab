package com.hisab.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hisab.app.data.local.entity.Expense
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(expense: Expense): Long

    @Query("UPDATE expenses SET date=:date, amount=:amount, description=:description, category=:category, syncId=:syncId, updatedAt=:updatedAt WHERE id=:id AND ownerId=:ownerId")
    suspend fun updateOwned(id: Long, ownerId: String, date: Long, amount: Double, description: String, category: com.hisab.app.data.local.entity.ExpenseCategory, syncId: String, updatedAt: Long)

    suspend fun update(expense: Expense, ownerId: String) =
        updateOwned(expense.id, ownerId, expense.date, expense.amount, expense.description, expense.category, expense.syncId, System.currentTimeMillis())

    @Query("DELETE FROM expenses WHERE id=:id AND ownerId=:ownerId")
    suspend fun deleteById(id: Long, ownerId: String)

    @Query("DELETE FROM expenses WHERE ownerId=:ownerId")
    suspend fun deleteForOwner(ownerId: String)

    @Query("SELECT * FROM expenses WHERE ownerId=:ownerId ORDER BY date DESC, id DESC")
    fun observeAll(ownerId: String): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE ownerId=:ownerId ORDER BY date DESC, id DESC")
    suspend fun getAllOnce(ownerId: String): List<Expense>

    @Query("SELECT * FROM expenses WHERE ownerId=:ownerId AND date>=:startMillis AND date<:endMillis ORDER BY date DESC, id DESC")
    fun observeInRange(startMillis: Long, endMillis: Long, ownerId: String): Flow<List<Expense>>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE ownerId=:ownerId AND date>=:startMillis AND date<:endMillis")
    fun observeTotalExpensesInRange(startMillis: Long, endMillis: Long, ownerId: String): Flow<Double>

    @Query("UPDATE expenses SET ownerId=:newOwnerId WHERE ownerId=:oldOwnerId")
    suspend fun transferOwner(oldOwnerId: String, newOwnerId: String)
}
