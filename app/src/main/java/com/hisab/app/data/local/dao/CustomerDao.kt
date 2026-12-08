package com.hisab.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hisab.app.data.local.entity.Customer
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(customer: Customer): Long

    @Query("UPDATE customers SET name=:name, phone=:phone, village=:village, createdAt=:createdAt, syncId=:syncId, updatedAt=:updatedAt WHERE id=:id AND ownerId=:ownerId")
    suspend fun updateOwned(id: Long, ownerId: String, name: String, phone: String, village: String, createdAt: Long, syncId: String, updatedAt: Long)

    suspend fun update(customer: Customer, ownerId: String) =
        updateOwned(customer.id, ownerId, customer.name, customer.phone, customer.village, customer.createdAt, customer.syncId, System.currentTimeMillis())

    @Query("DELETE FROM customers WHERE id=:id AND ownerId=:ownerId")
    suspend fun deleteById(id: Long, ownerId: String)

    @Query("SELECT * FROM customers WHERE id=:id AND ownerId=:ownerId")
    suspend fun getById(id: Long, ownerId: String): Customer?

    @Query("SELECT * FROM customers WHERE id=:id AND ownerId=:ownerId")
    fun observeById(id: Long, ownerId: String): Flow<Customer?>

    @Query("SELECT * FROM customers WHERE ownerId=:ownerId ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(ownerId: String): Flow<List<Customer>>

    @Query("SELECT * FROM customers WHERE ownerId=:ownerId ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllOnce(ownerId: String): List<Customer>

    @Query("SELECT * FROM customers WHERE ownerId=:ownerId AND TRIM(LOWER(name))=TRIM(LOWER(:name)) AND TRIM(LOWER(village))=TRIM(LOWER(:village)) LIMIT 1")
    suspend fun findByNameAndVillage(name: String, village: String, ownerId: String): Customer?

    @Query("SELECT * FROM customers WHERE ownerId=:ownerId AND TRIM(LOWER(name))=TRIM(LOWER(:name)) LIMIT 1")
    suspend fun findByName(name: String, ownerId: String): Customer?

    @Query("UPDATE customers SET ownerId=:newOwnerId WHERE ownerId=:oldOwnerId")
    suspend fun transferOwner(oldOwnerId: String, newOwnerId: String)

    @Query("DELETE FROM customers WHERE ownerId=:ownerId")
    suspend fun deleteForOwner(ownerId: String)
}
