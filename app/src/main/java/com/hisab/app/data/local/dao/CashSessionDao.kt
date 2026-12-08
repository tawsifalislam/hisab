package com.hisab.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hisab.app.data.local.entity.CashSession
import kotlinx.coroutines.flow.Flow

@Dao
interface CashSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: CashSession): Long

    @Query("SELECT * FROM cash_sessions WHERE ownerId=:ownerId ORDER BY date DESC, id DESC")
    fun observeAll(ownerId: String): Flow<List<CashSession>>

    @Query("SELECT * FROM cash_sessions WHERE ownerId=:ownerId ORDER BY date DESC, id DESC")
    suspend fun getAllOnce(ownerId: String): List<CashSession>

    @Query("SELECT * FROM cash_sessions WHERE ownerId=:ownerId AND date>=:startMillis AND date<:endMillis ORDER BY id DESC LIMIT 1")
    suspend fun getLatestForDay(startMillis: Long, endMillis: Long, ownerId: String): CashSession?

    @Query("DELETE FROM cash_sessions WHERE ownerId=:ownerId")
    suspend fun deleteForOwner(ownerId: String)

    @Query("UPDATE cash_sessions SET ownerId=:newOwnerId WHERE ownerId=:oldOwnerId")
    suspend fun transferOwner(oldOwnerId: String, newOwnerId: String)
}
