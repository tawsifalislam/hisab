package com.hisab.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cash_sessions")
data class CashSession(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: Long,
    val expectedCash: Double,
    val actualCash: Double
)
