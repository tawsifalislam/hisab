package com.hisab.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.ContextCompat
import com.hisab.app.data.local.entity.Customer
import com.hisab.app.ui.theme.PrimaryGreen
import com.hisab.app.ui.theme.TextPrimary
import com.hisab.app.util.BengaliFormat
import com.hisab.app.util.BengaliVoiceParser
import com.hisab.app.util.DashboardVoiceAction
import com.hisab.app.util.DashboardVoiceDraft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DashboardVoiceCommandDialog(
    knownCustomers: List<Customer>,
    knownProducts: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        draft: DashboardVoiceDraft,
        amount: Double,
        name: String,
        village: String,
        description: String,
        product: String,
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
    var restartPending by remember { mutableStateOf(false) }
    var preferredAction by remember { mutableStateOf(DashboardVoiceAction.BAKI) }
    var showVoiceSettings by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    fun makeDraft(text: String) {
        errorMessage = null
        val receivedText = text.trim()
        val parsedDraft = BengaliVoiceParser.parseDashboardCommand(
            receivedText,
            knownCustomers,
            preferredAction,
            knownProducts
        )
        draft = parsedDraft.copy(
            action = when (parsedDraft.action) {
                DashboardVoiceAction.BAKI_JOMA,
                DashboardVoiceAction.SALE,
                DashboardVoiceAction.EXPENSE -> parsedDraft.action
                else -> preferredAction
            }
        )
        liveTranscript = receivedText
        if (receivedText.isBlank()) {
            errorMessage = "কথা বোঝা যায়নি। আবার বলুন বা নিজে তথ্য ঠিক করুন।"
        }
    }

    lateinit var startSegment: () -> Unit
    fun restartSegmentAfterDelay() {
        restartPending = true
        coroutineScope.launch {
            delay(400L)
            restartPending = false
            val elapsed = SystemClock.elapsedRealtime() - startedAt
            if (!stopRequested && listening && elapsed < MAX_LISTENING_MILLIS) {
                startSegment()
            } else if (!stopRequested && listening) {
                stopRequested = true
                listening = false
                recognizer?.stopListening()
                if (draft == null) makeDraft(finalTranscript.ifBlank { liveTranscript })
            }
        }
    }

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
                    liveTranscript = BengaliVoiceParser.normalizeTranscript(
                        listOf(finalTranscript, partial)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                    )
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit

                override fun onResults(results: Bundle?) {
                    val result = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                        .trim()
                    if (result.isNotBlank()) {
                        val previous = finalTranscript.trim()
                        finalTranscript = when {
                            previous.isBlank() -> result
                            previous.contains(result) || previous == result -> previous
                            result.contains(previous) -> result
                            else -> "$previous $result"
                        }.let(BengaliVoiceParser::normalizeTranscript)
                    }
                    liveTranscript = finalTranscript
                    if (stopRequested) {
                        listening = false
                        if (draft == null) makeDraft(finalTranscript.ifBlank { liveTranscript })
                    } else if (SystemClock.elapsedRealtime() - startedAt >= MAX_LISTENING_MILLIS) {
                        stopRequested = true
                        listening = false
                        if (draft == null) makeDraft(finalTranscript.ifBlank { liveTranscript })
                    } else {
                        restartSegmentAfterDelay()
                    }
                }

                override fun onError(error: Int) {
                    if (stopRequested) {
                        listening = false
                        if (draft == null) makeDraft(finalTranscript.ifBlank { liveTranscript })
                    } else if (SystemClock.elapsedRealtime() - startedAt >= MAX_LISTENING_MILLIS) {
                        stopRequested = true
                        listening = false
                        if (draft == null) makeDraft(finalTranscript.ifBlank { liveTranscript })
                    } else {
                        restartSegmentAfterDelay()
                    }
                }
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 30_000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 30_000L)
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
        restartPending = false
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
                if (draft == null) makeDraft(finalTranscript.ifBlank { liveTranscript })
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
    }

    val currentDraft = draft
    if (!showPermissionExplanation && currentDraft == null) {
        VoiceListeningScreen(
            listening = listening,
            liveTranscript = liveTranscript,
            errorMessage = errorMessage,
            preferredAction = preferredAction,
            onPreferredActionChange = { preferredAction = it },
            onDismiss = onDismiss,
            onOpenSettings = { showVoiceSettings = true },
            onStartListening = ::startListening,
            onStopListening = {
                stopRequested = true
                listening = false
                recognizer?.stopListening()
                if (recognizer == null || restartPending) {
                    if (draft == null) makeDraft(finalTranscript.ifBlank { liveTranscript })
                }
            }
        )
    } else if (!showPermissionExplanation && currentDraft != null) {
        DashboardVoiceConfirmationDialog(
            draft = currentDraft,
            knownCustomers = knownCustomers,
            errorMessage = errorMessage,
            isSaving = isSaving,
            onDismiss = onDismiss,
            onRetry = ::startListening,
            onSave = { action, customerId, amount, name, village, description, product ->
                val confirmedDraft = currentDraft.copy(
                    action = action,
                    matchedCustomerId = customerId
                )
                isSaving = true
                errorMessage = null
                onSave(confirmedDraft, amount, name, village, description, product) { error ->
                    isSaving = false
                    errorMessage = error
                }
            }
        )
    }

    if (showVoiceSettings) {
        AlertDialog(
            onDismissRequest = { showVoiceSettings = false },
            title = { Text("ভয়েস সেটিংস", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ভাষা: বাংলা")
                    Text("সর্বোচ্চ শোনার সময়: ৩০ সেকেন্ড")
                }
            },
            confirmButton = {
                TextButton(onClick = { showVoiceSettings = false }) { Text("ঠিক আছে") }
            }
        )
    }
}

@Composable
private fun VoiceListeningScreen(
    listening: Boolean,
    liveTranscript: String,
    errorMessage: String?,
    preferredAction: DashboardVoiceAction,
    onPreferredActionChange: (DashboardVoiceAction) -> Unit,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.White,
            shape = RectangleShape
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .background(Color.White)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন")
                    }
                    Text(
                        text = "কথা বলে হিসাব যোগ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "ভয়েস সেটিংস")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilterChip(
                        selected = preferredAction == DashboardVoiceAction.BAKI,
                        onClick = { onPreferredActionChange(DashboardVoiceAction.BAKI) },
                        label = { Text("বাকি") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xFFF1F2F1),
                            labelColor = TextPrimary,
                            selectedContainerColor = PrimaryGreen,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = preferredAction == DashboardVoiceAction.BAKI_JOMA,
                        onClick = { onPreferredActionChange(DashboardVoiceAction.BAKI_JOMA) },
                        label = { Text("জমা") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xFFF1F2F1),
                            labelColor = TextPrimary,
                            selectedContainerColor = PrimaryGreen,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (listening) "শুনছি..." else "শুনতে প্রস্তুত",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "যেমন বলুন “রহিম ৫০০ টাকা বাকি”",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    if (liveTranscript.isNotBlank()) {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "শোনা যাচ্ছে: $liveTranscript",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PrimaryGreen,
                            textAlign = TextAlign.Center
                        )
                    }
                    errorMessage?.let {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                VoiceMicButton(
                    listening = listening,
                    onClick = if (listening) onStopListening else onStartListening,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Text(
                    text = "সর্বোচ্চ ৩০ সেকেন্ড শুনবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun VoiceMicButton(
    listening: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "voice-mic-pulse")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (listening) 1.18f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voice-mic-pulse-scale"
    )
    Box(
        modifier = modifier.size(156.dp),
        contentAlignment = Alignment.Center
    ) {
        if (listening) {
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .graphicsLayer {
                        scaleX = pulse
                        scaleY = pulse
                    }
                    .border(2.dp, PrimaryGreen.copy(alpha = 0.35f), CircleShape)
            )
        }
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(PrimaryGreen)
        ) {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = "মাইক্রোফোন",
                tint = Color.White,
                modifier = Modifier.size(42.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun DashboardVoiceConfirmationDialog(
    draft: DashboardVoiceDraft,
    knownCustomers: List<Customer>,
    errorMessage: String?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onSave: (DashboardVoiceAction, Long?, Double, String, String, String, String) -> Unit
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
    var product by remember(draft.rawText) { mutableStateOf(draft.product) }
    var validationError by remember(draft.rawText) { mutableStateOf<String?>(null) }
    val focusScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val nameRequester = remember { BringIntoViewRequester() }
    val villageRequester = remember { BringIntoViewRequester() }
    val productRequester = remember { BringIntoViewRequester() }
    val descriptionRequester = remember { BringIntoViewRequester() }
    val amountRequester = remember { BringIntoViewRequester() }

    fun bringFieldIntoView(requester: BringIntoViewRequester): Modifier =
        Modifier
            .bringIntoViewRequester(requester)
            .onFocusChanged { focusState ->
                if (focusState.isFocused) {
                    focusScope.launch {
                        delay(300)
                        requester.bringIntoView()
                    }
                }
            }

    val amount = BengaliFormat.parseAmount(amountText)
    val selectedCustomer = knownCustomers.firstOrNull { it.id == selectedCustomerId }
    val canSave = action != null && amount != null && amount > 0 && when (action) {
        DashboardVoiceAction.BAKI -> name.isNotBlank() && village.isNotBlank()
        DashboardVoiceAction.BAKI_JOMA -> selectedCustomer != null
        DashboardVoiceAction.SALE, DashboardVoiceAction.EXPENSE -> true
        null -> false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.apply {
                setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT
                )
                setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                // Keep IME handling in one place; the dialog window itself never resizes.
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(Modifier.padding(24.dp)) {
                    Text(
                        "হিসাবটি নিশ্চিত করুন",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(Modifier.height(16.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 520.dp)
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        modifier = Modifier.fillMaxWidth().then(bringFieldIntoView(nameRequester))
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
                        modifier = Modifier.fillMaxWidth().then(bringFieldIntoView(villageRequester))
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(bringFieldIntoView(descriptionRequester))
                    )
                }
                if (action != DashboardVoiceAction.EXPENSE) {
                    OutlinedTextField(
                        value = product,
                        onValueChange = { product = it },
                        label = { Text("পণ্য (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(bringFieldIntoView(productRequester))
                    )
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; validationError = null },
                    label = { Text("টাকার অঙ্ক (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(bringFieldIntoView(amountRequester))
                )
                Text(
                    text = "সংরক্ষণের আগে নাম, গ্রাম, টাকা ও হিসাবের ধরন মিলিয়ে নিন।",
                    style = MaterialTheme.typography.bodySmall
                )
                validationError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onRetry, enabled = !isSaving) { Text("আবার বলুন") }
                        TextButton(onClick = onDismiss, enabled = !isSaving) { Text("বাতিল") }
                        Spacer(Modifier.width(8.dp))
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
                                        description.trim(),
                                        product.trim()
                                    )
                                }
                            }
                        ) {
                            Text(if (isSaving) "সংরক্ষণ হচ্ছে…" else "নিশ্চিত করে সংরক্ষণ")
                        }
                    }
                }
            }
        }
    }
}

private const val MAX_LISTENING_MILLIS = 30_000L
