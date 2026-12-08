package com.hisab.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hisab.app.data.local.entity.SyncTombstone

@Dao
interface SyncTombstoneDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tombstone: SyncTombstone)

    @Query("SELECT * FROM sync_tombstones WHERE ownerId=:ownerId")
    suspend fun getAllForOwner(ownerId: String): List<SyncTombstone>

    @Query("UPDATE sync_tombstones SET ownerId=:newOwnerId WHERE ownerId=:oldOwnerId")
    suspend fun transferOwner(oldOwnerId: String, newOwnerId: String)
}
