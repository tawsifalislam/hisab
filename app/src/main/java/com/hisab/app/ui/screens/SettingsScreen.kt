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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.hisab.app.R
import com.hisab.app.data.repository.DriveBackupFile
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
    onBackupNow: ((Boolean, String) -> Unit) -> Unit,
    onListBackups: ((Boolean, String) -> Unit) -> Unit,
    backupFiles: List<DriveBackupFile>,
    onRestoreBackup: (DriveBackupFile, (Boolean, String) -> Unit) -> Unit,
    lastBackupText: String,
    driveStatus: String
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
                            Button(
                                enabled = !driveBusy,
                                onClick = {
                                    driveBusy = true
                                    onBackupNow { success, message ->
                                        driveBusy = false
                                        scope.launch { snackbarHostState.showSnackbar(message) }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("এখনই ব্যাকআপ নিন")
                            }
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
                    colors = CardDefaults.cardColors(containerColor = DarkTealContainer),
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
                            color = Color.White
                        )
                        Text(
                            text = "দোকানের দৈনিক হিসাব, বাকির খাতা, দেনার খাতা ও হালখাতা — সম্পূর্ণ অফলাইন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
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
