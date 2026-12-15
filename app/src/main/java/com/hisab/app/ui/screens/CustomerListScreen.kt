package com.hisab.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.ContextCompat
import com.hisab.app.data.local.entity.Customer
import com.hisab.app.data.local.entity.EntryType
import com.hisab.app.data.repository.CustomerSummary
import com.hisab.app.ui.components.DateSelectorRow
import com.hisab.app.ui.components.EmptyStateView
import com.hisab.app.ui.components.HisabTopBar
import com.hisab.app.ui.components.PartyFormDialog
import com.hisab.app.ui.theme.BrightTeal
import com.hisab.app.ui.theme.Cream
import com.hisab.app.ui.theme.DarkTeal
import com.hisab.app.ui.theme.DividerColor
import com.hisab.app.ui.theme.JomaGreen
import com.hisab.app.ui.theme.OverdueRed
import com.hisab.app.ui.theme.OverdueRedBg
import com.hisab.app.ui.theme.TextPrimary
import com.hisab.app.ui.theme.TextSecondary
import com.hisab.app.ui.viewmodel.CustomerListUiState
import com.hisab.app.util.BengaliFormat
import com.hisab.app.util.BengaliVoiceParser
import com.hisab.app.util.ParsedVoiceEntry
import kotlinx.coroutines.launch

@Composable
fun CustomerListScreen(
    uiState: CustomerListUiState,
    onBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onVillageSelected: (String?) -> Unit,
    onAddCustomer: (name: String, phone: String, village: String) -> Unit,
    onCustomerClick: (Long) -> Unit,
    onBulkTagadaClick: () -> Unit,
    findMatchingCustomer: suspend (name: String, village: String) -> Customer?,
    onSaveVoiceEntry: (
        name: String,
        village: String,
        phone: String,
        amount: Double,
        type: EntryType,
        date: Long,
        description: String,
        onDone: (Long) -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var pendingVoiceEntry by remember { mutableStateOf<ParsedVoiceEntry?>(null) }
    var matchedCustomer by remember { mutableStateOf<Customer?>(null) }

    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    DisposableEffect(speechRecognizer) {
        onDispose {
            speechRecognizer?.destroy()
        }
    }

    fun startVoiceRecognition() {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            scope.launch {
                snackbarHostState.showSnackbar("ভয়েস চেনার সার্ভিস পাওয়া যায়নি (ডাটা ও Google অ্যাপ লাগবে) — বাকি অ্যাপ অফলাইনেই চলবে।")
            }
            return
        }

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}

            override fun onError(error: Int) {
                isListening = false
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                    SpeechRecognizer.ERROR_SERVER ->
                        "ভয়েস চেনার জন্য ইন্টারনেট/ডাটা লাগবে — বাকি অ্যাপ অফলাইনেই চলবে।"
                    SpeechRecognizer.ERROR_AUDIO -> "মাইক্রোফোন থেকে শব্দ নেওয়া যায়নি।"
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        "কথা বোঝা যায়নি। যেমন বলুন: \"রহিম, সোনাপুর, পাঁচশো টাকা বাকি\""
                    else -> "ভয়েস চেনা যায়নি (ইন্টারনেট সংযোগ পরীক্ষা করুন)।"
                }
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (text.isNullOrBlank()) {
                    scope.launch { snackbarHostState.showSnackbar("কোনো কথা শোনা যায়নি।") }
                    return
                }
                val parsed = BengaliVoiceParser.parse(text)
                scope.launch {
                    matchedCustomer = findMatchingCustomer(parsed.name, parsed.village)
                    pendingVoiceEntry = parsed
                }
            }
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        isListening = true
        recognizer.startListening(intent)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceRecognition()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("ভয়েসে বাকি যোগ করতে মাইক্রোফোন অনুমতি দিন।")
            }
        }
    }

    fun onMicClicked() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startVoiceRecognition()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Scaffold(
        containerColor = Cream,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            HisabTopBar(
                title = "বাকির খাতা",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onBulkTagadaClick) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "সবাইকে তাগাদা")
                    }
                    IconButton(onClick = ::onMicClicked) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "ভয়েসে বাকি যোগ",
                            tint = if (isListening) BrightTeal else Color.White
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddCustomerDialog = true },
                containerColor = DarkTeal,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "নতুন ব্যক্তি যোগ")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Top Summary Banner
            Surface(color = DarkTeal, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (uiState.selectedVillage == null) "সব মিলিয়ে মোট বাকি" else "${uiState.selectedVillage} — মোট বাকি",
                                style = MaterialTheme.typography.labelMedium,
                                color = BrightTeal
                            )
                            Text(
                                text = BengaliFormat.formatTaka(
                                    if (uiState.selectedVillage == null) uiState.totalAllBaki else uiState.filteredTotalBaki
                                ),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Button(
                            onClick = ::onMicClicked,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isListening) BrightTeal else Color.White.copy(alpha = 0.16f)
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                Icons.Default.Mic,
                                contentDescription = null,
                                tint = if (isListening) DarkTeal else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isListening) "শুনছি..." else "ভয়েসে লিখুন",
                                color = if (isListening) DarkTeal else Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Search bar
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("নাম বা ফোন নম্বর দিয়ে খুঁজুন") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )

            // Village Filter Chips
            if (uiState.villageTotals.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.selectedVillage == null,
                        onClick = { onVillageSelected(null) },
                        label = { Text("সব (${BengaliFormat.formatTaka(uiState.totalAllBaki)})") }
                    )
                    uiState.villageTotals.forEach { vt ->
                        FilterChip(
                            selected = uiState.selectedVillage == vt.village,
                            onClick = { onVillageSelected(vt.village) },
                            label = {
                                Text("${vt.village} (${BengaliFormat.formatTaka(vt.totalBaki)})")
                            }
                        )
                    }
                }
            }

            if (uiState.filteredCustomers.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.PersonAdd,
                    message = "কোনো কাস্টমার পাওয়া যায়নি — নিচের + বাটনে যোগ করুন",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.filteredCustomers, key = { it.customer.id }) { item ->
                        CustomerOneLineCard(
                            summary = item,
                            onClick = { onCustomerClick(item.customer.id) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showAddCustomerDialog) {
        PartyFormDialog(
            title = "নতুন ব্যক্তি যোগ করুন",
            nameLabel = "নাম",
            onDismiss = { showAddCustomerDialog = false },
            onSave = { name, phone, village ->
                onAddCustomer(name, phone, village)
                showAddCustomerDialog = false
            }
        )
    }

    pendingVoiceEntry?.let { parsed ->
        VoiceConfirmationDialog(
            parsed = parsed,
            existingMatch = matchedCustomer,
            onDismiss = { pendingVoiceEntry = null },
            onConfirm = { name, village, phone, amount, type, date ->
                pendingVoiceEntry = null
                onSaveVoiceEntry(name, village, phone, amount, type, date, "ভয়েস: ${parsed.rawText}") { cid ->
                    scope.launch { snackbarHostState.showSnackbar("ভয়েস হিসাব সংরক্ষিত হয়েছে") }
                    onCustomerClick(cid)
                }
            }
        )
    }
}

@Composable
private fun CustomerOneLineCard(
    summary: CustomerSummary,
    onClick: () -> Unit
) {
    val bgColor = if (summary.isOverdue30Days) OverdueRedBg else Color.White
    val borderColor = if (summary.isOverdue30Days) OverdueRed.copy(alpha = 0.45f) else DividerColor

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = summary.customer.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1.3f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = BengaliFormat.toBengaliDigits(summary.customer.phone.ifBlank { "-" }),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1.1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = summary.customer.village.ifBlank { "-" },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(0.9f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = BengaliFormat.formatTaka(summary.totalBaki),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = if (summary.isOverdue30Days || summary.totalBaki > 0) OverdueRed else JomaGreen,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VoiceConfirmationDialog(
    parsed: ParsedVoiceEntry,
    existingMatch: Customer?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, village: String, phone: String, amount: Double, type: EntryType, date: Long) -> Unit
) {
    var name by remember { mutableStateOf(parsed.name) }
    var village by remember { mutableStateOf(parsed.village) }
    var phone by remember { mutableStateOf(existingMatch?.phone ?: "") }
    var amountText by remember {
        mutableStateOf(parsed.amount?.let { BengaliFormat.formatNumber(it).replace(",", "") } ?: "")
    }
    var type by remember { mutableStateOf(parsed.type) }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var error by remember { mutableStateOf<String?>(null) }
    val scrollState = rememberScrollState()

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
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cardMaxHeight = maxHeight * 0.6f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(top = 20.dp, start = 20.dp, end = 20.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    ),
                contentAlignment = Alignment.TopCenter
            ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .heightIn(max = cardMaxHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "ভয়েস হিসাব নিশ্চিত করুন",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                Text(
                    text = "শোনা গেছে: \"${parsed.rawText}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Surface(
                    color = if (existingMatch != null) Cream else OverdueRedBg.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (existingMatch != null) {
                            "পুরনো কাস্টমার পাওয়া গেছে: ${existingMatch.name} (${existingMatch.village})"
                        } else {
                            "নতুন কাস্টমার তৈরি হবে (অথবা নাম-গ্রাম ঠিক করুন)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkTeal,
                        modifier = Modifier.padding(8.dp)
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = village,
                    onValueChange = { village = it },
                    label = { Text("গ্রাম / এলাকা") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (existingMatch == null) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("ফোন নম্বর (ঐচ্ছিক)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text("টাকার অঙ্ক (৳)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == EntryType.BAKI,
                        onClick = { type = EntryType.BAKI },
                        label = { Text("বাকি") }
                    )
                    FilterChip(
                        selected = type == EntryType.JOMA,
                        onClick = { type = EntryType.JOMA },
                        label = { Text("জমা") }
                    )
                }
                DateSelectorRow(dateMillis = dateMillis, onDateChange = { dateMillis = it })
                if (error != null) {
                    Text(error!!, color = OverdueRed, style = MaterialTheme.typography.bodySmall)
                }
            }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Text("বাতিল", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val amount = BengaliFormat.parseAmount(amountText)
                            when {
                                name.trim().isBlank() -> error = "নাম লিখুন"
                                amount == null || amount <= 0.0 -> error = "সঠিক টাকার অঙ্ক লিখুন"
                                else -> onConfirm(name.trim(), village.trim(), phone.trim(), amount, type, dateMillis)
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DarkTeal)
                    ) {
                        Text(
                            "সংরক্ষণ করুন",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    }
                }
                }
            }
        }
    }
}
