package com.hisab.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hisab.app.data.local.entity.Settings
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE ownerId=:ownerId")
    fun observeSettings(ownerId: String): Flow<Settings?>

    @Query("SELECT * FROM settings WHERE ownerId=:ownerId")
    suspend fun getSettingsOnce(ownerId: String): Settings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: Settings)

    @Query("DELETE FROM settings WHERE ownerId=:ownerId")
    suspend fun deleteForOwner(ownerId: String)

    @Query("UPDATE settings SET ownerId=:newOwnerId WHERE ownerId=:oldOwnerId")
    suspend fun transferOwner(oldOwnerId: String, newOwnerId: String)
}
