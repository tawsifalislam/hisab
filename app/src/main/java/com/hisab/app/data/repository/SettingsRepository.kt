package com.hisab.app.data.repository

import com.hisab.app.data.local.HisabDatabase
import com.hisab.app.data.local.entity.Settings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

class SettingsRepository(database: HisabDatabase, private val ownerId: String) {
    private val dao = database.settingsDao()

    fun observeSettings(): Flow<Settings> {
        return dao.observeSettings(ownerId).map { it ?: Settings(ownerId = ownerId) }
    }

    suspend fun getSettings(): Settings {
        return dao.getSettingsOnce(ownerId) ?: Settings(ownerId = ownerId).also { dao.upsert(it) }
    }

    suspend fun saveSettings(settings: Settings) {
        dao.upsert(settings.copy(ownerId = ownerId, updatedAt = System.currentTimeMillis()))
    }

    suspend fun setPin(pin: String?) {
        val current = getSettings()
        val newHash = pin?.takeIf { it.isNotBlank() }?.let { hashPin(it) }
        dao.upsert(current.copy(ownerId = ownerId, pinHash = newHash, updatedAt = System.currentTimeMillis()))
    }

    suspend fun verifyPin(pin: String): Boolean {
        val stored = getSettings().pinHash ?: return true
        return stored == hashPin(pin)
    }

    companion object {
        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest(pin.toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
