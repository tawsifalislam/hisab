package com.hisab.app.ui.viewmodel

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.core.content.ContextCompat
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.api.services.drive.DriveScopes
import com.hisab.app.HisabApp
import com.hisab.app.data.local.entity.Settings
import com.hisab.app.data.repository.DriveBackupFile
import com.hisab.app.data.repository.RestoreRequest
import com.hisab.app.data.repository.SettingsRepository
import com.hisab.app.worker.DriveBackupWorker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class SettingsViewModel(
    private val app: HisabApp,
    private val ownerId: String,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val settings: StateFlow<Settings> = settingsRepository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Settings())

    private val _googleAccountEmail = MutableStateFlow(
        GoogleSignIn.getLastSignedInAccount(app)?.email
    )
    val googleAccountEmail = _googleAccountEmail.asStateFlow()

    private val _driveStatus = MutableStateFlow("")
    val driveStatus = _driveStatus.asStateFlow()

    private val _lastBackupTime = MutableStateFlow(app.driveBackupRepository.lastBackupTime(ownerId))
    val lastBackupTime = _lastBackupTime.asStateFlow()

    private val _backupFiles = MutableStateFlow<List<DriveBackupFile>>(emptyList())
    val backupFiles = _backupFiles.asStateFlow()

    private val _restoreRequests = MutableStateFlow<List<RestoreRequest>>(emptyList())
    val restoreRequests = _restoreRequests.asStateFlow()

    private val backupReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != DriveBackupWorker.ACTION_BACKUP_SUCCEEDED) return
            val time = intent.getLongExtra(DriveBackupWorker.EXTRA_BACKUP_TIME, 0L)
            if (time > 0L) {
                _lastBackupTime.value = time
                _driveStatus.value = "Google Drive-এ স্বয়ংক্রিয় ব্যাকআপ সম্পন্ন হয়েছে"
            }
        }
    }

    init {
        ContextCompat.registerReceiver(
            app,
            backupReceiver,
            IntentFilter(DriveBackupWorker.ACTION_BACKUP_SUCCEEDED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        refreshRestoreRequests()
    }

    override fun onCleared() {
        app.unregisterReceiver(backupReceiver)
        super.onCleared()
    }

    fun googleSignInCompleted(account: GoogleSignInAccount?) {
        _googleAccountEmail.value = account?.email
        if (account != null) DriveBackupWorker.enqueueAfterSignIn(app)
    }

    fun signOutGoogle(onDone: () -> Unit) {
        viewModelScope.launch {
            val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestScopes(Scope(DriveScopes.DRIVE_FILE))
                .build()
            GoogleSignIn.getClient(app, options).signOut()
            _googleAccountEmail.value = null
            _driveStatus.value = "Google অ্যাকাউন্ট থেকে সাইন আউট হয়েছে"
            onDone()
        }
    }

    fun listBackupFiles(onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val account = GoogleSignIn.getLastSignedInAccount(app)
                ?: run {
                    onDone(false, "আগে Google অ্যাকাউন্টে সাইন ইন করুন")
                    return@launch
                }
            try {
                val files = app.driveBackupRepository.listBackups(ownerId, account)
                _backupFiles.value = files
                onDone(true, if (files.isEmpty()) "কোনো ব্যাকআপ ফাইল পাওয়া যায়নি" else "")
            } catch (error: Exception) {
                onDone(false, "ড্রাইভ ব্যাকআপের তালিকা পাওয়া যায়নি")
            }
        }
    }

    fun restoreFromBackup(file: DriveBackupFile, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val account = GoogleSignIn.getLastSignedInAccount(app)
                ?: run {
                    onDone(false, "আগে Google অ্যাকাউন্টে সাইন ইন করুন")
                    return@launch
                }
            try {
                app.driveBackupRepository.restore(ownerId, account, file.id)
                val message = "ব্যাকআপ ফিরিয়ে আনা এবং সিঙ্ক করা হয়েছে"
                _driveStatus.value = message
                onDone(true, message)
            } catch (error: Exception) {
                val message = if (error.message?.contains("অ্যাকাউন্ট") == true)
                    error.message!!
                else "ব্যাকআপ ফিরিয়ে আনা যায়নি"
                _driveStatus.value = message
                onDone(false, message)
            }
        }
    }

    fun refreshRestoreRequests(onDone: (RestoreRequest?) -> Unit = {}) {
        viewModelScope.launch {
            try {
                val requests = app.cloudSyncRepository.getRestoreRequests(ownerId)
                _restoreRequests.value = requests
                val latest = requests.firstOrNull()
                if (latest?.status == "approved") {
                    val snapshot = app.cloudSyncRepository.download(ownerId)
                    app.cloudSyncRepository.restore(ownerId, snapshot)
                    app.cloudSyncRepository.markRestoreRequestCompleted(ownerId, latest.id)
                    val completed = latest.copy(status = "completed")
                    _restoreRequests.value = listOf(completed) + requests.drop(1)
                    onDone(completed)
                } else {
                    onDone(latest)
                }
            } catch (_: Exception) {
                onDone(null)
            }
        }
    }

    fun submitRestoreRequest(
        name: String,
        shopName: String,
        phone: String,
        whatsappNumber: String,
        contactNumber: String,
        recoveryEmail: String,
        address: String,
        onDone: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val existing = app.cloudSyncRepository.getRestoreRequests(ownerId)
                    .firstOrNull { it.status == "pending" || it.status == "approved" }
                if (existing != null) {
                    onDone(false, "একটি অনুরোধ ইতিমধ্যে মুলতুবি বা অনুমোদিত আছে")
                    return@launch
                }
                val request = RestoreRequest(
                    id = UUID.randomUUID().toString(),
                    userId = ownerId,
                    name = name,
                    shopName = shopName,
                    phone = phone,
                    whatsappNumber = whatsappNumber,
                    contactNumber = contactNumber,
                    recoveryEmail = recoveryEmail,
                    address = address
                )
                app.cloudSyncRepository.createRestoreRequest(request)
                _restoreRequests.value = listOf(request) + _restoreRequests.value
                onDone(true, "রিস্টোর অনুরোধ Supabase-এ পাঠানো হয়েছে")
            } catch (_: Exception) {
                onDone(false, "রিস্টোর অনুরোধ পাঠানো যায়নি")
            }
        }
    }


    fun submitFeedback(name: String, rating: Int?, message: String,
                       onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val settings = settingsRepository.getSettings()
                val emailed = app.cloudSyncRepository.submitFeedback(
                    com.hisab.app.data.repository.CloudSyncRepository.AppFeedback(
                        userId = ownerId, name = name.trim(),
                        shopName = settings.shopName, phone = settings.shopPhone,
                        rating = rating, message = message.trim()
                    )
                )
                onDone(true, if (emailed) "ধন্যবাদ! আপনার মতামত পাঠানো হয়েছে"
                             else "ধন্যবাদ! আপনার মতামত সংরক্ষণ করা হয়েছে")
            } catch (_: Exception) {
                onDone(false, "মতামত পাঠানো যায়নি। ইন্টারনেট দেখে আবার চেষ্টা করুন")
            }
        }
    }

    fun formatLastBackup(time: Long): String =
        if (time <= 0L) "এখনও ব্যাকআপ নেওয়া হয়নি"
        else "শেষ ব্যাকআপ: " + SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale("bn", "BD")).format(Date(time))

    fun saveShopAndTemplates(
        shopName: String,
        shopAddress: String,
        shopPhone: String,
        messageTemplate: String,
        halkhataTemplate: String,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val current = settingsRepository.getSettings()
            settingsRepository.saveSettings(
                current.copy(
                    shopName = shopName.trim().ifBlank { "আমার দোকান" },
                    shopAddress = shopAddress.trim(),
                    shopPhone = shopPhone.trim(),
                    messageTemplate = messageTemplate.trim().ifBlank { Settings.DEFAULT_MESSAGE_TEMPLATE },
                    halkhataTemplate = halkhataTemplate.trim().ifBlank { Settings.DEFAULT_HALKHATA_TEMPLATE }
                )
            )
            onSaved()
        }
    }

    fun setPin(pin: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            settingsRepository.setPin(pin)
            onDone()
        }
    }
}
