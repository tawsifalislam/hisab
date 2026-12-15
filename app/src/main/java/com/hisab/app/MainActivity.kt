package com.hisab.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hisab.app.ui.navigation.HisabNavGraph
import com.hisab.app.ui.screens.AccountAuthScreen
import com.hisab.app.ui.screens.PinLockScreen
import com.hisab.app.ui.screens.SplashScreen
import com.hisab.app.ui.theme.HisabTheme
import com.hisab.app.ui.viewmodel.AppLockViewModel
import com.hisab.app.ui.viewmodel.HisabViewModelFactory
import com.hisab.app.worker.BakiReminderWorker
import com.hisab.app.worker.DriveBackupWorker
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled gracefully */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        BakiReminderWorker.ensureChannel(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val app = application as HisabApp
        val openReminders = intent?.getBooleanExtra(BakiReminderWorker.EXTRA_OPEN_REMINDERS, false) == true

        setContent {
            HisabTheme {
                var showSplash by remember { mutableStateOf(true) }
                var accountChecked by remember { mutableStateOf(false) }
                var accountSession by remember { mutableStateOf<com.hisab.app.data.repository.AccountSession?>(null) }
                val scope = rememberCoroutineScope()

                LaunchedEffect(Unit) {
                    val session = app.authRepository.currentSession() ?: app.activeLocalSession()
                    session?.let(app::saveActiveLocalSession)
                    session?.let { DriveBackupWorker.enqueueIfDue(app, it.userId) }
                    accountSession = session
                    accountChecked = true
                    delay(900)
                    showSplash = false
                }

                when {
                    showSplash || !accountChecked -> SplashScreen()
                    accountSession == null ->
                        AccountAuthScreen(
                            app = app,
                            initialSession = accountSession,
                            onAuthenticated = {
                                app.saveActiveLocalSession(it)
                                accountSession = it
                            }
                        )
                    else -> key(accountSession!!.userId) {
                        val lockViewModel: AppLockViewModel = viewModel(
                            factory = HisabViewModelFactory(app, accountSession!!.userId)
                        )
                        val lockState by lockViewModel.uiState.collectAsState()
                        if (!lockState.isLoaded) {
                            SplashScreen()
                        } else if (lockState.hasPin && !lockState.isUnlocked) {
                            PinLockScreen(
                                errorMessage = lockState.errorMessage,
                                onSubmitPin = lockViewModel::submitPin,
                                onClearError = lockViewModel::clearError
                            )
                        } else {
                            HisabNavGraph(
                                app = app,
                                ownerId = accountSession!!.userId,
                                accountName = accountSession!!.name,
                                recoveryEmail = accountSession!!.recoveryEmail,
                                onLogout = {
                                    scope.launch {
                                        val ownerId = accountSession!!.userId
                                        try {
                                            app.authRepository.signOut()
                                        } finally {
                                            app.clearLocalSession(ownerId)
                                            accountSession = null
                                        }
                                    }
                                },
                                openRemindersOnLaunch = openReminders
                            )
                        }
                    }
                }
            }
        }
    }
}
