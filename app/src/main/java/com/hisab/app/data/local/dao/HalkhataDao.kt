package com.hisab.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hisab.app.data.local.entity.HalkhataEvent
import kotlinx.coroutines.flow.Flow

@Dao
interface HalkhataDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: HalkhataEvent): Long

    @Query("UPDATE halkhata_events SET date=:date, discountPercent=:discountPercent, carryForward=:carryForward, note=:note, syncId=:syncId, updatedAt=:updatedAt WHERE id=:id AND ownerId=:ownerId")
    suspend fun updateOwned(id: Long, ownerId: String, date: Long, discountPercent: Double, carryForward: Boolean, note: String, syncId: String, updatedAt: Long)

    suspend fun update(event: HalkhataEvent, ownerId: String) =
        updateOwned(event.id, ownerId, event.date, event.discountPercent, event.carryForward, event.note, event.syncId, System.currentTimeMillis())

    @Query("DELETE FROM halkhata_events WHERE id=:id AND ownerId=:ownerId")
    suspend fun deleteById(id: Long, ownerId: String)

    @Query("SELECT * FROM halkhata_events WHERE ownerId=:ownerId ORDER BY date DESC, id DESC")
    fun observeAll(ownerId: String): Flow<List<HalkhataEvent>>

    @Query("SELECT * FROM halkhata_events WHERE ownerId=:ownerId ORDER BY date DESC, id DESC LIMIT 1")
    fun observeLatest(ownerId: String): Flow<HalkhataEvent?>

    @Query("SELECT * FROM halkhata_events WHERE ownerId=:ownerId")
    suspend fun getAllOnce(ownerId: String): List<HalkhataEvent>

    @Query("DELETE FROM halkhata_events WHERE ownerId=:ownerId")
    suspend fun deleteForOwner(ownerId: String)

    @Query("UPDATE halkhata_events SET ownerId=:newOwnerId WHERE ownerId=:oldOwnerId")
    suspend fun transferOwner(oldOwnerId: String, newOwnerId: String)
}
