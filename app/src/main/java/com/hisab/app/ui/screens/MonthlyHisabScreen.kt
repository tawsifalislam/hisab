package com.hisab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hisab.app.ui.components.EmptyStateView
import com.hisab.app.ui.components.HisabTopBar
import com.hisab.app.ui.theme.Cream
import com.hisab.app.ui.theme.DarkTeal
import com.hisab.app.ui.theme.DividerColor
import com.hisab.app.ui.theme.JomaGreen
import com.hisab.app.ui.theme.OverdueRed
import com.hisab.app.ui.theme.TextPrimary
import com.hisab.app.ui.theme.TextSecondary
import com.hisab.app.ui.viewmodel.MonthlyHisabRow
import com.hisab.app.ui.viewmodel.MonthlyHisabUiState
import com.hisab.app.util.BengaliFormat

@Composable
fun MonthlyHisabScreen(
    uiState: MonthlyHisabUiState,
    onBack: () -> Unit,
    onMonthSelected: (Long) -> Unit,
    onCustomerSelected: (Long?) -> Unit
) {
    var monthMenuExpanded by remember { mutableStateOf(false) }
    var customerMenuExpanded by remember { mutableStateOf(false) }
    val customerName = uiState.customers.firstOrNull { it.id == uiState.selectedCustomerId }?.name

    Scaffold(
        containerColor = Cream,
        topBar = { HisabTopBar(title = "মাসিক হিসাব", onBack = onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Box {
                    SelectorButton(
                        label = "মাস বাছুন",
                        value = BengaliFormat.formatMonthYear(uiState.selectedMonth),
                        onClick = { monthMenuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = monthMenuExpanded,
                        onDismissRequest = { monthMenuExpanded = false }
                    ) {
                        uiState.monthOptions.forEach { month ->
                            DropdownMenuItem(
                                text = { Text(BengaliFormat.formatMonthYear(month)) },
                                onClick = {
                                    onMonthSelected(month)
                                    monthMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            item {
                Box {
                    SelectorButton(
                        label = "কাস্টমার",
                        value = customerName ?: "সব কাস্টমার",
                        onClick = { customerMenuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = customerMenuExpanded,
                        onDismissRequest = { customerMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("সব কাস্টমার") },
                            onClick = {
                                onCustomerSelected(null)
                                customerMenuExpanded = false
                            }
                        )
                        uiState.customers.forEach { customer ->
                            DropdownMenuItem(
                                text = { Text(customer.name) },
                                onClick = {
                                    onCustomerSelected(customer.id)
                                    customerMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            item { TableHeader() }

            if (uiState.rows.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.Assessment,
                        message = "এই মাসে কোনো হিসাব নেই"
                    )
                }
            } else {
                items(uiState.rows, key = { it.id }) { row -> MonthlyHisabTableRow(row) }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, DividerColor),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TotalLine("মোট বিক্রি", uiState.totalSales, DarkTeal)
                        TotalLine("মোট বাকি (পাবেন)", uiState.totalBaki, OverdueRed)
                        TotalLine("মোট জমা", uiState.totalJoma, JomaGreen)
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectorButton(label: String, value: String, onClick: () -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        TextButton(
            onClick = onClick,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = DarkTeal)
        }
    }
}

@Composable
private fun TableHeader() {
    TableRow(
        date = "তারিখ",
        customer = "কাস্টমার",
        product = "পণ্য",
        amount = "টাকা",
        type = "ধরন",
        header = true
    )
}

@Composable
private fun MonthlyHisabTableRow(row: MonthlyHisabRow) {
    TableRow(
        date = BengaliFormat.formatShortDate(row.date),
        customer = row.customerName,
        product = row.product.ifBlank { "—" },
        amount = BengaliFormat.formatTaka(row.amount),
        type = row.type
    )
}

@Composable
private fun TableRow(
    date: String,
    customer: String,
    product: String,
    amount: String,
    type: String,
    header: Boolean = false
) {
    val textColor = if (header) Color.White else TextPrimary
    val background = if (header) DarkTeal else Color.White
    val style = if (header) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall
    Row(modifier = Modifier.fillMaxWidth()) {
        TableCell(date, Modifier.weight(1.05f), textColor, background, style, header)
        TableCell(customer, Modifier.weight(1.2f), textColor, background, style, header)
        TableCell(product, Modifier.weight(1.35f), textColor, background, style, header)
        TableCell(amount, Modifier.weight(1.2f), textColor, background, style, header)
        TableCell(type, Modifier.weight(0.8f), textColor, background, style, header)
    }
}

@Composable
private fun TableCell(
    text: String,
    modifier: Modifier,
    color: Color,
    background: Color,
    style: androidx.compose.ui.text.TextStyle,
    header: Boolean
) {
    Surface(
        modifier = modifier.border(0.5.dp, DividerColor),
        color = background
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            style = style,
            fontWeight = if (header) FontWeight.Bold else FontWeight.Normal,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TotalLine(label: String, amount: Double, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        Text(
            BengaliFormat.formatTaka(amount),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}
