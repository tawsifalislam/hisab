package com.hisab.app.data.local.entity

import androidx.room.Entity

@Entity(tableName = "sync_tombstones", primaryKeys = ["ownerId", "tableName", "recordId"])
data class SyncTombstone(
    val ownerId: String,
    val tableName: String,
    val recordId: String,
    val deletedAt: Long = System.currentTimeMillis()
)
