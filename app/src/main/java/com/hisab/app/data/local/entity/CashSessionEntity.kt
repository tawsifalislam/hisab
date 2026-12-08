package com.hisab.app.data.local.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey
import androidx.room.Index
import java.util.UUID

@Entity(tableName = "cash_sessions", indices = [Index("ownerId")])
data class CashSession(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: Long,
    val expectedCash: Double,
    val actualCash: Double,
    @ColumnInfo(defaultValue = "'local'") val ownerId: String = "local",
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis()
)
