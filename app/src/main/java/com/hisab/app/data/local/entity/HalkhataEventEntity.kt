package com.hisab.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "halkhata_events")
data class HalkhataEvent(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: Long,
    val discountPercent: Double,
    val carryForward: Boolean,
    val note: String
)
