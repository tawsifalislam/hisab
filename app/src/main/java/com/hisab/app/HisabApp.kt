package com.hisab.app

import android.app.Application
import com.hisab.app.data.local.HisabDatabase
import com.hisab.app.data.repository.CashSessionRepository
import com.hisab.app.data.repository.CustomerRepository
import com.hisab.app.data.repository.HalkhataRepository
import com.hisab.app.data.repository.SaleExpenseRepository
import com.hisab.app.data.repository.SettingsRepository
import com.hisab.app.data.repository.SupplierRepository
import com.hisab.app.data.repository.AuthRepository
import com.hisab.app.data.repository.CloudSyncRepository
import com.hisab.app.worker.BakiReminderWorker
import com.hisab.app.worker.CloudSyncWorker
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest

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

    fun repositoriesFor(ownerId: String) = AccountRepositories(
        customer = CustomerRepository(database, ownerId),
        saleExpense = SaleExpenseRepository(database, ownerId),
        supplier = SupplierRepository(database, ownerId),
        cashSession = CashSessionRepository(database, ownerId),
        halkhata = HalkhataRepository(database, ownerId),
        settings = SettingsRepository(database, ownerId)
    )

    fun isAccountReady(ownerId: String): Boolean =
        getSharedPreferences("account_sessions", MODE_PRIVATE).getBoolean("ready:$ownerId", false)

    fun setAccountReady(ownerId: String, ready: Boolean) {
        getSharedPreferences("account_sessions", MODE_PRIVATE).edit()
            .putBoolean("ready:$ownerId", ready)
            .apply()
    }

    override fun onCreate() {
        super.onCreate()
        BakiReminderWorker.scheduleDaily(this)
        CloudSyncWorker.schedule(this)
    }
}
