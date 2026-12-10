package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.hisab.app.HisabApp

class HisabViewModelFactory(
    private val app: HisabApp,
    private val ownerId: String,
    private val entityId: Long = -1L
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val repositories = app.repositoriesFor(ownerId)
        return when {
            modelClass.isAssignableFrom(AppLockViewModel::class.java) ->
                AppLockViewModel(repositories.settings) as T
            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(
                    repositories.saleExpense,
                    repositories.customer,
                    repositories.supplier,
                    repositories.settings
                ) as T
            modelClass.isAssignableFrom(SalesViewModel::class.java) ->
                SalesViewModel(repositories.saleExpense, repositories.customer) as T
            modelClass.isAssignableFrom(ExpenseViewModel::class.java) ->
                ExpenseViewModel(repositories.saleExpense) as T
            modelClass.isAssignableFrom(CustomerListViewModel::class.java) ->
                CustomerListViewModel(repositories.customer, repositories.settings) as T
            modelClass.isAssignableFrom(CustomerDetailViewModel::class.java) ->
                CustomerDetailViewModel(entityId, repositories.customer, repositories.settings) as T
            modelClass.isAssignableFrom(DailyReportViewModel::class.java) ->
                DailyReportViewModel(repositories.saleExpense) as T
            modelClass.isAssignableFrom(MonthlyHisabViewModel::class.java) ->
                MonthlyHisabViewModel(repositories.saleExpense, repositories.customer) as T
            modelClass.isAssignableFrom(SupplierListViewModel::class.java) ->
                SupplierListViewModel(repositories.supplier) as T
            modelClass.isAssignableFrom(SupplierDetailViewModel::class.java) ->
                SupplierDetailViewModel(entityId, repositories.supplier) as T
            modelClass.isAssignableFrom(CashReconciliationViewModel::class.java) ->
                CashReconciliationViewModel(repositories.saleExpense, repositories.cashSession) as T
            modelClass.isAssignableFrom(RemindersViewModel::class.java) ->
                RemindersViewModel(repositories.customer, repositories.settings) as T
            modelClass.isAssignableFrom(BulkTagadaViewModel::class.java) ->
                BulkTagadaViewModel(repositories.customer, repositories.settings) as T
            modelClass.isAssignableFrom(HalkhataViewModel::class.java) ->
                HalkhataViewModel(repositories.halkhata, repositories.customer, repositories.settings) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(app, ownerId, repositories.settings) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
