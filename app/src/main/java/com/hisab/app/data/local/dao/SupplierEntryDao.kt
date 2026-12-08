package com.hisab.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hisab.app.data.local.entity.SupplierEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface SupplierEntryDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: SupplierEntry): Long

    @Update
    suspend fun update(entry: SupplierEntry)

    @Delete
    suspend fun delete(entry: SupplierEntry)

    @Query("DELETE FROM supplier_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM supplier_entries ORDER BY date ASC, id ASC")
    fun observeAll(): Flow<List<SupplierEntry>>

    @Query("SELECT * FROM supplier_entries WHERE supplierId = :supplierId ORDER BY date ASC, id ASC")
    fun observeForSupplier(supplierId: Long): Flow<List<SupplierEntry>>
}
