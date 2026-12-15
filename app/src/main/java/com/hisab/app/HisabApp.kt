package com.hisab.app

import android.app.Application
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.hisab.app.data.local.HisabDatabase
import com.hisab.app.data.repository.CashSessionRepository
import com.hisab.app.data.repository.CustomerRepository
import com.hisab.app.data.repository.HalkhataRepository
import com.hisab.app.data.repository.SaleExpenseRepository
import com.hisab.app.data.repository.SettingsRepository
import com.hisab.app.data.repository.SupplierRepository
import com.hisab.app.data.repository.AuthRepository
import com.hisab.app.data.repository.CloudSyncRepository
import com.hisab.app.data.repository.DriveBackupRepository
import com.hisab.app.data.repository.AccountSession
import com.hisab.app.worker.BakiReminderWorker
import com.hisab.app.worker.CloudSyncWorker
import com.hisab.app.worker.DriveBackupWorker
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AccountRepositories(
    val customer: CustomerRepository,
    val saleExpense: SaleExpenseRepository,
    val supplier: SupplierRepository,
    val cashSession: CashSessionRepository,
    val halkhata: HalkhataRepository,
    val settings: SettingsRepository
)

class HisabApp : Application() {
    val database: HisabDatabase by lazy { HisabDatabase.getInstance(this) }
    val supabase by lazy {
        createSupabaseClient(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY) {
            install(Auth)
            install(Postgrest)
        }
    }
    val authRepository by lazy { AuthRepository(supabase) }
    val cloudSyncRepository by lazy { CloudSyncRepository(supabase, database) }
    val driveBackupRepository by lazy {
        DriveBackupRepository(this, database, cloudSyncRepository)
    }

    fun repositoriesFor(ownerId: String) = AccountRepositories(
        customer = CustomerRepository(database, ownerId),
        saleExpense = SaleExpenseRepository(database, ownerId),
        supplier = SupplierRepository(database, ownerId),
        cashSession = CashSessionRepository(database, ownerId),
        halkhata = HalkhataRepository(database, ownerId),
        settings = SettingsRepository(database, ownerId)
    )

    private val accountPreferences by lazy {
        getSharedPreferences("account_sessions", MODE_PRIVATE)
    }

    fun isAccountReady(ownerId: String): Boolean =
        accountPreferences.getBoolean("ready:$ownerId", false)

    fun setAccountReady(ownerId: String, ready: Boolean) {
        val saved = accountPreferences.edit()
            .putBoolean("ready:$ownerId", ready)
            .commit()
        check(saved) { "Account readiness could not be saved." }
    }

    fun hasInternetConnection(): Boolean {
        val connectivityManager = getSystemService(ConnectivityManager::class.java)
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    suspend fun saveOfflineAccount(session: AccountSession, pin: String) {
        val pinHash = withContext(Dispatchers.Default) {
            AuthRepository.createOfflinePinHash(pin)
        }
        val saved = accountPreferences.edit()
            .putString("offline_user_id", session.userId)
            .putString("offline_phone", session.phone)
            .putString("offline_name", session.name)
            .putString("offline_email", session.recoveryEmail)
            .putString("offline_pin_hash", pinHash)
            .commit()
        check(saved) { "Offline sign-in details could not be saved." }
    }

    fun offlineAccount(): AccountSession? {
        val userId = accountPreferences.getString("offline_user_id", null) ?: return null
        val pinHash = accountPreferences.getString("offline_pin_hash", null) ?: return null
        if (pinHash.isBlank()) return null
        return AccountSession(
            userId = userId,
            phone = accountPreferences.getString("offline_phone", "").orEmpty(),
            name = accountPreferences.getString("offline_name", "দোকানদার").orEmpty(),
            recoveryEmail = accountPreferences.getString("offline_email", "").orEmpty()
        )
    }

    suspend fun verifyOfflinePin(session: AccountSession, pin: String): Boolean {
        if (offlineAccount()?.userId != session.userId) return false
        val storedHash = accountPreferences.getString("offline_pin_hash", null) ?: return false
        return withContext(Dispatchers.Default) {
            AuthRepository.verifyOfflinePin(pin, storedHash)
        }
    }

    fun saveActiveLocalSession(session: AccountSession) {
        val saved = accountPreferences.edit()
            .putBoolean("local_session_active", true)
            .putString("active_user_id", session.userId)
            .putString("active_phone", session.phone)
            .putString("active_name", session.name)
            .putString("active_email", session.recoveryEmail)
            .commit()
        check(saved) { "Local sign-in session could not be saved." }
    }

    fun activeLocalSession(): AccountSession? {
        if (!accountPreferences.getBoolean("local_session_active", false)) return null
        val userId = accountPreferences.getString("active_user_id", null) ?: return null
        return AccountSession(
            userId = userId,
            phone = accountPreferences.getString("active_phone", "").orEmpty(),
            name = accountPreferences.getString("active_name", "দোকানদার").orEmpty(),
            recoveryEmail = accountPreferences.getString("active_email", "").orEmpty()
        )
    }

    fun clearLocalSession(ownerId: String?) {
        val saved = accountPreferences.edit()
            .remove("local_session_active")
            .remove("active_user_id")
            .remove("active_phone")
            .remove("active_name")
            .remove("active_email")
            .remove("offline_user_id")
            .remove("offline_phone")
            .remove("offline_name")
            .remove("offline_email")
            .remove("offline_pin_hash")
            .commit()
        check(saved) { "Local sign-in session could not be cleared." }
        ownerId?.let { setAccountReady(it, false) }
    }

    override fun onCreate() {
        super.onCreate()
        BakiReminderWorker.scheduleDaily(this)
        CloudSyncWorker.schedule(this)
        DriveBackupWorker.scheduleDaily(this)
    }
}
