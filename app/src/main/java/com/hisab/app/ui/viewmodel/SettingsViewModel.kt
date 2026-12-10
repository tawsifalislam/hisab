package com.hisab.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.api.services.drive.DriveScopes
import com.hisab.app.HisabApp
import com.hisab.app.data.local.entity.Settings
import com.hisab.app.data.repository.SettingsRepository
import com.hisab.app.data.repository.DriveBackupFile
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    fun googleSignInCompleted(account: GoogleSignInAccount?) {
        _googleAccountEmail.value = account?.email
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

    fun backupNow(onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val account = GoogleSignIn.getLastSignedInAccount(app)
                ?: run {
                    val message = "আগে Google অ্যাকাউন্টে সাইন ইন করুন"
                    _driveStatus.value = message
                    onDone(false, message)
                    return@launch
                }
            try {
                val time = app.driveBackupRepository.backup(ownerId, account)
                _lastBackupTime.value = time
                val message = "Google Drive-এ ব্যাকআপ সম্পন্ন হয়েছে"
                _driveStatus.value = message
                onDone(true, message)
            } catch (error: Exception) {
                val message = "ব্যাকআপ করা যায়নি। ড্রাইভ সংযোগ বা অনুমতি যাচাই করুন"
                _driveStatus.value = message
                onDone(false, message)
            }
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
