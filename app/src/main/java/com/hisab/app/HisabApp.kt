package com.hisab.app

import android.app.Application
import com.hisab.app.data.local.HisabDatabase
import com.hisab.app.data.repository.CashSessionRepository
import com.hisab.app.data.repository.CustomerRepository
import com.hisab.app.data.repository.HalkhataRepository
import com.hisab.app.data.repository.SaleExpenseRepository
import com.hisab.app.data.repository.SettingsRepository
import com.hisab.app.data.repository.SupplierRepository
import com.hisab.app.worker.BakiReminderWorker

class HisabApp : Application() {
    val database: HisabDatabase by lazy { HisabDatabase.getInstance(this) }
    val customerRepository: CustomerRepository by lazy { CustomerRepository(database) }
    val saleExpenseRepository: SaleExpenseRepository by lazy { SaleExpenseRepository(database) }
    val supplierRepository: SupplierRepository by lazy { SupplierRepository(database) }
    val cashSessionRepository: CashSessionRepository by lazy { CashSessionRepository(database) }
    val halkhataRepository: HalkhataRepository by lazy { HalkhataRepository(database) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(database) }

    override fun onCreate() {
        super.onCreate()
        BakiReminderWorker.scheduleDaily(this)
    }
}
