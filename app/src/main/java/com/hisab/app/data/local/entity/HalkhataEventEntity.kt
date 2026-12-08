package com.hisab.app.data.local.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey
import androidx.room.Index
import java.util.UUID

@Entity(tableName = "halkhata_events", indices = [Index("ownerId")])
data class HalkhataEvent(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: Long,
    val discountPercent: Double,
    val carryForward: Boolean,
    val note: String,
    @ColumnInfo(defaultValue = "'local'") val ownerId: String = "local",
    @ColumnInfo(defaultValue = "''") val syncId: String = UUID.randomUUID().toString(),
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis()
)
