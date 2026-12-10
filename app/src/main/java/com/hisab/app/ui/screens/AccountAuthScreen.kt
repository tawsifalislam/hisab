package com.hisab.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import android.util.Log
import com.hisab.app.HisabApp
import com.hisab.app.R
import com.hisab.app.data.repository.AccountAuthException
import com.hisab.app.data.repository.AccountSession
import com.hisab.app.data.repository.AuthRepository
import com.hisab.app.data.repository.RestoreSnapshot
import com.hisab.app.ui.components.WeblowFooter
import com.hisab.app.ui.theme.Cream
import com.hisab.app.ui.theme.DarkTeal
import com.hisab.app.worker.CloudSyncWorker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.IOException
import java.nio.channels.UnresolvedAddressException

@Composable
fun AccountAuthScreen(
    app: HisabApp,
    initialSession: AccountSession?,
    onAuthenticated: (AccountSession) -> Unit
) {
    var mode by remember { mutableStateOf(if (initialSession == null) "login" else "restore") }
    var name by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var restoreFor by remember { mutableStateOf(initialSession) }
    var restoreSnapshot by remember { mutableStateOf<RestoreSnapshot?>(null) }
    val scope = rememberCoroutineScope()

    fun withProgress(action: suspend () -> Unit) {
        scope.launch {
            loading = true
            message = ""
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: AccountAuthException) {
                message = error.message ?: "অ্যাকাউন্টে প্রবেশ করা যায়নি।"
            } catch (error: Exception) {
                Log.e("AccountAuthScreen", "Account operation failed: ${error::class.simpleName}")
                message = "অনুরোধটি সম্পন্ন হয়নি। ইন্টারনেট, নম্বর, পিন বা ইমেইল যাচাই করে আবার চেষ্টা করুন।"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(initialSession?.userId) {
        if (initialSession != null && !app.isAccountReady(initialSession.userId)) {
            loading = true
            try {
                restoreFor = initialSession
                restoreSnapshot = app.cloudSyncRepository.download(initialSession.userId)
                mode = "restore"
            } catch (error: Exception) {
                Log.e("AccountAuthScreen", "Restore preview failed: ${error::class.simpleName}")
                message = "ক্লাউডের তথ্য আনা যায়নি। ইন্টারনেট সংযোগ যাচাই করে আবার চেষ্টা করুন।"
            } finally {
                loading = false
            }
        }
    }

    Surface(color = Cream, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.hisab_logo),
                contentDescription = "হিসাব লোগো",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(72.dp).align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = when (mode) {
                    "register" -> "নতুন অ্যাকাউন্ট"
                    "recovery", "recovery_code" -> "পিন পুনরুদ্ধার"
                    "restore" -> "ক্লাউডের হিসাব পুনরুদ্ধার"
                    else -> "হিসাবে লগইন"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = DarkTeal
            )
            Spacer(Modifier.height(18.dp))

            when (mode) {
                "register" -> {
                    AuthField(name, { name = it }, "আপনার নাম", KeyboardType.Text)
                    AuthField(mobile, { mobile = it }, "মোবাইল নম্বর (০১XXXXXXXXX)", KeyboardType.Phone)
                    AuthField(email, { email = it }, "পুনরুদ্ধারের ইমেইল", KeyboardType.Email)
                    Text("পিন ভুলে গেলে এই ইমেইলে যাচাইকরণ কোড পাঠানো হবে।", modifier = Modifier.padding(vertical = 8.dp))
                    AuthField(pin, { pin = it }, "৪ সংখ্যার পিন", KeyboardType.NumberPassword, true)
                    AuthField(confirmPin, { confirmPin = it }, "পিন নিশ্চিত করুন", KeyboardType.NumberPassword, true)
                    PrimaryAction("অ্যাকাউন্ট তৈরি করুন", loading) {
                        if (pin != confirmPin) {
                            message = "দুটি পিন মেলেনি।"
                        } else {
                            withProgress {
                                val account = app.authRepository.register(name, mobile, email, pin)
                                app.cloudSyncRepository.claimLegacyLocalData(account.userId)
                                app.setAccountReady(account.userId, true)
                                app.saveOfflineAccount(account, pin)
                                CloudSyncWorker.enqueueImmediate(app)
                                onAuthenticated(account)
                            }
                        }
                    }
                    TextButton(onClick = { mode = "login"; message = "" }) { Text("আগে থেকেই অ্যাকাউন্ট আছে? লগইন") }
                }
                "recovery" -> {
                    AuthField(mobile, { mobile = it }, "মোবাইল নম্বর (০১XXXXXXXXX)", KeyboardType.Phone)
                    AuthField(email, { email = it }, "অ্যাকাউন্টের পুনরুদ্ধার ইমেইল", KeyboardType.Email)
                    PrimaryAction("ইমেইলে কোড পাঠান", loading) {
                        withProgress {
                            app.authRepository.sendPinRecoveryCode(mobile, email)
                            mode = "recovery_code"
                            message = "ইমেইলে পাঠানো কোড লিখুন।"
                        }
                    }
                    TextButton(onClick = { mode = "login"; message = "" }) { Text("লগইনে ফিরে যান") }
                }
                "recovery_code" -> {
                    AuthField(code, { code = it }, "৬ সংখ্যার কোড", KeyboardType.Number)
                    AuthField(pin, { pin = it }, "নতুন ৪ সংখ্যার পিন", KeyboardType.NumberPassword, true)
                    AuthField(confirmPin, { confirmPin = it }, "নতুন পিন নিশ্চিত করুন", KeyboardType.NumberPassword, true)
                    PrimaryAction("পিন পরিবর্তন করুন", loading) {
                        if (pin != confirmPin) {
                            message = "দুটি পিন মেলেনি।"
                        } else {
                            withProgress {
                                app.authRepository.resetPin(mobile, email, code, pin)
                                val account = app.authRepository.currentSession()
                                    ?: error("No active recovery session")
                                app.saveOfflineAccount(account, pin)
                                restoreFor = account
                                mode = "recovery_restore"
                                restoreSnapshot = app.cloudSyncRepository.download(account.userId)
                                mode = "restore"
                            }
                        }
                    }
                }
                "recovery_restore" -> {
                    Text("পিন পরিবর্তন হয়েছে। ক্লাউডের তথ্য পুনরুদ্ধারের সারাংশ আনুন।")
                    PrimaryAction("ক্লাউডের তথ্য দেখুন", loading) {
                        withProgress {
                            val account = restoreFor ?: error("No active recovery session")
                            restoreSnapshot = app.cloudSyncRepository.download(account.userId)
                            mode = "restore"
                        }
                    }
                }
                "restore" -> {
                    val snapshot = restoreSnapshot
                    Text(
                        if (snapshot == null) "ক্লাউডের তথ্যের সারাংশ লোড হচ্ছে।"
                        else "এই অ্যাকাউন্টের ক্লাউডে ${snapshot.totalRows}টি তথ্য পাওয়া গেছে। নিশ্চিত করলে ফোনের অফলাইন পরিবর্তন ও ক্লাউডের তথ্য মিলিয়ে নেওয়া হবে; অন্য অ্যাকাউন্টের তথ্য অপরিবর্তিত থাকবে।"
                    )
                    Spacer(Modifier.height(8.dp))
                    snapshot?.let {
                        Text("কাস্টমার: ${it.customers.size}  •  বাকি: ${it.ledger.size}")
                        Text("বিক্রি: ${it.sales.size}  •  খরচ: ${it.expenses.size}")
                        Text("দেনা: ${it.dena.size}  •  সরবরাহকারী: ${it.suppliers.size}")
                    }
                    PrimaryAction("তথ্য নিশ্চিত করে পুনরুদ্ধার", loading || snapshot == null) {
                        withProgress {
                            val account = restoreFor ?: error("No signed-in account")
                            restoreSnapshot ?: error("Restore preview missing")
                            app.cloudSyncRepository.syncAccount(account.userId)
                            val googleAccount = com.google.android.gms.auth.api.signin.GoogleSignIn
                                .getLastSignedInAccount(app)
                            if (googleAccount != null) {
                                app.driveBackupRepository.backup(account.userId, googleAccount)
                            }
                            app.setAccountReady(account.userId, true)
                            onAuthenticated(account)
                        }
                    }
                    if (snapshot == null) {
                        TextButton(onClick = {
                            withProgress {
                                val account = restoreFor ?: error("No signed-in account")
                                restoreSnapshot = app.cloudSyncRepository.download(account.userId)
                            }
                        }) { Text("আবার চেষ্টা করুন") }
                    }
                    TextButton(onClick = {
                        withProgress {
                            val ownerId = restoreFor?.userId
                            try {
                                app.authRepository.signOut()
                            } finally {
                                app.clearLocalSession(ownerId)
                                restoreFor = null
                                restoreSnapshot = null
                                mode = "login"
                            }
                        }
                    }) { Text("লগআউট করে ফিরে যান") }
                }
                else -> {
                    AuthField(mobile, { mobile = it }, "মোবাইল নম্বর (০১XXXXXXXXX)", KeyboardType.Phone)
                    AuthField(email, { email = it }, "অ্যাকাউন্টের পুনরুদ্ধারের ইমেইল", KeyboardType.Email)
                    AuthField(pin, { pin = it }, "৪ সংখ্যার পিন", KeyboardType.NumberPassword, true)
                    PrimaryAction("লগইন", loading) {
                        withProgress {
                            if (!AuthRepository.isValidMobile(mobile)) {
                                throw AccountAuthException("সঠিক ১১ সংখ্যার মোবাইল নম্বর দিন।")
                            }
                            if (!AuthRepository.isValidPin(pin)) {
                                throw AccountAuthException("৪ সংখ্যার পিন দিন।")
                            }
                            val account = try {
                                app.authRepository.signIn(mobile, email, pin)
                            } catch (error: CancellationException) {
                                throw error
                            } catch (error: Exception) {
                                val localAccount = app.offlineAccount() ?: run {
                                    if (app.hasInternetConnection() && !error.isNetworkFailure()) throw error
                                    throw AccountAuthException("প্রথমবার লগইন করতে ইন্টারনেট সংযোগ প্রয়োজন।")
                                }
                                if (localAccount.phone != AuthRepository.normalizePhone(mobile)) throw error
                                if (!app.isAccountReady(localAccount.userId)) {
                                    throw AccountAuthException("প্রথমবার হিসাব চালু করতে ইন্টারনেট সংযোগ প্রয়োজন।")
                                }
                                if (!app.verifyOfflinePin(localAccount, pin)) {
                                    throw AccountAuthException("পিনটি সঠিক নয়।")
                                }
                                CloudSyncWorker.enqueueImmediate(app)
                                onAuthenticated(localAccount)
                                return@withProgress
                            }
                            app.saveOfflineAccount(account, pin)
                            if (app.isAccountReady(account.userId)) {
                                CloudSyncWorker.enqueueImmediate(app)
                                onAuthenticated(account)
                                return@withProgress
                            }
                            restoreFor = account
                            restoreSnapshot = app.cloudSyncRepository.download(account.userId)
                            mode = "restore"
                        }
                    }
                    TextButton(onClick = { mode = "register"; message = "" }) { Text("নতুন অ্যাকাউন্ট খুলুন") }
                    TextButton(onClick = { mode = "recovery"; message = "" }) { Text("পিন ভুলে গেছেন?") }
                }
            }

            if (message.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(message, color = MaterialTheme.colorScheme.error)
            }
            if (loading) {
                Spacer(Modifier.height(12.dp))
                CircularProgressIndicator()
            }
            Spacer(Modifier.height(20.dp))
            WeblowFooter()
        }
    }
}

private fun Throwable.isNetworkFailure(): Boolean {
    var cause: Throwable? = this
    while (cause != null) {
        if (cause is IOException || cause is UnresolvedAddressException) return true
        cause = cause.cause
    }
    return false
}

@Composable
private fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType,
    password: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        singleLine = true
    )
}

@Composable
private fun PrimaryAction(
    label: String,
    disabled: Boolean,
    onClick: () -> Unit
) {
    Button(onClick = onClick, enabled = !disabled, modifier = Modifier.fillMaxWidth()) {
        Text(label)
    }
}
