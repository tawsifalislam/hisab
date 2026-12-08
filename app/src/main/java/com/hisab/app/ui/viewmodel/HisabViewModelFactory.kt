package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.hisab.app.HisabApp

class HisabViewModelFactory(
    private val app: HisabApp,
    private val entityId: Long = -1L
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(AppLockViewModel::class.java) ->
                AppLockViewModel(app.settingsRepository) as T
            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(
                    app.saleExpenseRepository,
                    app.customerRepository,
                    app.supplierRepository,
                    app.settingsRepository
                ) as T
            modelClass.isAssignableFrom(SalesViewModel::class.java) ->
                SalesViewModel(app.saleExpenseRepository, app.customerRepository) as T
            modelClass.isAssignableFrom(ExpenseViewModel::class.java) ->
                ExpenseViewModel(app.saleExpenseRepository) as T
            modelClass.isAssignableFrom(CustomerListViewModel::class.java) ->
                CustomerListViewModel(app.customerRepository, app.settingsRepository) as T
            modelClass.isAssignableFrom(CustomerDetailViewModel::class.java) ->
                CustomerDetailViewModel(entityId, app.customerRepository, app.settingsRepository) as T
            modelClass.isAssignableFrom(DailyReportViewModel::class.java) ->
                DailyReportViewModel(app.saleExpenseRepository) as T
            modelClass.isAssignableFrom(SupplierListViewModel::class.java) ->
                SupplierListViewModel(app.supplierRepository) as T
            modelClass.isAssignableFrom(SupplierDetailViewModel::class.java) ->
                SupplierDetailViewModel(entityId, app.supplierRepository) as T
            modelClass.isAssignableFrom(CashReconciliationViewModel::class.java) ->
                CashReconciliationViewModel(app.saleExpenseRepository, app.cashSessionRepository) as T
            modelClass.isAssignableFrom(RemindersViewModel::class.java) ->
                RemindersViewModel(app.customerRepository, app.settingsRepository) as T
            modelClass.isAssignableFrom(BulkTagadaViewModel::class.java) ->
                BulkTagadaViewModel(app.customerRepository, app.settingsRepository) as T
            modelClass.isAssignableFrom(HalkhataViewModel::class.java) ->
                HalkhataViewModel(app.halkhataRepository, app.customerRepository, app.settingsRepository) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(app.settingsRepository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
