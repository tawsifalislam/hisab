package com.hisab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import android.util.Log
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.hisab.app.R
import com.hisab.app.data.repository.DriveBackupFile
import com.hisab.app.data.repository.RestoreRequest
import com.hisab.app.data.local.entity.Settings
import com.hisab.app.ui.components.HisabTopBar
import com.hisab.app.ui.components.WeblowFooter
import com.hisab.app.ui.theme.Cream
import com.hisab.app.ui.theme.DarkTeal
import com.hisab.app.ui.theme.DarkTealContainer
import com.hisab.app.ui.theme.DividerColor
import com.hisab.app.ui.theme.JomaGreen
import com.hisab.app.ui.theme.OverdueRed
import com.hisab.app.ui.theme.TextPrimary
import com.hisab.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.api.services.drive.DriveScopes

@Composable
fun SettingsScreen(
    settings: Settings,
    onBack: () -> Unit,
    onSaveShopAndTemplates: (
        shopName: String,
        shopAddress: String,
        shopPhone: String,
        messageTemplate: String,
        halkhataTemplate: String,
        onSaved: () -> Unit
    ) -> Unit,
    onSetPin: (pin: String?, onDone: () -> Unit) -> Unit,
    onLogout: () -> Unit,
    recoveryEmail: String,
    onRequestRecoveryEmailChange: suspend (String) -> Unit,
    onVerifyRecoveryEmailChange: suspend (String, String) -> Unit,
    googleAccountEmail: String?,
    onGoogleSignInCompleted: (com.google.android.gms.auth.api.signin.GoogleSignInAccount?) -> Unit,
    onGoogleSignOut: (() -> Unit) -> Unit,
    onListBackups: ((Boolean, String) -> Unit) -> Unit,
    backupFiles: List<DriveBackupFile>,
    onRestoreBackup: (DriveBackupFile, (Boolean, String) -> Unit) -> Unit,
    lastBackupText: String,
    driveStatus: String,
    restoreRequests: List<RestoreRequest>,
    onSubmitRestoreRequest: (String, String, String, String, String, String, String, (Boolean, String) -> Unit) -> Unit,
    onRefreshRestoreRequests: ((RestoreRequest?) -> Unit) -> Unit,
    onNavigateEdit: (String) -> Unit
) {
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showRestoreRequestDialog by remember { mutableStateOf(false) }
    var showDriveRestoreDialog by remember { mutableStateOf(false) }
    var driveBusy by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        onRefreshRestoreRequests { }
    }

    Scaffold(
        containerColor = Cream,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { HisabTopBar(title = "সেটিংস ও পরিচিতি", onBack = onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SettingsSectionCard("দোকান") {
                    SettingsOverviewRow("দোকানের নাম", settings.shopName, "shopName") { onNavigateEdit(it) }
                    SettingsOverviewRow("ঠিকানা", settings.shopAddress, "shopAddress") { onNavigateEdit(it) }
                    SettingsOverviewRow("ফোন নম্বর", settings.shopPhone, "shopPhone") { onNavigateEdit(it) }
                }
            }
            item {
                SettingsSectionCard("অ্যাকাউন্ট") {
                    SettingsOverviewRow("পুনরুদ্ধারের ইমেইল", recoveryEmail, "recoveryEmail") { onNavigateEdit(it) }
                }
            }
            item {
                SettingsSectionCard("ব্যাকআপ") {
                    SettingsOverviewRow("Google অ্যাকাউন্ট", googleAccountEmail ?: "সংযুক্ত নেই", "googleAccount") { onNavigateEdit(it) }
                    SettingsOverviewRow("স্বয়ংক্রিয় ব্যাকআপ: প্রতিদিন", lastBackupText, "googleBackup") { onNavigateEdit(it) }
                    SettingsOverviewRow("ড্রাইভ থেকে রিস্টোর", driveStatus.ifBlank { "ব্যাকআপ ফাইল বেছে নিন" }, "driveRestore") { onNavigateEdit(it) }
                    SettingsOverviewRow(
                        "ড্রাইভের ব্যাকআপ হারিয়ে গেলে রিস্টোর করুন",
                        restoreRequests.firstOrNull()?.let {
                            if (it.status == "pending") "অনুরোধ অপেক্ষমান"
                            else if (it.status == "approved") "অনুমোদিত"
                            else if (it.status == "completed") "সম্পন্ন"
                            else "প্রত্যাখ্যাত"
                        } ?: "অনুরোধ পাঠান",
                        "supabaseRestore"
                    ) { onNavigateEdit(it) }
                }
            }
            item {
                SettingsSectionCard("নিরাপত্তা") {
                    SettingsOverviewRow(
                        "অ্যাপ লক (PIN)",
                        if (settings.pinHash.isNullOrBlank()) "PIN লক বন্ধ" else "PIN লক চালু",
                        "pin"
                    ) { onNavigateEdit(it) }
                    SettingsOverviewRow("লগ আউট", "এই অ্যাকাউন্ট থেকে বের হন", "logout") { onNavigateEdit(it) }
                }
            }
            item {
                SettingsSectionCard("অ্যাপ") {
                    SettingsOverviewRow("তাগাদা মেসেজ টেমপ্লেট", settings.messageTemplate, "messageTemplate") { onNavigateEdit(it) }
                    SettingsOverviewRow("হালখাতার দাওয়াত টেমপ্লেট", settings.halkhataTemplate, "halkhataTemplate") { onNavigateEdit(it) }
                    SettingsOverviewRow("সাধারণ জিজ্ঞাসা (FAQ)", "ব্যাকআপ, PIN, ভয়েস এন্ট্রি ও অন্যান্য", "faq") { onNavigateEdit(it) }
                    SettingsOverviewRow("মতামত জানান", "আপনার মতামত সরাসরি আমাদের কাছে পাঠান", "feedback") { onNavigateEdit(it) }
                }
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, DividerColor),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.hisab_logo),
                            contentDescription = "হিসাব ওয়ার্ডমার্ক",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(120.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("হিসাব — সংস্করণ ১.০", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(
                            "দোকানের দৈনিক হিসাব, বাকির খাতা, দেনার খাতা ও হালখাতা — সম্পূর্ণ অফলাইন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
            item { WeblowFooter(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("লগ আউট করবেন?") },
            text = { Text("এই ফোনের হিসাব সংরক্ষিত থাকবে।") },
            confirmButton = { TextButton(onClick = onLogout) { Text("লগ আউট") } },
            dismissButton = { TextButton(onClick = { showLogoutDialog = false }) { Text("বাতিল") } }
        )
    }
}

@Composable
private fun SettingsSectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, DividerColor),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                title,
                modifier = Modifier.padding(start = 14.dp, top = 12.dp, end = 14.dp, bottom = 6.dp),
                fontWeight = FontWeight.Bold,
                color = DarkTeal
            )
            content()
        }
    }
}

@Composable
private fun SettingsOverviewRow(
    title: String,
    value: String,
    key: String,
    onNavigate: (String) -> Unit
) {
    androidx.compose.material3.TextButton(
        onClick = { onNavigate(key) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(0.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = TextPrimary, fontWeight = FontWeight.SemiBold)
            Text(value.ifBlank { "-" }, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextSecondary)
    }
}

@Composable
fun SettingsEditScreen(
    key: String,
    settings: Settings,
    onBack: () -> Unit,
    onSaveShopAndTemplates: (
        shopName: String,
        shopAddress: String,
        shopPhone: String,
        messageTemplate: String,
        halkhataTemplate: String,
        onSaved: () -> Unit
    ) -> Unit,
    onSetPin: (pin: String?, onDone: () -> Unit) -> Unit,
    onLogout: () -> Unit,
    recoveryEmail: String,
    onRequestRecoveryEmailChange: suspend (String) -> Unit,
    onVerifyRecoveryEmailChange: suspend (String, String) -> Unit,
    googleAccountEmail: String?,
    onGoogleSignInCompleted: (com.google.android.gms.auth.api.signin.GoogleSignInAccount?) -> Unit,
    onGoogleSignOut: (() -> Unit) -> Unit,
    onListBackups: ((Boolean, String) -> Unit) -> Unit,
    backupFiles: List<DriveBackupFile>,
    onRestoreBackup: (DriveBackupFile, (Boolean, String) -> Unit) -> Unit,
    restoreRequests: List<RestoreRequest>,
    onSubmitRestoreRequest: (String, String, String, String, String, String, String, (Boolean, String) -> Unit) -> Unit,
    onRefreshRestoreRequests: ((RestoreRequest?) -> Unit) -> Unit,
    onSubmitFeedback: (String, Int?, String, (Boolean, String) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "") }
) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val googleSignInLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            onGoogleSignInCompleted(task.result)
            scope.launch { snackbar.showSnackbar("Google অ্যাকাউন্ট সংযুক্ত হয়েছে") }
        }
    }
    var text by remember(key) {
        mutableStateOf(
            when (key) {
                "shopName" -> settings.shopName
                "shopAddress" -> settings.shopAddress
                "shopPhone" -> settings.shopPhone
                "messageTemplate" -> settings.messageTemplate
                "halkhataTemplate" -> settings.halkhataTemplate
                "recoveryEmail" -> recoveryEmail
                else -> ""
            }
        )
    }
    var code by remember { mutableStateOf("") }
    var codeSent by remember { mutableStateOf(false) }
    var showPin by remember { mutableStateOf(false) }
    var showLogout by remember { mutableStateOf(false) }
    var showDriveFiles by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val title = when (key) {
        "shopName" -> "দোকানের নাম"
        "shopAddress" -> "ঠিকানা"
        "shopPhone" -> "ফোন নম্বর"
        "messageTemplate" -> "তাগাদা মেসেজ টেমপ্লেট"
        "halkhataTemplate" -> "হালখাতার দাওয়াত টেমপ্লেট"
        "recoveryEmail" -> "পুনরুদ্ধারের ইমেইল"
        "googleAccount" -> "Google অ্যাকাউন্ট"
        "googleBackup" -> "Google Drive ব্যাকআপ"
        "driveRestore" -> "Drive থেকে রিস্টোর"
        "supabaseRestore" -> "ড্রাইভের ব্যাকআপ হারিয়ে গেলে রিস্টোর করুন"
        "pin" -> "অ্যাপ লক (PIN)"
        "logout" -> "লগ আউট"
        "faq" -> "সাধারণ জিজ্ঞাসা (FAQ)"
        "feedback" -> "মতামত জানান"
        else -> "সেটিংস"
    }

    LaunchedEffect(key) { onRefreshRestoreRequests { } }

    Scaffold(
        containerColor = Cream,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { HisabTopBar(title = title, onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(14.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (key) {
                "shopName", "shopAddress", "shopPhone", "messageTemplate", "halkhataTemplate" -> {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text(title) },
                        minLines = if (key.contains("Template")) 3 else 1,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("বাতিল") }
                        Button(onClick = {
                            val shopName = if (key == "shopName") text else settings.shopName
                            val shopAddress = if (key == "shopAddress") text else settings.shopAddress
                            val shopPhone = if (key == "shopPhone") text else settings.shopPhone
                            val messageTemplate = if (key == "messageTemplate") text else settings.messageTemplate
                            val halkhataTemplate = if (key == "halkhataTemplate") text else settings.halkhataTemplate
                            onSaveShopAndTemplates(shopName, shopAddress, shopPhone, messageTemplate, halkhataTemplate) {
                                scope.launch { snackbar.showSnackbar("সেটিংস সংরক্ষণ করা হয়েছে"); onBack() }
                            }
                        }, modifier = Modifier.weight(1f)) { Text("সংরক্ষণ") }
                    }
                }
                "recoveryEmail" -> {
                    OutlinedTextField(
                        value = if (codeSent) code else text,
                        onValueChange = { if (codeSent) code = it else text = it },
                        label = { Text(if (codeSent) "৬ সংখ্যার যাচাইকরণ কোড" else "নতুন ইমেইল") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = {
                        scope.launch {
                            try {
                                if (codeSent) {
                                    onVerifyRecoveryEmailChange(text, code)
                                    snackbar.showSnackbar("ইমেইল যাচাই হয়েছে")
                                    onBack()
                                } else {
                                    onRequestRecoveryEmailChange(text)
                                    codeSent = true
                                    snackbar.showSnackbar("নতুন ইমেইলে পাঠানো কোড লিখুন")
                                }
                            } catch (_: Exception) {
                                snackbar.showSnackbar("ইমেইল পরিবর্তন করা যায়নি")
                            }
                        }
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (codeSent) "কোড যাচাই করুন" else "ইমেইল পরিবর্তনের কোড পাঠান")
                    }
                }
                "pin" -> {
                    Text(if (settings.pinHash.isNullOrBlank()) "PIN লক বন্ধ আছে।" else "PIN লক চালু আছে।")
                    Button(onClick = { showPin = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (settings.pinHash.isNullOrBlank()) "PIN সেট করুন" else "PIN বদলান")
                    }
                    if (!settings.pinHash.isNullOrBlank()) {
                        OutlinedButton(onClick = {
                            onSetPin(null) { scope.launch { snackbar.showSnackbar("PIN লক বন্ধ করা হয়েছে"); onBack() } }
                        }, modifier = Modifier.fillMaxWidth()) { Text("PIN বন্ধ করুন", color = OverdueRed) }
                    }
                }
                "logout" -> {
                    Text("এই অ্যাকাউন্ট থেকে লগ আউট করবেন?")
                    Button(onClick = { showLogout = true }, modifier = Modifier.fillMaxWidth()) { Text("লগ আউট") }
                }
                "supabaseRestore" -> {
                    SupabaseRestoreSection(
                        restoreRequests = restoreRequests,
                        onSubmit = onSubmitRestoreRequest,
                        snackbar = snackbar,
                        context = context
                    )
                }
                "googleAccount" -> {
                    Text(if (googleAccountEmail.isNullOrBlank()) "Google অ্যাকাউন্ট সংযুক্ত নেই" else "সংযুক্ত: $googleAccountEmail")
                    if (googleAccountEmail.isNullOrBlank()) {
                        Button(onClick = {
                            val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                                .requestEmail().requestScopes(Scope(DriveScopes.DRIVE_FILE)).build()
                            // Google sign-in is launched by the Settings route using a dedicated activity launcher.
                            googleSignInLauncher.launch(GoogleSignIn.getClient(context, options).signInIntent)
                        }, modifier = Modifier.fillMaxWidth()) { Text("Google অ্যাকাউন্ট দিয়ে সাইন ইন") }
                    } else {
                        OutlinedButton(onClick = { onGoogleSignOut { scope.launch { snackbar.showSnackbar("Google সাইন আউট হয়েছে") } } },
                            modifier = Modifier.fillMaxWidth()) { Text("Google অ্যাকাউন্ট সাইন আউট") }
                    }
                }
                "googleBackup" -> {
                    Text("স্বয়ংক্রিয় ব্যাকআপ: প্রতিদিন", color = TextPrimary)
                }
                "driveRestore" -> {
                    OutlinedButton(enabled = !busy, onClick = {
                        busy = true
                        onListBackups { success, message ->
                            busy = false
                            if (success) showDriveFiles = true
                            if (message.isNotBlank()) scope.launch { snackbar.showSnackbar(message) }
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Drive থেকে রিস্টোর করুন") }
                }
                "faq" -> { FaqSection() }
                "feedback" -> {
                    FeedbackSection(snackbar = snackbar, onSubmit = onSubmitFeedback, onDone = onBack)
                }
            }
        }
    }

    if (showPin) SetPinDialog(onDismiss = { showPin = false }, onSave = { pin ->
        showPin = false
        onSetPin(pin) { scope.launch { snackbar.showSnackbar("PIN সংরক্ষণ করা হয়েছে"); onBack() } }
    })
    if (showLogout) AlertDialog(
        onDismissRequest = { showLogout = false },
        title = { Text("লগ আউট করবেন?") },
        confirmButton = { TextButton(onClick = onLogout) { Text("লগ আউট") } },
        dismissButton = { TextButton(onClick = { showLogout = false }) { Text("বাতিল") } }
    )
    if (showDriveFiles) AlertDialog(
        onDismissRequest = { showDriveFiles = false },
        title = { Text("ব্যাকআপ বেছে নিন") },
        text = {
            if (backupFiles.isEmpty()) Text("কোনো ব্যাকআপ ফাইল পাওয়া যায়নি")
            else Column {
                backupFiles.forEach { file ->
                    OutlinedButton(onClick = {
                        showDriveFiles = false
                        onRestoreBackup(file) { _, message -> scope.launch { snackbar.showSnackbar(message) } }
                    }, modifier = Modifier.fillMaxWidth()) { Text("hisab-backup.json") }
                }
            }
        },
        confirmButton = { TextButton(onClick = { showDriveFiles = false }) { Text("বাতিল") } }
    )
}

@Composable
private fun SupabaseRestoreSection(
    restoreRequests: List<RestoreRequest>,
    onSubmit: (String, String, String, String, String, String, String, (Boolean, String) -> Unit) -> Unit,
    snackbar: SnackbarHostState,
    context: android.content.Context
) {
    val latest = restoreRequests.firstOrNull()
    if (latest != null && latest.status != "rejected") {
        val message = when (latest.status) {
            "pending" -> "অনুরোধ অপেক্ষমান আছে। অনুমোদনের জন্য অপেক্ষা করুন।"
            "approved" -> "অনুরোধ অনুমোদিত হয়েছে। ডেটা রিস্টোর করা হচ্ছে।"
            "completed" -> "রিস্টোর সফল হয়েছে।"
            else -> ""
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, DividerColor),
            shape = RoundedCornerShape(14.dp)
        ) { Text(message, modifier = Modifier.padding(14.dp), fontWeight = FontWeight.Bold) }
        return
    }

    var name by remember { mutableStateOf("") }
    var shopName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val allFilled = name.isNotBlank() && shopName.isNotBlank() && phone.isNotBlank() &&
        whatsapp.isNotBlank() && contact.isNotBlank() && email.isNotBlank()

    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("নাম") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("দোকানের নাম") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("মোবাইল নম্বর") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("হোয়াটসঅ্যাপ নম্বর") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("কন্টাক্ট নম্বর") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("রিকভারি ইমেইল") }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("ঠিকানা (ঐচ্ছিক)") }, modifier = Modifier.fillMaxWidth())

    Button(enabled = allFilled, onClick = {
        onSubmit(name, shopName, phone, whatsapp, contact, email, address) { success, message ->
            scope.launch { snackbar.showSnackbar(message) }
            if (success) {
                val details = """
                    রিস্টোর অনুরোধ
                    নাম: $name
                    দোকানের নাম: $shopName
                    মোবাইল নম্বর: $phone
                    হোয়াটসঅ্যাপ নম্বর: $whatsapp
                    কন্টাক্ট নম্বর: $contact
                    রিকভারি ইমেইল: $email
                    ঠিকানা: ${address.ifBlank { "-" }}
                """.trimIndent()
                val whatsappIntent = Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse("https://wa.me/8801717193244?text=${Uri.encode(details)}")
                }
                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:tawsifalislam.if@gmail.com")
                    putExtra(Intent.EXTRA_SUBJECT, "হিসাব রিস্টোর অনুরোধ")
                    putExtra(Intent.EXTRA_TEXT, details)
                }
                context.startActivity(whatsappIntent)
                context.startActivity(Intent.createChooser(emailIntent, "ইমেইল পাঠান"))
            }
        }
    }, modifier = Modifier.fillMaxWidth()) { Text("অনুরোধ পাঠান") }
}

@Composable
private fun SettingsScreenLegacy(
    settings: Settings,
    onBack: () -> Unit,
    onSaveShopAndTemplates: (
        shopName: String,
        shopAddress: String,
        shopPhone: String,
        messageTemplate: String,
        halkhataTemplate: String,
        onSaved: () -> Unit
    ) -> Unit,
    onSetPin: (pin: String?, onDone: () -> Unit) -> Unit,
    onLogout: () -> Unit,
    recoveryEmail: String,
    onRequestRecoveryEmailChange: suspend (String) -> Unit,
    onVerifyRecoveryEmailChange: suspend (String, String) -> Unit,
    googleAccountEmail: String?,
    onGoogleSignInCompleted: (com.google.android.gms.auth.api.signin.GoogleSignInAccount?) -> Unit,
    onGoogleSignOut: (() -> Unit) -> Unit,
    onListBackups: ((Boolean, String) -> Unit) -> Unit,
    backupFiles: List<DriveBackupFile>,
    onRestoreBackup: (DriveBackupFile, (Boolean, String) -> Unit) -> Unit,
    lastBackupText: String,
    driveStatus: String,
    restoreRequests: List<RestoreRequest>,
    onSubmitRestoreRequest: (String, String, String, String, String, String, String, (Boolean, String) -> Unit) -> Unit,
    onRefreshRestoreRequests: ((RestoreRequest?) -> Unit) -> Unit,
    onNavigateEdit: (String) -> Unit
) {
    var shopName by remember(settings.shopName) { mutableStateOf(settings.shopName) }
    var shopAddress by remember(settings.shopAddress) { mutableStateOf(settings.shopAddress) }
    var shopPhone by remember(settings.shopPhone) { mutableStateOf(settings.shopPhone) }
    var messageTemplate by remember(settings.messageTemplate) { mutableStateOf(settings.messageTemplate) }
    var halkhataTemplate by remember(settings.halkhataTemplate) { mutableStateOf(settings.halkhataTemplate) }

    var showPinDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var changedEmail by remember(recoveryEmail) { mutableStateOf(recoveryEmail) }
    var verifiedEmail by remember(recoveryEmail) { mutableStateOf(recoveryEmail) }
    var emailCode by remember { mutableStateOf("") }
    var emailCodeSent by remember { mutableStateOf(false) }
    var emailMessage by remember { mutableStateOf("") }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var driveBusy by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val googleSignInLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            onGoogleSignInCompleted(task.result)
            scope.launch { snackbarHostState.showSnackbar("Google অ্যাকাউন্ট সংযুক্ত হয়েছে") }
        } else {
            scope.launch { snackbarHostState.showSnackbar("Google সাইন ইন বাতিল হয়েছে") }
        }
    }

    val hasPin = !settings.pinHash.isNullOrBlank()

    Scaffold(
        containerColor = Cream,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { HisabTopBar(title = "সেটিংস ও পরিচিতি", onBack = onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, DividerColor),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("পুনরুদ্ধারের ইমেইল", fontWeight = FontWeight.Bold)
                        Text("বর্তমান: $verifiedEmail", color = TextSecondary)
                        OutlinedTextField(
                            value = if (emailCodeSent) emailCode else changedEmail,
                            onValueChange = { if (emailCodeSent) emailCode = it else changedEmail = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(if (emailCodeSent) "৬ সংখ্যার যাচাইকরণ কোড" else "নতুন ইমেইল") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (emailCodeSent) KeyboardType.Number else KeyboardType.Email
                            ),
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    try {
                                        if (emailCodeSent) {
                                            onVerifyRecoveryEmailChange(changedEmail, emailCode)
                                            verifiedEmail = changedEmail
                                            emailCodeSent = false
                                            emailMessage = "ইমেইল যাচাই হয়েছে।"
                                        } else {
                                            onRequestRecoveryEmailChange(changedEmail)
                                            emailCodeSent = true
                                            emailMessage = "নতুন ইমেইলে পাঠানো কোড লিখুন।"
                                        }
                                    } catch (error: Exception) {
                                        Log.e("SettingsScreen", "Recovery email change failed: ${error::class.simpleName}")
                                        emailMessage = "ইমেইল পরিবর্তন করা যায়নি। ঠিকানা বা কোড যাচাই করে আবার চেষ্টা করুন।"
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (emailCodeSent) "কোড যাচাই করুন" else "ইমেইল পরিবর্তনের কোড পাঠান")
                        }
                        if (emailMessage.isNotBlank()) Text(emailMessage, color = TextSecondary)
                    }
                }
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, DividerColor),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Google Drive ব্যাকআপ", fontWeight = FontWeight.Bold, color = DarkTeal)
                        Text(
                            text = if (googleAccountEmail.isNullOrBlank())
                                "Google অ্যাকাউন্ট সংযুক্ত নেই"
                            else "সংযুক্ত অ্যাকাউন্ট: $googleAccountEmail",
                            color = TextSecondary
                        )
                        Text("স্বয়ংক্রিয় ব্যাকআপ: প্রতিদিন", color = TextSecondary)
                        Text(lastBackupText, color = TextSecondary)
                        if (driveStatus.isNotBlank()) Text(driveStatus, color = TextSecondary)

                        if (googleAccountEmail.isNullOrBlank()) {
                            Button(
                                enabled = !driveBusy,
                                onClick = {
                                    val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                                        .requestEmail()
                                        .requestScopes(Scope(DriveScopes.DRIVE_FILE))
                                        .build()
                                    googleSignInLauncher.launch(
                                        GoogleSignIn.getClient(context, options).signInIntent
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Google অ্যাকাউন্ট দিয়ে সাইন ইন")
                            }
                        } else {
                            OutlinedButton(
                                enabled = !driveBusy,
                                onClick = {
                                    driveBusy = true
                                    onListBackups { success, message ->
                                        driveBusy = false
                                        if (success) {
                                            showRestoreDialog = true
                                        }
                                        if (message.isNotBlank()) {
                                            scope.launch { snackbarHostState.showSnackbar(message) }
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Drive থেকে রিস্টোর করুন")
                            }
                            OutlinedButton(
                                onClick = {
                                    onGoogleSignOut {
                                        scope.launch { snackbarHostState.showSnackbar("Google সাইন আউট হয়েছে") }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Google অ্যাকাউন্ট সাইন আউট")
                            }
                        }
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = { showLogoutDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("লগ আউট")
                }
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, DividerColor),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "দোকানের তথ্য",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkTeal
                        )
                        OutlinedTextField(
                            value = shopName,
                            onValueChange = { shopName = it },
                            label = { Text("দোকানের নাম") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = shopAddress,
                            onValueChange = { shopAddress = it },
                            label = { Text("ঠিকানা") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = shopPhone,
                            onValueChange = { shopPhone = it },
                            label = { Text("ফোন নম্বর") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, DividerColor),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "মেসেজ টেমপ্লেট",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkTeal
                        )
                        Text(
                            text = "তাগাদার মেসেজে {নাম} ও {টাকা} ব্যবহার করুন; সব নম্বরে এই একটাই টেমপ্লেট যাবে।",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        OutlinedTextField(
                            value = messageTemplate,
                            onValueChange = { messageTemplate = it },
                            label = { Text("তাগাদা মেসেজ টেমপ্লেট") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = halkhataTemplate,
                            onValueChange = { halkhataTemplate = it },
                            label = { Text("হালখাতার দাওয়াত টেমপ্লেট ({নাম}, {টাকা}, {তারিখ}, {দোকান})") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                onSaveShopAndTemplates(
                                    shopName,
                                    shopAddress,
                                    shopPhone,
                                    messageTemplate,
                                    halkhataTemplate
                                ) {
                                    scope.launch { snackbarHostState.showSnackbar("সেটিংস সংরক্ষণ করা হয়েছে") }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkTeal),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("সব পরিবর্তন সংরক্ষণ করুন", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, DividerColor),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "অ্যাপ লক (PIN নিরাপত্তা)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkTeal
                        )
                        Text(
                            text = if (hasPin) "PIN লক চালু আছে। অ্যাপ খুলতে PIN লাগবে।" else "PIN লক বন্ধ আছে।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (hasPin) JomaGreen else TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showPinDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkTeal),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (hasPin) "PIN বদলান" else "PIN সেট করুন", color = Color.White)
                            }
                            if (hasPin) {
                                OutlinedButton(
                                    onClick = {
                                        onSetPin(null) {
                                            scope.launch { snackbarHostState.showSnackbar("PIN লক বন্ধ করা হয়েছে") }
                                        }
                                    },
                                    border = BorderStroke(1.dp, OverdueRed.copy(alpha = 0.5f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("PIN বন্ধ করুন", color = OverdueRed)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, DividerColor),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.hisab_logo),
                            contentDescription = "হিসাব ওয়ার্ডমার্ক",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(120.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "হিসাব — সংস্করণ ১.০",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "দোকানের দৈনিক হিসাব, বাকির খাতা, দেনার খাতা ও হালখাতা — সম্পূর্ণ অফলাইন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
            item {
                WeblowFooter(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                )
            }
        }
    }

    if (showPinDialog) {
        SetPinDialog(
            onDismiss = { showPinDialog = false },
            onSave = { newPin ->
                showPinDialog = false
                onSetPin(newPin) {
                    scope.launch { snackbarHostState.showSnackbar("PIN সংরক্ষণ করা হয়েছে") }
                }
            }
        )
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("ব্যাকআপ বেছে নিন") },
            text = {
                if (backupFiles.isEmpty()) {
                    Text("এই অ্যাকাউন্টের কোনো ব্যাকআপ ফাইল পাওয়া যায়নি")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        backupFiles.forEach { file ->
                            OutlinedButton(
                                enabled = !driveBusy,
                                onClick = {
                                    showRestoreDialog = false
                                    driveBusy = true
                                    onRestoreBackup(file) { success, message ->
                                        driveBusy = false
                                        scope.launch { snackbarHostState.showSnackbar(message) }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("hisab-backup.json")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRestoreDialog = false }) { Text("বাতিল") }
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("লগ আউট করবেন?") },
            text = { Text("এই ফোনের হিসাব সংরক্ষিত থাকবে।") },
            confirmButton = {
                TextButton(onClick = onLogout) { Text("লগ আউট") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun SetPinDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন PIN সেট করুন", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pin1,
                    onValueChange = { if (it.length <= 8) { pin1 = it; error = null } },
                    label = { Text("নতুন PIN (কমপক্ষে ৪ সংখ্যা)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pin2,
                    onValueChange = { if (it.length <= 8) { pin2 = it; error = null } },
                    label = { Text("আবার PIN লিখুন") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = OverdueRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin1.length < 4 -> error = "PIN কমপক্ষে ৪ সংখ্যার হতে হবে"
                        pin1 != pin2 -> error = "দুইবারের PIN মেলেনি"
                        else -> onSave(pin1)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkTeal)
            ) { Text("সেভ করুন") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}


@Composable
private fun FaqSection() {
    val faqs = listOf(
        "আমার হিসাবের ব্যাকআপ কীভাবে থাকে?" to
            "আপনার হিসাব ফোনে থাকে এবং ইন্টারনেট থাকলে Supabase ক্লাউডে সিঙ্ক হয়। Google অ্যাকাউন্ট সংযুক্ত থাকলে প্রতিদিন নিজে নিজে Google Drive-এও ব্যাকআপ (hisab-backup.json) আপডেট হয় — আলাদা করে বাটন চাপতে হয় না।",
        "ফোন হারালে বা অ্যাপ মুছে গেলে হিসাব ফিরবে তো?" to
            "জী। একই মোবাইল নম্বর, রিকভারি ইমেইল ও PIN দিয়ে আবার লগ ইন করলেই ক্লাউড থেকে হিসাব ফিরে আসবে। Drive ব্যাকআপ থেকেও রিস্টোর করা যায় (সেটিংস → ড্রাইভ থেকে রিস্টোর)।",
        "PIN ভুলে গেলে কী করব?" to
            "লগ ইন পেজে PIN ভুলে গেছি অপশনে আপনার রিকভারি ইমেইলে ৬ সংখ্যার কোড যাবে। কোড দিয়ে নতুন PIN সেট করতে পারবেন। তাই রিকভারি ইমেইলটা নিজের সচল Gmail রাখুন।",
        "ইন্টারনেট ছাড়া অ্যাপ চলবে?" to
            "জী, হিসাব সম্পূর্ণ অফলাইনে চলে। বিক্রি, বাকি, জমা, খরচ — সব ইন্টারনেট ছাড়াই লেখা যাবে। ইন্টারনেট এলে ক্লাউডে সিঙ্ক হয়ে যাবে।",
        "ভয়েস দিয়ে হিসাব লিখব কীভাবে?" to
            "হোম স্ক্রিনের ভয়েস বাটনে চাপ দিয়ে বলুন, যেমন: ‘রহিমের বাকি ৫০০ টাকা’। সংরক্ষণের আগে যাচাই পেজ আসবে — নাম, পণ্য ও টাকা ঠিক করে সংরক্ষণ করুন।",
        "হালখাতা কীভাবে করব?" to
            "হালখাতা মেনু থেকে তারিখ ও দাওয়াতের লেখা ঠিক করে কার্ড বানাতে পারবেন এবং গ্রাহকদের পাঠাতে পারবেন। দাওয়াতের লেখা সেটিংস → হালখাতার দাওয়াত টেমপ্লেট থেকে বদলানো যায়।",
        "বাকির রিমাইন্ডার SMS পাঠালে খরচ হবে?" to
            "অ্যাপ থেকে সরাসরি SMS পাঠালে আপনার সিম অপারেটরের সাধারণ SMS চার্জ কাটবে। WhatsApp দিয়ে পাঠালে SMS চার্জ লাগবে না।",
        "আমার হিসাব অন্য কেউ দেখতে পারবে?" to
            "না। প্রত্যেকের হিসাব আলাদা অ্যাকাউন্টে থাকে, অন্য কোনো ব্যবহারকারী আপনার হিসাব দেখতে পারে না। চাইলে সেটিংস থেকে অ্যাপ লক (PIN) চালু রাখুন।",
        "মতামত বা সমস্যা জানাব কীভাবে?" to
            "সেটিংস → মতামত জানান থেকে লিখে পাঠালেই সরাসরি আমাদের কাছে পৌঁছে যাবে। কোনো মেইল অ্যাপ খুলতে হবে না।"
    )
    var openIndex by remember { mutableStateOf(-1) }
    faqs.forEachIndexed { i, (q, a) ->
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, DividerColor),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                TextButton(onClick = { openIndex = if (openIndex == i) -1 else i },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(0.dp)) {
                    Text(q, color = TextPrimary, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f))
                    Text(if (openIndex == i) "▲" else "▼", color = TextSecondary)
                }
                if (openIndex == i) {
                    Text(a, color = TextSecondary,
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp))
                }
            }
        }
    }
}

@Composable
private fun FeedbackSection(
    snackbar: SnackbarHostState,
    onSubmit: (String, Int?, String, (Boolean, String) -> Unit) -> Unit,
    onDone: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var rating by remember { mutableStateOf(0) }
    var message by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Text("অ্যাপটি কেমন লাগছে? আপনার মতামত লিখে পাঠান — সরাসরি আমাদের ইমেইলে পৌঁছে যাবে।",
        color = TextSecondary)
    OutlinedTextField(value = name, onValueChange = { name = it },
        label = { Text("আপনার নাম (ঐচ্ছিক)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("রেটিং: ", color = TextPrimary, fontWeight = FontWeight.SemiBold)
        (1..5).forEach { star ->
            IconButton(onClick = { rating = if (rating == star) 0 else star }) {
                Icon(
                    imageVector = if (star <= rating)
                        androidx.compose.material.icons.Icons.Default.Star
                    else androidx.compose.material.icons.Icons.Outlined.StarBorder,
                    contentDescription = "$star তারা",
                    tint = if (star <= rating) Color(0xFFF5A623) else TextSecondary
                )
            }
        }
    }
    OutlinedTextField(value = message, onValueChange = { message = it },
        label = { Text("আপনার মতামত লিখুন") }, minLines = 4,
        modifier = Modifier.fillMaxWidth())
    Button(
        enabled = message.isNotBlank() && !sending,
        onClick = {
            sending = true
            onSubmit(name, if (rating == 0) null else rating, message) { success, msg ->
                sending = false
                scope.launch { snackbar.showSnackbar(msg) }
                if (success) onDone()
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) { Text(if (sending) "পাঠানো হচ্ছে…" else "মতামত পাঠান") }
}
