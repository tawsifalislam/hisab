package com.hisab.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hisab.app.data.local.entity.Customer
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(customer: Customer): Long

    @Update
    suspend fun update(customer: Customer)

    @Delete
    suspend fun delete(customer: Customer)

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun getById(id: Long): Customer?

    @Query("SELECT * FROM customers WHERE id = :id")
    fun observeById(id: Long): Flow<Customer?>

    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<Customer>>

    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllOnce(): List<Customer>

    @Query("SELECT * FROM customers WHERE TRIM(LOWER(name)) = TRIM(LOWER(:name)) AND TRIM(LOWER(village)) = TRIM(LOWER(:village)) LIMIT 1")
    suspend fun findByNameAndVillage(name: String, village: String): Customer?

    @Query("SELECT * FROM customers WHERE TRIM(LOWER(name)) = TRIM(LOWER(:name)) LIMIT 1")
    suspend fun findByName(name: String): Customer?
}
