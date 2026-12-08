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

    @Query("SELECT * FROM cash_sessions ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<CashSession>>

    @Query("SELECT * FROM cash_sessions WHERE date >= :startMillis AND date < :endMillis ORDER BY id DESC LIMIT 1")
    suspend fun getLatestForDay(startMillis: Long, endMillis: Long): CashSession?
}
