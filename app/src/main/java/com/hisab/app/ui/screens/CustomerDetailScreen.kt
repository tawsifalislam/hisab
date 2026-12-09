package com.hisab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hisab.app.data.local.entity.Customer
import com.hisab.app.data.local.entity.EntryType
import com.hisab.app.data.local.entity.LedgerEntry
import com.hisab.app.data.local.entity.PaymentMethod
import com.hisab.app.ui.components.DateSelectorRow
import com.hisab.app.ui.components.EmptyStateView
import com.hisab.app.ui.components.HisabTopBar
import com.hisab.app.ui.components.PartyFormDialog
import com.hisab.app.ui.components.PassbookEntryRow
import com.hisab.app.ui.theme.BrightTeal
import com.hisab.app.ui.theme.Cream
import com.hisab.app.ui.theme.DarkTeal
import com.hisab.app.ui.theme.DarkTealContainer
import com.hisab.app.ui.theme.JomaGreen
import com.hisab.app.ui.theme.OverdueRed
import com.hisab.app.ui.theme.OverdueRedBg
import com.hisab.app.ui.theme.PrimaryLight
import com.hisab.app.ui.theme.TextSecondary
import com.hisab.app.ui.viewmodel.CustomerDetailUiState
import com.hisab.app.util.BengaliFormat
import com.hisab.app.util.LedgerShareHelper
import com.hisab.app.util.ShareIntentHelper

@Composable
fun CustomerDetailScreen(
    uiState: CustomerDetailUiState,
    onBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onMonthSelected: (Long?) -> Unit,
    onAddEntry: (date: Long, type: EntryType, amount: Double, description: String, product: String, paymentMethod: PaymentMethod) -> Unit,
    onUpdateEntry: (LedgerEntry) -> Unit,
    onDeleteEntry: (LedgerEntry) -> Unit,
    onUpdateCustomer: (Customer) -> Unit,
    onDeleteCustomer: (Customer) -> Unit
) {
    val context = LocalContext.current
    val customer = uiState.customer

    var showEntryDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var newEntryType by remember { mutableStateOf(EntryType.BAKI) }
    var showEditCustomer by remember { mutableStateOf(false) }
    var showDeleteCustomerConfirm by remember { mutableStateOf(false) }
    var showMessageDialog by remember { mutableStateOf(false) }
    var showSharePageDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Cream,
        topBar = {
            HisabTopBar(
                title = customer?.name ?: "কাস্টমারের খাতা",
                onBack = onBack,
                actions = {
                    if (customer != null) {
                        IconButton(onClick = { showEditCustomer = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "তথ্য ঠিক করুন")
                        }
                        IconButton(onClick = { showDeleteCustomerConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "মুছে ফেলুন")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (customer != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingEntry = null
                            newEntryType = EntryType.BAKI
                            showEntryDialog = true
                        },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text("লেনদেন যোগ") },
                        containerColor = DarkTeal,
                        contentColor = Color.White
                    )
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingEntry = null
                            newEntryType = EntryType.JOMA
                            showEntryDialog = true
                        },
                        icon = { Icon(Icons.Default.Payments, contentDescription = null) },
                        text = { Text("বাকি জমা") },
                        containerColor = JomaGreen,
                        contentColor = Color.White
                    )
                }
            }
        }
    ) { padding ->
        if (customer == null) {
            EmptyStateView(
                icon = Icons.Default.MenuBook,
                message = "কাস্টমারের তথ্য লোড হচ্ছে...",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Customer Header Card
            Surface(color = DarkTealContainer, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = customer.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "ফোন: ${BengaliFormat.toBengaliDigits(customer.phone.ifBlank { "-" })} • গ্রাম: ${customer.village.ifBlank { "-" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = PrimaryLight
                            )
                        }
                        IconButton(
                            onClick = { ShareIntentHelper.dialPhone(context, customer.phone) }
                        ) {
                            Icon(Icons.Default.Call, contentDescription = "কল করুন", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        color = if (uiState.isOverdue30Days) OverdueRedBg else Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (uiState.isOverdue30Days) "মোট বাকি (৩০ দিনের বেশি পুরনো!)" else "মোট বাকি",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.isOverdue30Days) OverdueRed else BrightTeal
                            )
                            Text(
                                text = BengaliFormat.formatTaka(uiState.totalBaki),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (uiState.isOverdue30Days) OverdueRed else Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showMessageDialog = true },
                            border = BorderStroke(1.dp, BrightTeal),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, tint = BrightTeal, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("তাগাদা মেসেজ", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = { showSharePageDialog = true },
                            border = BorderStroke(1.dp, BrightTeal),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = BrightTeal, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("খাতার পাতা শেয়ার", color = Color.White)
                        }
                    }
                }
            }

            // Search inside page
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("তারিখ বা বিবরণ দিয়ে খুঁজুন") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )

            // Month Filter Chips
            if (uiState.availableMonths.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.selectedMonthKey == null,
                        onClick = { onMonthSelected(null) },
                        label = { Text("সব মাস") }
                    )
                    uiState.availableMonths.forEach { (key, label) ->
                        FilterChip(
                            selected = uiState.selectedMonthKey == key,
                            onClick = { onMonthSelected(key) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (uiState.visibleEntries.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.MenuBook,
                    message = "কোনো লেনদেন নেই — নিচের + বাটনে বাকি বা জমা যোগ করুন",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.visibleEntries.asReversed(), key = { it.entry.id }) { row ->
                        PassbookEntryRow(
                            dateMillis = row.entry.date,
                            description = row.entry.description,
                            product = row.entry.product.orEmpty(),
                            paymentMethodLabel = row.entry.paymentMethod.bengaliLabel,
                            isDebit = row.entry.type == EntryType.BAKI,
                            debitBadgeText = "+বাকি",
                            creditBadgeText = "−জমা",
                            amount = row.entry.amount,
                            runningBalance = row.runningBalance,
                            onEdit = {
                                editingEntry = row.entry
                                showEntryDialog = true
                            },
                            onDelete = { onDeleteEntry(row.entry) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showEntryDialog) {
        LedgerEntryFormDialog(
            initialEntry = editingEntry,
            initialType = newEntryType,
            onDismiss = { showEntryDialog = false },
            onSave = { date, type, amount, desc, product, method ->
                val existing = editingEntry
                if (existing == null) {
                    onAddEntry(date, type, amount, desc, product, method)
                } else {
                    onUpdateEntry(
                        existing.copy(
                            date = date,
                            type = type,
                            amount = amount,
                            description = desc,
                            product = product.takeIf { it.isNotBlank() },
                            paymentMethod = method
                        )
                    )
                }
                showEntryDialog = false
            }
        )
    }

    if (showEditCustomer && customer != null) {
        PartyFormDialog(
            title = "তথ্য পরিবর্তন",
            nameLabel = "নাম",
            initialName = customer.name,
            initialPhone = customer.phone,
            initialVillage = customer.village,
            onDismiss = { showEditCustomer = false },
            onSave = { name, phone, village ->
                onUpdateCustomer(customer.copy(name = name, phone = phone, village = village))
                showEditCustomer = false
            }
        )
    }

    if (showDeleteCustomerConfirm && customer != null) {
        AlertDialog(
            onDismissRequest = { showDeleteCustomerConfirm = false },
            title = { Text("কাস্টমার মুছবেন?") },
            text = { Text("${customer.name}-এর সব হিসাব স্থায়ীভাবে মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteCustomerConfirm = false
                        onDeleteCustomer(customer)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OverdueRed)
                ) { Text("মুছে ফেলুন") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCustomerConfirm = false }) { Text("বাতিল") }
            }
        )
    }

    if (showMessageDialog && customer != null) {
        val message = ShareIntentHelper.formatTagadaMessage(
            uiState.settings.messageTemplate,
            customer.name,
            uiState.totalBaki
        )
        AlertDialog(
            onDismissRequest = { showMessageDialog = false },
            title = { Text("তাগাদা মেসেজ পাঠান", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(message, style = MaterialTheme.typography.bodyMedium)
                    Button(
                        onClick = {
                            showMessageDialog = false
                            ShareIntentHelper.sendSms(context, customer.phone, message)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkTeal),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("SMS-এ পাঠান") }
                    Button(
                        onClick = {
                            showMessageDialog = false
                            ShareIntentHelper.sendWhatsAppMessage(context, customer.phone, message)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = JomaGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("WhatsApp-এ পাঠান") }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMessageDialog = false }) { Text("বন্ধ করুন") }
            }
        )
    }

    if (showSharePageDialog && customer != null) {
        AlertDialog(
            onDismissRequest = { showSharePageDialog = false },
            title = { Text("খাতার পাতা শেয়ার", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("কাস্টমারের পুরো হিসাব WhatsApp বা অন্য মাধ্যমে পাঠাতে ফরম্যাট বেছে নিন:")
                    Button(
                        onClick = {
                            showSharePageDialog = false
                            val pdfFile = LedgerShareHelper.exportCustomerLedgerPdf(
                                context = context,
                                settings = uiState.settings,
                                customer = customer,
                                entries = uiState.allEntries,
                                totalBaki = uiState.totalBaki
                            )
                            ShareIntentHelper.shareFile(
                                context = context,
                                file = pdfFile,
                                mimeType = "application/pdf",
                                caption = "${customer.name}-এর হিসাব খাতা"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkTeal),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("PDF বানিয়ে পাঠান") }

                    Button(
                        onClick = {
                            showSharePageDialog = false
                            val imgFile = LedgerShareHelper.exportCustomerLedgerImage(
                                context = context,
                                settings = uiState.settings,
                                customer = customer,
                                entries = uiState.allEntries,
                                totalBaki = uiState.totalBaki
                            )
                            ShareIntentHelper.shareFile(
                                context = context,
                                file = imgFile,
                                mimeType = "image/png",
                                caption = "${customer.name}-এর হিসাব খাতা"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = JomaGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("ছবি বানিয়ে WhatsApp-এ পাঠান") }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSharePageDialog = false }) { Text("বাতিল") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LedgerEntryFormDialog(
    initialEntry: LedgerEntry?,
    initialType: EntryType,
    onDismiss: () -> Unit,
    onSave: (date: Long, type: EntryType, amount: Double, description: String, product: String, paymentMethod: PaymentMethod) -> Unit
) {
    var dateMillis by remember { mutableLongStateOf(initialEntry?.date ?: System.currentTimeMillis()) }
    var type by remember { mutableStateOf(initialEntry?.type ?: initialType) }
    var amountText by remember {
        mutableStateOf(initialEntry?.amount?.let { BengaliFormat.formatNumber(it).replace(",", "") } ?: "")
    }
    var description by remember { mutableStateOf(initialEntry?.description ?: "") }
    var product by remember { mutableStateOf(initialEntry?.product.orEmpty()) }
    var paymentMethod by remember { mutableStateOf(initialEntry?.paymentMethod ?: PaymentMethod.CASH) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialEntry == null) "নতুন লেনদেন" else "লেনদেন ঠিক করুন", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DateSelectorRow(dateMillis = dateMillis, onDateChange = { dateMillis = it })

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == EntryType.BAKI,
                        onClick = { type = EntryType.BAKI },
                        label = { Text("বাকি দিলাম") }
                    )
                    FilterChip(
                        selected = type == EntryType.JOMA,
                        onClick = { type = EntryType.JOMA },
                        label = { Text("বাকি জমা") }
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text("টাকার অঙ্ক (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("বিবরণ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (type == EntryType.BAKI) {
                    OutlinedTextField(
                        value = product,
                        onValueChange = { product = it },
                        label = { Text("পণ্য (যেমন: চাল ৫ কেজি)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text("পেমেন্টের মাধ্যম", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = paymentMethod == method,
                            onClick = { paymentMethod = method },
                            label = { Text(method.bengaliLabel) }
                        )
                    }
                }

                if (error != null) {
                    Text(error!!, color = OverdueRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = BengaliFormat.parseAmount(amountText)
                    if (amount == null || amount <= 0.0) {
                        error = "সঠিক টাকার অঙ্ক লিখুন"
                    } else {
                        onSave(dateMillis, type, amount, description, product, paymentMethod)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkTeal)
            ) { Text("সংরক্ষণ করুন") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
