package com.hisab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hisab.app.data.local.entity.PaymentMethod
import com.hisab.app.data.local.entity.Supplier
import com.hisab.app.data.local.entity.SupplierEntry
import com.hisab.app.data.local.entity.SupplierEntryType
import com.hisab.app.ui.components.DateSelectorRow
import com.hisab.app.ui.components.EmptyStateView
import com.hisab.app.ui.components.HisabTopBar
import com.hisab.app.ui.components.PartyFormDialog
import com.hisab.app.ui.components.PassbookEntryRow
import com.hisab.app.ui.theme.BrightTeal
import com.hisab.app.ui.theme.Cream
import com.hisab.app.ui.theme.DarkTeal
import com.hisab.app.ui.theme.DarkTealContainer
import com.hisab.app.ui.theme.DividerColor
import com.hisab.app.ui.theme.JomaGreen
import com.hisab.app.ui.theme.OverdueRed
import com.hisab.app.ui.theme.PrimaryLight
import com.hisab.app.ui.theme.TextPrimary
import com.hisab.app.ui.theme.TextSecondary
import com.hisab.app.ui.viewmodel.SupplierDetailUiState
import com.hisab.app.ui.viewmodel.SupplierListUiState
import com.hisab.app.util.BengaliFormat
import com.hisab.app.util.ShareIntentHelper

@Composable
fun SupplierListScreen(
    uiState: SupplierListUiState,
    onBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddSupplier: (name: String, phone: String, village: String) -> Unit,
    onSupplierClick: (Long) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Cream,
        topBar = { HisabTopBar(title = "দেনার খাতা (সাপ্লায়ার)", onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = DarkTeal,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "নতুন সাপ্লায়ার যোগ")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Surface(color = DarkTealContainer, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "মোট দেনা (সাপ্লায়ারকে দিতে হবে)",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimaryLight
                    )
                    Text(
                        text = BengaliFormat.formatTaka(uiState.totalDena),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("সাপ্লায়ারের নাম, ফোন বা এলাকা খুঁজুন") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )

            if (uiState.filteredSuppliers.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.Storefront,
                    message = "কোনো সাপ্লায়ার যোগ করা হয়নি — + বাটনে যোগ করুন",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.filteredSuppliers, key = { it.supplier.id }) { item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSupplierClick(item.supplier.id) },
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, DividerColor),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.supplier.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1.3f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = BengaliFormat.toBengaliDigits(item.supplier.phone.ifBlank { "-" }),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1.1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = item.supplier.village.ifBlank { "-" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = BengaliFormat.formatTaka(item.totalDena),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.totalDena > 0) OverdueRed else JomaGreen
                                )
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showAddDialog) {
        PartyFormDialog(
            title = "নতুন সাপ্লায়ার যোগ",
            nameLabel = "সাপ্লায়ার / মহাজনের নাম",
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, village ->
                onAddSupplier(name, phone, village)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun SupplierDetailScreen(
    uiState: SupplierDetailUiState,
    onBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddEntry: (date: Long, type: SupplierEntryType, amount: Double, description: String, paymentMethod: PaymentMethod) -> Unit,
    onUpdateEntry: (SupplierEntry) -> Unit,
    onDeleteEntry: (SupplierEntry) -> Unit,
    onUpdateSupplier: (Supplier) -> Unit,
    onDeleteSupplier: (Supplier) -> Unit
) {
    val context = LocalContext.current
    val supplier = uiState.supplier

    var showEntryDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<SupplierEntry?>(null) }
    var showEditSupplier by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Cream,
        topBar = {
            HisabTopBar(
                title = supplier?.name ?: "সাপ্লায়ারের খাতা",
                onBack = onBack,
                actions = {
                    if (supplier != null) {
                        IconButton(onClick = { showEditSupplier = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "ঠিক করুন")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "মুছুন")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (supplier != null) {
                FloatingActionButton(
                    onClick = { editingEntry = null; showEntryDialog = true },
                    containerColor = DarkTeal,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.Add, contentDescription = "লেনদেন যোগ")
                }
            }
        }
    ) { padding ->
        if (supplier == null) {
            EmptyStateView(
                icon = Icons.Default.Storefront,
                message = "সাপ্লায়ারের তথ্য লোড হচ্ছে...",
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
            Surface(color = DarkTealContainer, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = supplier.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "ফোন: ${BengaliFormat.toBengaliDigits(supplier.phone.ifBlank { "-" })} • এলাকা: ${supplier.village.ifBlank { "-" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrightTeal
                            )
                        }
                        IconButton(onClick = { ShareIntentHelper.dialPhone(context, supplier.phone) }) {
                            Icon(Icons.Default.Call, contentDescription = "কল করুন", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "মোট দেনা (দিতে হবে)",
                                style = MaterialTheme.typography.labelMedium,
                                color = BrightTeal
                            )
                            Text(
                                text = BengaliFormat.formatTaka(uiState.totalDena),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("তারিখ বা বিবরণ দিয়ে খুঁজুন") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )

            if (uiState.visibleEntries.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.Storefront,
                    message = "কোনো লেনদেন নেই — + বাটনে দেনা বা পরিশোধ যোগ করুন",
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
                            paymentMethodLabel = row.entry.paymentMethod.bengaliLabel,
                            isDebit = row.entry.type == SupplierEntryType.DENA,
                            debitBadgeText = "+দেনা",
                            creditBadgeText = "−পরিশোধ",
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
        SupplierEntryDialog(
            initialEntry = editingEntry,
            onDismiss = { showEntryDialog = false },
            onSave = { date, type, amount, desc, method ->
                val existing = editingEntry
                if (existing == null) {
                    onAddEntry(date, type, amount, desc, method)
                } else {
                    onUpdateEntry(
                        existing.copy(
                            date = date,
                            type = type,
                            amount = amount,
                            description = desc,
                            paymentMethod = method
                        )
                    )
                }
                showEntryDialog = false
            }
        )
    }

    if (showEditSupplier && supplier != null) {
        PartyFormDialog(
            title = "সাপ্লায়ার তথ্য পরিবর্তন",
            nameLabel = "নাম",
            initialName = supplier.name,
            initialPhone = supplier.phone,
            initialVillage = supplier.village,
            onDismiss = { showEditSupplier = false },
            onSave = { name, phone, village ->
                onUpdateSupplier(supplier.copy(name = name, phone = phone, village = village))
                showEditSupplier = false
            }
        )
    }

    if (showDeleteConfirm && supplier != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("সাপ্লায়ার মুছবেন?") },
            text = { Text("${supplier.name}-এর সব দেনার হিসাব স্থায়ীভাবে মুছে যাবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteSupplier(supplier)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OverdueRed)
                ) { Text("মুছে ফেলুন") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("বাতিল") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SupplierEntryDialog(
    initialEntry: SupplierEntry?,
    onDismiss: () -> Unit,
    onSave: (date: Long, type: SupplierEntryType, amount: Double, description: String, paymentMethod: PaymentMethod) -> Unit
) {
    var dateMillis by remember { mutableLongStateOf(initialEntry?.date ?: System.currentTimeMillis()) }
    var type by remember { mutableStateOf(initialEntry?.type ?: SupplierEntryType.DENA) }
    var amountText by remember {
        mutableStateOf(initialEntry?.amount?.let { BengaliFormat.formatNumber(it).replace(",", "") } ?: "")
    }
    var description by remember { mutableStateOf(initialEntry?.description ?: "") }
    var paymentMethod by remember { mutableStateOf(initialEntry?.paymentMethod ?: PaymentMethod.CASH) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialEntry == null) "দেনা / পরিশোধ যোগ" else "এন্ট্রি ঠিক করুন", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DateSelectorRow(dateMillis = dateMillis, onDateChange = { dateMillis = it })

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == SupplierEntryType.DENA,
                        onClick = { type = SupplierEntryType.DENA },
                        label = { Text("বাকি মাল আনলাম (দেনা)") }
                    )
                    FilterChip(
                        selected = type == SupplierEntryType.SHODH,
                        onClick = { type = SupplierEntryType.SHODH },
                        label = { Text("টাকা দিলাম (পরিশোধ)") }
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
                        onSave(dateMillis, type, amount, description, paymentMethod)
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
