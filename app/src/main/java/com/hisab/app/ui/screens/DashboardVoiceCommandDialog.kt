package com.hisab.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.hisab.app.data.local.entity.Customer
import com.hisab.app.util.BengaliFormat
import com.hisab.app.util.BengaliVoiceParser
import com.hisab.app.util.DashboardVoiceAction
import com.hisab.app.util.DashboardVoiceDraft
import kotlinx.coroutines.delay

@Composable
fun DashboardVoiceCommandDialog(
    knownCustomers: List<Customer>,
    onDismiss: () -> Unit,
    onSave: (
        draft: DashboardVoiceDraft,
        amount: Double,
        name: String,
        village: String,
        description: String,
        onResult: (String?) -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }
    var listening by remember { mutableStateOf(false) }
    var showPermissionExplanation by remember { mutableStateOf(false) }
    var finalTranscript by remember { mutableStateOf("") }
    var liveTranscript by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf<DashboardVoiceDraft?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var stopRequested by remember { mutableStateOf(false) }

    fun makeDraft(text: String) {
        draft = BengaliVoiceParser.parseDashboardCommand(text, knownCustomers)
        liveTranscript = text
    }

    lateinit var startSegment: () -> Unit
    startSegment = {
        val activeRecognizer = recognizer
        if (activeRecognizer == null) {
            errorMessage = "ভয়েস চেনার সার্ভিস পাওয়া যায়নি। Google Speech পরিষেবা ও ডাটা লাগবে।"
            listening = false
        } else {
            activeRecognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    listening = true
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    liveTranscript = listOf(finalTranscript, partial)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit

                override fun onResults(results: Bundle?) {
                    val result = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                        .trim()
                    if (result.isNotBlank()) {
                        finalTranscript = listOf(finalTranscript, result)
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                    }
                    liveTranscript = finalTranscript
                    if (listening && !stopRequested && SystemClock.elapsedRealtime() - startedAt < MAX_LISTENING_MILLIS) {
                        startSegment()
                    } else {
                        listening = false
                        makeDraft(finalTranscript.ifBlank { liveTranscript })
                    }
                }

                override fun onError(error: Int) {
                    if (listening && !stopRequested &&
                        error in setOf(SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT) &&
                        SystemClock.elapsedRealtime() - startedAt < MAX_LISTENING_MILLIS
                    ) {
                        startSegment()
                    } else {
                        listening = false
                        if (finalTranscript.isNotBlank() || liveTranscript.isNotBlank()) {
                            makeDraft(finalTranscript.ifBlank { liveTranscript })
                        } else {
                            errorMessage = when (error) {
                                SpeechRecognizer.ERROR_NETWORK,
                                SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                                SpeechRecognizer.ERROR_SERVER ->
                                    "ভয়েস চেনার জন্য ইন্টারনেট/ডাটা লাগবে — বাকি অ্যাপ অফলাইনেই চলবে।"
                                SpeechRecognizer.ERROR_AUDIO -> "মাইক্রোফোন থেকে শব্দ নেওয়া যায়নি।"
                                SpeechRecognizer.ERROR_NO_MATCH,
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "কথা বোঝা যায়নি। আবার বলুন বা নিজে তথ্য ঠিক করুন।"
                                else -> "ভয়েস চেনা যায়নি। আবার চেষ্টা করুন।"
                            }
                            if (stopRequested) makeDraft("")
                        }
                    }
                }
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 60_000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 60_000L)
            }
            try {
                activeRecognizer.startListening(intent)
                listening = true
            } catch (_: IllegalArgumentException) {
                listening = false
                errorMessage = "ভয়েস চেনার অনুরোধ শুরু করা যায়নি।"
            }
        }
    }

    fun startListening() {
        val permissionGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!permissionGranted) {
            showPermissionExplanation = true
            return
        }
        errorMessage = null
        draft = null
        finalTranscript = ""
        liveTranscript = ""
        stopRequested = false
        startedAt = SystemClock.elapsedRealtime()
        listening = true
        startSegment()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startListening()
        } else {
            errorMessage = "ভয়েসে হিসাব যোগ করতে মাইক্রোফোন ব্যবহারের অনুমতি দিন।"
        }
    }

    DisposableEffect(recognizer) {
        onDispose {
            recognizer?.cancel()
            recognizer?.destroy()
        }
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) startListening() else showPermissionExplanation = true
    }

    LaunchedEffect(listening) {
        if (listening) {
            delay(MAX_LISTENING_MILLIS)
            if (listening) {
                stopRequested = true
                listening = false
                recognizer?.stopListening()
            }
        }
    }

    if (showPermissionExplanation) {
        AlertDialog(
            onDismissRequest = {
                showPermissionExplanation = false
                onDismiss()
            },
            title = { Text("মাইক্রোফোনের অনুমতি") },
            text = {
                Text("আপনার বলা হিসাব বুঝতে মাইক্রোফোন ব্যবহার করা হবে। ভয়েস চেনার জন্য ইন্টারনেট/ডাটা লাগতে পারে; আপনার হিসাব ফোনেই থাকবে।")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPermissionExplanation = false
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                ) { Text("অনুমতি দিন") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPermissionExplanation = false
                        onDismiss()
                    }
                ) { Text("এখন নয়") }
            }
        )
    } else {
        val currentDraft = draft
        if (currentDraft == null) {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("কথা বলে হিসাব যোগ", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (listening) "শুনছি… ধীরে ও স্পষ্ট করে বলুন। সর্বোচ্চ ৬০ সেকেন্ড শুনবে।"
                            else "মাইক্রোফোন চালু করে বলুন: নতুন বাকি রহিম করিমগঞ্জ পাঁচশো টাকা বাকি",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (liveTranscript.isNotBlank()) {
                            Text(
                                text = "শোনা যাচ্ছে: $liveTranscript",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    }
                },
                confirmButton = {
                    if (listening) {
                        Button(
                            onClick = {
                                stopRequested = true
                                listening = false
                                recognizer?.stopListening()
                                if (recognizer == null) makeDraft(liveTranscript)
                            }
                        ) { Text("শোনা বন্ধ") }
                    } else {
                        Button(onClick = ::startListening) { Text("আবার শুনুন") }
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("বন্ধ করুন") }
                }
            )
        } else {
            DashboardVoiceConfirmationDialog(
                draft = currentDraft,
                knownCustomers = knownCustomers,
                errorMessage = errorMessage,
                isSaving = isSaving,
                onDismiss = onDismiss,
                onRetry = ::startListening,
                onSave = { action, customerId, amount, name, village, description ->
                    val confirmedDraft = currentDraft.copy(
                        action = action,
                        matchedCustomerId = customerId
                    )
                    isSaving = true
                    errorMessage = null
                    onSave(confirmedDraft, amount, name, village, description) { error ->
                        isSaving = false
                        errorMessage = error
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardVoiceConfirmationDialog(
    draft: DashboardVoiceDraft,
    knownCustomers: List<Customer>,
    errorMessage: String?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onSave: (DashboardVoiceAction, Long?, Double, String, String, String) -> Unit
) {
    var action by remember(draft.rawText) { mutableStateOf(draft.action) }
    var name by remember(draft.rawText) { mutableStateOf(draft.name) }
    var village by remember(draft.rawText) { mutableStateOf(draft.village) }
    var selectedCustomerId by remember(draft.rawText) { mutableStateOf(draft.matchedCustomerId) }
    var customerMenuExpanded by remember(draft.rawText) { mutableStateOf(false) }
    var amountText by remember(draft.rawText) {
        mutableStateOf(draft.amount?.let { it.toLong().toString() } ?: "")
    }
    var description by remember(draft.rawText) { mutableStateOf(draft.description) }
    var validationError by remember(draft.rawText) { mutableStateOf<String?>(null) }
    val amount = BengaliFormat.parseAmount(amountText)
    val selectedCustomer = knownCustomers.firstOrNull { it.id == selectedCustomerId }
    val canSave = action != null && amount != null && amount > 0 && when (action) {
        DashboardVoiceAction.BAKI -> name.isNotBlank() && village.isNotBlank()
        DashboardVoiceAction.BAKI_JOMA -> selectedCustomer != null
        DashboardVoiceAction.SALE, DashboardVoiceAction.EXPENSE -> true
        null -> false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("হিসাবটি নিশ্চিত করুন", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (draft.rawText.isBlank()) "কথা বোঝা যায়নি। আবার বলুন অথবা নিচে তথ্য ঠিক করুন।"
                    else "শোনা গেছে: “${draft.rawText}”",
                    style = MaterialTheme.typography.bodySmall
                )
                listOf(
                    listOf(DashboardVoiceAction.BAKI, DashboardVoiceAction.BAKI_JOMA),
                    listOf(DashboardVoiceAction.SALE, DashboardVoiceAction.EXPENSE)
                ).forEach { rowActions ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowActions.forEach { option ->
                            FilterChip(
                                selected = action == option,
                                onClick = { action = option; validationError = null },
                                label = { Text(option.bengaliLabel) }
                            )
                        }
                    }
                }
                if (action == DashboardVoiceAction.BAKI) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            selectedCustomerId = null
                            validationError = null
                        },
                        label = { Text("নাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = village,
                        onValueChange = {
                            village = it
                            selectedCustomerId = null
                            validationError = null
                        },
                        label = { Text("গ্রাম / এলাকা") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (action == DashboardVoiceAction.BAKI_JOMA) {
                    ExposedDropdownMenuBox(
                        expanded = customerMenuExpanded,
                        onExpandedChange = { customerMenuExpanded = !customerMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedCustomer?.let { "${it.name} • ${it.village}" }.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("কাস্টমার") },
                            placeholder = { Text("কাস্টমার বেছে নিন") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerMenuExpanded)
                            },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = customerMenuExpanded,
                            onDismissRequest = { customerMenuExpanded = false }
                        ) {
                            knownCustomers.forEach { customer ->
                                DropdownMenuItem(
                                    text = { Text("${customer.name} • ${customer.village.ifBlank { "-" }}") },
                                    onClick = {
                                        selectedCustomerId = customer.id
                                        name = customer.name
                                        village = customer.village
                                        customerMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    if (selectedCustomer == null) {
                        Text(
                            text = if (knownCustomers.isEmpty()) "বাকি জমার জন্য আগে কাস্টমার যোগ করুন।"
                            else "বাকি জমার সঠিক কাস্টমার বেছে নিন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("বিবরণ (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; validationError = null },
                    label = { Text("টাকার অঙ্ক (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "সংরক্ষণের আগে নাম, গ্রাম, টাকা ও হিসাবের ধরন মিলিয়ে নিন।",
                    style = MaterialTheme.typography.bodySmall
                )
                validationError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(
                enabled = canSave && !isSaving,
                onClick = {
                    val selectedAction = action
                    val parsedAmount = amount
                    if (selectedAction == null || parsedAmount == null || parsedAmount <= 0) {
                        validationError = "সঠিক হিসাবের ধরন ও টাকার অঙ্ক দিন।"
                    } else if (selectedAction == DashboardVoiceAction.BAKI &&
                        (name.isBlank() || village.isBlank())
                    ) {
                        validationError = "বাকির জন্য নাম ও গ্রাম লিখুন।"
                    } else if (selectedAction == DashboardVoiceAction.BAKI_JOMA &&
                        selectedCustomer == null
                    ) {
                        validationError = "বাকি জমার কাস্টমার বেছে নিন।"
                    } else {
                        onSave(
                            selectedAction,
                            selectedCustomer?.id,
                            parsedAmount,
                            name.trim(),
                            village.trim(),
                            description.trim()
                        )
                    }
                }
            ) {
                Text(if (isSaving) "সংরক্ষণ হচ্ছে…" else "নিশ্চিত করে সংরক্ষণ")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onRetry, enabled = !isSaving) { Text("আবার বলুন") }
                TextButton(onClick = onDismiss, enabled = !isSaving) { Text("বাতিল") }
            }
        }
    )
}

private const val MAX_LISTENING_MILLIS = 60_000L
