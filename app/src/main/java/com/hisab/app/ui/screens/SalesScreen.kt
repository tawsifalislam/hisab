package com.hisab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hisab.app.data.local.entity.Sale
import com.hisab.app.ui.components.DateSelectorRow
import com.hisab.app.ui.components.EmptyStateView
import com.hisab.app.ui.components.HisabTopBar
import com.hisab.app.ui.components.PartyFormDialog
import com.hisab.app.ui.theme.Cream
import com.hisab.app.ui.theme.DarkTeal
import com.hisab.app.ui.theme.DividerColor
import com.hisab.app.ui.theme.JomaGreen
import com.hisab.app.ui.theme.JomaGreenBg
import com.hisab.app.ui.theme.OverdueRed
import com.hisab.app.ui.theme.OverdueRedBg
import com.hisab.app.ui.theme.TextPrimary
import com.hisab.app.ui.theme.TextSecondary
import com.hisab.app.ui.viewmodel.SalesUiState
import com.hisab.app.util.BengaliFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesScreen(
    uiState: SalesUiState,
    onBack: () -> Unit,
    onAddSale: (date: Long, amount: Double, isBaki: Boolean, customerId: Long?, description: String, product: String, onDone: () -> Unit) -> Unit,
    onQuickAddCustomer: (name: String, phone: String, village: String, onCreated: (Long) -> Unit) -> Unit,
    onDeleteSale: (Sale) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var product by remember { mutableStateOf("") }
    var isBaki by remember { mutableStateOf(false) }
    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var showNewCustomerDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val customerMap = remember(uiState.customers) { uiState.customers.associateBy { it.id } }
    val selectedCustomer = selectedCustomerId?.let { customerMap[it] }

    Scaffold(
        containerColor = Cream,
        topBar = { HisabTopBar(title = "বিক্রি হিসাব", onBack = onBack) }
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
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "নতুন বিক্রি যোগ করুন",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkTeal
                        )

                        DateSelectorRow(dateMillis = dateMillis, onDateChange = { dateMillis = it })

                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it; errorMessage = null },
                            label = { Text("টাকার অঙ্ক (৳)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = product,
                            onValueChange = { product = it },
                            label = { Text("পণ্য (যেমন: চাল ৫ কেজি)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("বিবরণ (যেমন: চাল, ডাল)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = !isBaki,
                                onClick = { isBaki = false; errorMessage = null },
                                label = { Text("নগদ বিক্রি") }
                            )
                            FilterChip(
                                selected = isBaki,
                                onClick = { isBaki = true; errorMessage = null },
                                label = { Text("বাকি বিক্রি") }
                            )
                        }

                        if (isBaki) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ExposedDropdownMenuBox(
                                    expanded = dropdownExpanded,
                                    onExpandedChange = { dropdownExpanded = !dropdownExpanded },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    OutlinedTextField(
                                        value = selectedCustomer?.let { "${it.name} (${it.village.ifBlank { "অন্যান্য" }})" } ?: "",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("কাস্টমার বেছে নিন") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                                        modifier = Modifier
                                            .menuAnchor()
                                            .fillMaxWidth()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = dropdownExpanded,
                                        onDismissRequest = { dropdownExpanded = false }
                                    ) {
                                        if (uiState.customers.isEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text("কোনো কাস্টমার নেই — ডানে + বাটনে যোগ করুন") },
                                                onClick = { dropdownExpanded = false }
                                            )
                                        } else {
                                            uiState.customers.forEach { customer ->
                                                DropdownMenuItem(
                                                    text = { Text("${customer.name} • ${customer.village.ifBlank { "-" }}") },
                                                    onClick = {
                                                        selectedCustomerId = customer.id
                                                        dropdownExpanded = false
                                                        errorMessage = null
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                                OutlinedButton(onClick = { showNewCustomerDialog = true }) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = "নতুন কাস্টমার")
                                }
                            }
                            Text(
                                text = "বাকি বিক্রি সংরক্ষণ করলে কাস্টমারের খাতায় স্বয়ংক্রিয়ভাবে বাকি যোগ হবে।",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }

                        if (errorMessage != null) {
                            Text(errorMessage!!, color = OverdueRed, style = MaterialTheme.typography.bodySmall)
                        }

                        Button(
                            onClick = {
                                val amount = BengaliFormat.parseAmount(amountText)
                                when {
                                    amount == null || amount <= 0.0 -> errorMessage = "সঠিক টাকার অঙ্ক লিখুন"
                                    isBaki && selectedCustomerId == null -> errorMessage = "বাকি বিক্রির জন্য কাস্টমার বেছে নিন"
                                    else -> {
                                        onAddSale(dateMillis, amount, isBaki, selectedCustomerId, description, product) {
                                            amountText = ""
                                            description = ""
                                            product = ""
                                            errorMessage = null
                                        }
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkTeal),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("বিক্রি সংরক্ষণ করুন", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "সাম্প্রতিক বিক্রি (${BengaliFormat.formatInt(uiState.sales.size)})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
            }

            if (uiState.sales.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.AddShoppingCart,
                        message = "এখনো কোনো বিক্রি যোগ করা হয়নি"
                    )
                }
            } else {
                items(uiState.sales, key = { it.id }) { sale ->
                    val customerName = sale.customerId?.let { customerMap[it]?.name }
                    Card(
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
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = BengaliFormat.formatDate(sale.date),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary
                                    )
                                    Surface(
                                        color = if (sale.isBaki) OverdueRedBg else JomaGreenBg,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (sale.isBaki) "বাকি" else "নগদ",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (sale.isBaki) OverdueRed else JomaGreen,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = buildString {
                                        append(sale.description.ifBlank { "বিক্রি" })
                                        if (!sale.product.isNullOrBlank()) append(" • ${sale.product}")
                                        if (!customerName.isNullOrBlank()) append(" — $customerName")
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = BengaliFormat.formatTaka(sale.amount),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DarkTeal
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(onClick = { onDeleteSale(sale) }) {
                                Icon(Icons.Default.Delete, contentDescription = "মুছুন", tint = OverdueRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewCustomerDialog) {
        PartyFormDialog(
            title = "নতুন কাস্টমার যোগ",
            nameLabel = "কাস্টমারের নাম",
            onDismiss = { showNewCustomerDialog = false },
            onSave = { name, phone, village ->
                onQuickAddCustomer(name, phone, village) { newId ->
                    selectedCustomerId = newId
                    showNewCustomerDialog = false
                    errorMessage = null
                }
            }
        )
    }
}
