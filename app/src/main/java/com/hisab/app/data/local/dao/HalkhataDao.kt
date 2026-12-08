package com.hisab.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hisab.app.data.local.entity.HalkhataEvent
import kotlinx.coroutines.flow.Flow

@Dao
interface HalkhataDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: HalkhataEvent): Long

    @Update
    suspend fun update(event: HalkhataEvent)

    @Delete
    suspend fun delete(event: HalkhataEvent)

    @Query("SELECT * FROM halkhata_events ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<HalkhataEvent>>

    @Query("SELECT * FROM halkhata_events ORDER BY date DESC, id DESC LIMIT 1")
    fun observeLatest(): Flow<HalkhataEvent?>
}
