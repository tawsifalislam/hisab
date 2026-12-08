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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hisab.app.ui.navigation.HisabNavGraph
import com.hisab.app.ui.screens.PinLockScreen
import com.hisab.app.ui.screens.SplashScreen
import com.hisab.app.ui.theme.HisabTheme
import com.hisab.app.ui.viewmodel.AppLockViewModel
import com.hisab.app.ui.viewmodel.HisabViewModelFactory
import com.hisab.app.worker.BakiReminderWorker
import kotlinx.coroutines.delay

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
                val lockViewModel: AppLockViewModel = viewModel(factory = HisabViewModelFactory(app))
                val lockState by lockViewModel.uiState.collectAsState()
                var showSplash by remember { mutableStateOf(true) }

                LaunchedEffect(Unit) {
                    delay(900)
                    showSplash = false
                }

                when {
                    showSplash || !lockState.isLoaded -> SplashScreen()
                    lockState.hasPin && !lockState.isUnlocked -> PinLockScreen(
                        errorMessage = lockState.errorMessage,
                        onSubmitPin = lockViewModel::submitPin,
                        onClearError = lockViewModel::clearError
                    )
                    else -> HisabNavGraph(
                        app = app,
                        openRemindersOnLaunch = openReminders
                    )
                }
            }
        }
    }
}
