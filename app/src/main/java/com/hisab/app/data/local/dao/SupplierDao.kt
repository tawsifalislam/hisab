package com.hisab.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hisab.app.data.local.entity.Supplier
import kotlinx.coroutines.flow.Flow

@Dao
interface SupplierDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(supplier: Supplier): Long

    @Query("UPDATE suppliers SET name=:name, phone=:phone, village=:village, createdAt=:createdAt, syncId=:syncId, updatedAt=:updatedAt WHERE id=:id AND ownerId=:ownerId")
    suspend fun updateOwned(id: Long, ownerId: String, name: String, phone: String, village: String, createdAt: Long, syncId: String, updatedAt: Long)

    suspend fun update(supplier: Supplier, ownerId: String) =
        updateOwned(supplier.id, ownerId, supplier.name, supplier.phone, supplier.village, supplier.createdAt, supplier.syncId, System.currentTimeMillis())

    @Query("DELETE FROM suppliers WHERE id=:id AND ownerId=:ownerId")
    suspend fun deleteById(id: Long, ownerId: String)

    @Query("DELETE FROM suppliers WHERE ownerId=:ownerId")
    suspend fun deleteForOwner(ownerId: String)

    @Query("SELECT * FROM suppliers WHERE id=:id AND ownerId=:ownerId")
    suspend fun getById(id: Long, ownerId: String): Supplier?

    @Query("SELECT * FROM suppliers WHERE id=:id AND ownerId=:ownerId")
    fun observeById(id: Long, ownerId: String): Flow<Supplier?>

    @Query("SELECT * FROM suppliers WHERE ownerId=:ownerId ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(ownerId: String): Flow<List<Supplier>>

    @Query("SELECT * FROM suppliers WHERE ownerId=:ownerId ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllOnce(ownerId: String): List<Supplier>

    @Query("UPDATE suppliers SET ownerId=:newOwnerId WHERE ownerId=:oldOwnerId")
    suspend fun transferOwner(oldOwnerId: String, newOwnerId: String)
}
