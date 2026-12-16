package com.hisab.app.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hisab.app.HisabApp
import com.hisab.app.ui.screens.BulkTagadaScreen
import com.hisab.app.ui.screens.AreaBakiScreen
import com.hisab.app.ui.screens.AreaPeopleScreen
import com.hisab.app.ui.screens.CashReconciliationScreen
import com.hisab.app.ui.screens.CustomerDetailScreen
import com.hisab.app.ui.screens.CustomerListScreen
import com.hisab.app.ui.screens.DailyReportScreen
import com.hisab.app.ui.screens.ExpenseScreen
import com.hisab.app.ui.screens.HalkhataScreen
import com.hisab.app.ui.screens.HomeScreen
import com.hisab.app.ui.screens.MonthlyHisabScreen
import com.hisab.app.ui.screens.RemindersScreen
import com.hisab.app.ui.screens.SalesScreen
import com.hisab.app.ui.screens.SettingsScreen
import com.hisab.app.ui.screens.SettingsEditScreen
import com.hisab.app.ui.screens.SupplierDetailScreen
import com.hisab.app.ui.screens.SupplierListScreen
import com.hisab.app.ui.viewmodel.BulkTagadaViewModel
import com.hisab.app.ui.viewmodel.CashReconciliationViewModel
import com.hisab.app.ui.viewmodel.CustomerDetailViewModel
import com.hisab.app.ui.viewmodel.CustomerListViewModel
import com.hisab.app.ui.viewmodel.DailyReportViewModel
import com.hisab.app.ui.viewmodel.ExpenseViewModel
import com.hisab.app.ui.viewmodel.HalkhataViewModel
import com.hisab.app.ui.viewmodel.HisabViewModelFactory
import com.hisab.app.ui.viewmodel.HomeViewModel
import com.hisab.app.ui.viewmodel.MonthlyHisabViewModel
import com.hisab.app.ui.viewmodel.RemindersViewModel
import com.hisab.app.ui.viewmodel.SalesViewModel
import com.hisab.app.ui.viewmodel.SettingsViewModel
import com.hisab.app.ui.viewmodel.SupplierDetailViewModel
import com.hisab.app.ui.viewmodel.SupplierListViewModel

object Routes {
    const val HOME = "home"
    const val SALES = "sales"
    const val EXPENSES = "expenses"
    const val BAKI_LIST = "baki_list"
    const val AREA_BAKI = "area_baki"
    const val AREA_PEOPLE = "area_people/{areaName}"
    const val CUSTOMER_DETAIL = "customer_detail/{customerId}"
    const val DENA_LIST = "dena_list"
    const val SUPPLIER_DETAIL = "supplier_detail/{supplierId}"
    const val DAILY_REPORT = "daily_report"
    const val MONTHLY_HISAB = "monthly_hisab"
    const val CASH_RECONCILIATION = "cash_reconciliation"
    const val REMINDERS = "reminders"
    const val BULK_TAGADA = "bulk_tagada"
    const val HALKHATA = "halkhata"
    const val SETTINGS = "settings"
    const val SETTINGS_EDIT = "settings_edit/{settingKey}"

    fun customerDetail(id: Long) = "customer_detail/$id"
    fun supplierDetail(id: Long) = "supplier_detail/$id"
    fun areaPeople(areaName: String) = "area_people/${Uri.encode(areaName)}"
    fun settingsEdit(key: String) = "settings_edit/$key"
}

@Composable
fun HisabNavGraph(
    app: HisabApp,
    ownerId: String,
    accountName: String,
    recoveryEmail: String,
    onLogout: () -> Unit,
    openRemindersOnLaunch: Boolean = false
) {
    val navController = rememberNavController()
    val startDestination = if (openRemindersOnLaunch) Routes.REMINDERS else Routes.HOME

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Routes.HOME) {
            val vm: HomeViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId))
            val state by vm.uiState.collectAsState()
            HomeScreen(
                uiState = state,
                accountName = accountName,
                onNavigateSales = { navController.navigate(Routes.SALES) },
                onNavigateExpenses = { navController.navigate(Routes.EXPENSES) },
                onNavigateBaki = { navController.navigate(Routes.BAKI_LIST) },
                onNavigateAreaBaki = { navController.navigate(Routes.AREA_BAKI) },
                onNavigateDena = { navController.navigate(Routes.DENA_LIST) },
                onNavigateDailyReport = { navController.navigate(Routes.DAILY_REPORT) },
                onNavigateMonthlyHisab = { navController.navigate(Routes.MONTHLY_HISAB) },
                onNavigateCashReconciliation = { navController.navigate(Routes.CASH_RECONCILIATION) },
                onNavigateReminders = { navController.navigate(Routes.REMINDERS) },
                onNavigateHalkhata = { navController.navigate(Routes.HALKHATA) },
                onNavigateSettings = { navController.navigate(Routes.SETTINGS) },
                onSaveVoiceCommand = vm::saveDashboardVoiceCommand
            )
        }

        composable(Routes.SALES) {
            val vm: SalesViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId))
            val state by vm.uiState.collectAsState()
            SalesScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onAddSale = vm::addSale,
                onQuickAddCustomer = vm::quickAddCustomer,
                onDeleteSale = vm::deleteSale
            )
        }

        composable(Routes.EXPENSES) {
            val vm: ExpenseViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId))
            val list by vm.expenses.collectAsState()
            ExpenseScreen(
                expenses = list,
                onBack = { navController.popBackStack() },
                onAddExpense = vm::addExpense,
                onDeleteExpense = vm::deleteExpense
            )
        }

        composable(Routes.BAKI_LIST) {
            val vm: CustomerListViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId))
            val state by vm.uiState.collectAsState()
            CustomerListScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onSearchQueryChange = vm::onSearchQueryChange,
                onVillageSelected = vm::onVillageSelected,
                onAddCustomer = { name, phone, village -> vm.addCustomer(name, phone, village) },
                onCustomerClick = { id -> navController.navigate(Routes.customerDetail(id)) },
                onBulkTagadaClick = { navController.navigate(Routes.BULK_TAGADA) },
                findMatchingCustomer = vm::findMatchingCustomer,
                onSaveVoiceEntry = vm::saveVoiceEntry
            )
        }

        composable(Routes.AREA_BAKI) {
            val vm: CustomerListViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId))
            val state by vm.uiState.collectAsState()
            AreaBakiScreen(
                summaries = state.customers,
                onBack = { navController.popBackStack() },
                onAreaClick = { areaName -> navController.navigate(Routes.areaPeople(areaName)) }
            )
        }

        composable(
            route = Routes.AREA_PEOPLE,
            arguments = listOf(navArgument("areaName") { type = NavType.StringType })
        ) { backStackEntry ->
            val areaName = backStackEntry.arguments?.getString("areaName").orEmpty()
            val vm: CustomerListViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId))
            val state by vm.uiState.collectAsState()
            AreaPeopleScreen(
                summaries = state.customers,
                areaName = areaName,
                onBack = { navController.popBackStack() },
                onCustomerClick = { id -> navController.navigate(Routes.customerDetail(id)) }
            )
        }

        composable(
            route = Routes.CUSTOMER_DETAIL,
            arguments = listOf(navArgument("customerId") { type = NavType.LongType })
        ) { backStackEntry ->
            val customerId = backStackEntry.arguments?.getLong("customerId") ?: -1L
            val vm: CustomerDetailViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId, customerId))
            val state by vm.uiState.collectAsState()
            CustomerDetailScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onSearchQueryChange = vm::onSearchQueryChange,
                onMonthSelected = vm::onMonthSelected,
                onAddEntry = vm::addEntry,
                onUpdateEntry = vm::updateEntry,
                onDeleteEntry = vm::deleteEntry,
                onUpdateCustomer = vm::updateCustomer,
                onDeleteCustomer = { cust ->
                    vm.deleteCustomer(cust) { navController.popBackStack() }
                }
            )
        }

        composable(Routes.DENA_LIST) {
            val vm: SupplierListViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId))
            val state by vm.uiState.collectAsState()
            SupplierListScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onSearchQueryChange = vm::onSearchQueryChange,
                onAddSupplier = { name, phone, village -> vm.addSupplier(name, phone, village) },
                onSupplierClick = { id -> navController.navigate(Routes.supplierDetail(id)) }
            )
        }

        composable(
            route = Routes.SUPPLIER_DETAIL,
            arguments = listOf(navArgument("supplierId") { type = NavType.LongType })
        ) { backStackEntry ->
            val supplierId = backStackEntry.arguments?.getLong("supplierId") ?: -1L
            val vm: SupplierDetailViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId, supplierId))
            val state by vm.uiState.collectAsState()
            SupplierDetailScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onSearchQueryChange = vm::onSearchQueryChange,
                onAddEntry = vm::addEntry,
                onUpdateEntry = vm::updateEntry,
                onDeleteEntry = vm::deleteEntry,
                onUpdateSupplier = vm::updateSupplier,
                onDeleteSupplier = { sup ->
                    vm.deleteSupplier(sup) { navController.popBackStack() }
                }
            )
        }

        composable(Routes.DAILY_REPORT) {
            val vm: DailyReportViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId))
            val state by vm.uiState.collectAsState()
            DailyReportScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onDateSelected = vm::selectDate
            )
        }

        composable(Routes.MONTHLY_HISAB) {
            val vm: MonthlyHisabViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId))
            val state by vm.uiState.collectAsState()
            MonthlyHisabScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onMonthSelected = vm::selectMonth,
                onCustomerSelected = vm::selectCustomer
            )
        }

        composable(Routes.CASH_RECONCILIATION) {
            val vm: CashReconciliationViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId))
            val state by vm.uiState.collectAsState()
            CashReconciliationScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onDateSelected = vm::selectDate,
                onSaveSession = vm::saveSession
            )
        }

        composable(Routes.REMINDERS) {
            val vm: RemindersViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId))
            val state by vm.uiState.collectAsState()
            RemindersScreen(
                uiState = state,
                onBack = {
                    if (!navController.popBackStack()) {
                        navController.navigate(Routes.HOME) { popUpTo(Routes.REMINDERS) { inclusive = true } }
                    }
                },
                onCustomerClick = { id -> navController.navigate(Routes.customerDetail(id)) },
                onBulkTagadaClick = { navController.navigate(Routes.BULK_TAGADA) }
            )
        }

        composable(Routes.BULK_TAGADA) {
            val vm: BulkTagadaViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId))
            val state by vm.uiState.collectAsState()
            BulkTagadaScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onCustomerClick = { id -> navController.navigate(Routes.customerDetail(id)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onCustomerSelectionChanged = vm::setCustomerSelected,
                onSelectAll = vm::selectAllWithPhone,
                onClearSelection = vm::clearSelection
            )
        }

        composable(Routes.HALKHATA) {
            val vm: HalkhataViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId))
            val state by vm.uiState.collectAsState()
            HalkhataScreen(
                uiState = state,
                onBack = { navController.popBackStack() },
                onSetDate = vm::setEventDate,
                onSetDiscountPercent = vm::setDiscountPercent,
                onSetCarryForward = vm::setCarryForward,
                onSetNote = vm::setNote,
                onSetInviteGroup = vm::setInviteGroup,
                onSetSelectedVillage = vm::setSelectedVillage,
                onSetInvitationTemplate = vm::setInvitationTemplate,
                onSetSelectedDesign = vm::setSelectedDesign,
                onSetCardInvitationText = vm::setCardInvitationText,
                onSaveEvent = vm::saveEventAndTemplate,
                onSettleCustomer = vm::settleCustomerWithDiscount,
                onWaiveCustomer = vm::waiveCustomerBaki
            )
        }

        composable(Routes.SETTINGS) {
            val vm: SettingsViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId))
            val settings by vm.settings.collectAsState()
            val googleAccountEmail by vm.googleAccountEmail.collectAsState()
            val backupFiles by vm.backupFiles.collectAsState()
            val lastBackupTime by vm.lastBackupTime.collectAsState()
            val driveStatus by vm.driveStatus.collectAsState()
            val restoreRequests by vm.restoreRequests.collectAsState()
            SettingsScreen(
                settings = settings,
                onBack = { navController.popBackStack() },
                onSaveShopAndTemplates = vm::saveShopAndTemplates,
                onSetPin = vm::setPin,
                onLogout = onLogout,
                recoveryEmail = recoveryEmail,
                onRequestRecoveryEmailChange = app.authRepository::requestRecoveryEmailChange,
                onVerifyRecoveryEmailChange = app.authRepository::verifyRecoveryEmailChange,
                googleAccountEmail = googleAccountEmail,
                onGoogleSignInCompleted = vm::googleSignInCompleted,
                onGoogleSignOut = vm::signOutGoogle,
                onListBackups = vm::listBackupFiles,
                backupFiles = backupFiles,
                onRestoreBackup = vm::restoreFromBackup,
                lastBackupText = vm.formatLastBackup(lastBackupTime),
                driveStatus = driveStatus,
                restoreRequests = restoreRequests,
                onSubmitRestoreRequest = vm::submitRestoreRequest,
                onRefreshRestoreRequests = vm::refreshRestoreRequests,
                onNavigateEdit = { key -> navController.navigate(Routes.settingsEdit(key)) }
            )
        }

        composable(
            Routes.SETTINGS_EDIT,
            arguments = listOf(navArgument("settingKey") { type = NavType.StringType })
        ) { backStackEntry ->
            val key = backStackEntry.arguments?.getString("settingKey").orEmpty()
            val vm: SettingsViewModel = viewModel(factory = HisabViewModelFactory(app, ownerId))
            val settings by vm.settings.collectAsState()
            val googleAccountEmail by vm.googleAccountEmail.collectAsState()
            val backupFiles by vm.backupFiles.collectAsState()
            val restoreRequests by vm.restoreRequests.collectAsState()
            SettingsEditScreen(
                key = key,
                settings = settings,
                onBack = { navController.popBackStack() },
                onSaveShopAndTemplates = vm::saveShopAndTemplates,
                onSetPin = vm::setPin,
                onLogout = onLogout,
                recoveryEmail = recoveryEmail,
                onRequestRecoveryEmailChange = app.authRepository::requestRecoveryEmailChange,
                onVerifyRecoveryEmailChange = app.authRepository::verifyRecoveryEmailChange,
                googleAccountEmail = googleAccountEmail,
                onGoogleSignInCompleted = vm::googleSignInCompleted,
                onGoogleSignOut = vm::signOutGoogle,
                onListBackups = vm::listBackupFiles,
                backupFiles = backupFiles,
                onRestoreBackup = vm::restoreFromBackup,
                restoreRequests = restoreRequests,
                onSubmitRestoreRequest = vm::submitRestoreRequest,
                onRefreshRestoreRequests = vm::refreshRestoreRequests,
                onSubmitFeedback = vm::submitFeedback
            )
        }
    }
}
