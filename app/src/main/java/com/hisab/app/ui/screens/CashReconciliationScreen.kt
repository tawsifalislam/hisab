package com.hisab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hisab.app.ui.components.DateSelectorRow
import com.hisab.app.ui.components.EmptyStateView
import com.hisab.app.ui.components.HisabTopBar
import com.hisab.app.ui.theme.Cream
import com.hisab.app.ui.theme.DarkTeal
import com.hisab.app.ui.theme.DividerColor
import com.hisab.app.ui.theme.JomaGreen
import com.hisab.app.ui.theme.OverdueRed
import com.hisab.app.ui.theme.TextPrimary
import com.hisab.app.ui.theme.TextSecondary
import com.hisab.app.ui.viewmodel.CashReconciliationUiState
import com.hisab.app.util.BengaliFormat
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun CashReconciliationScreen(
    uiState: CashReconciliationUiState,
    onBack: () -> Unit,
    onDateSelected: (Long) -> Unit,
    onSaveSession: (actualCash: Double, onSaved: () -> Unit) -> Unit
) {
    var actualCashText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val actualParsed = BengaliFormat.parseAmount(actualCashText)
    val diff = actualParsed?.let { it - uiState.expectedCash }

    Scaffold(
        containerColor = Cream,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { HisabTopBar(title = "দিনের শেষে ক্যাশ মেলানো", onBack = onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DateSelectorRow(
                    dateMillis = uiState.selectedDateMillis,
                    onDateChange = onDateSelected,
                    label = "তারিখ"
                )
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, DividerColor),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "হিসাব অনুযায়ী ক্যাশ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DarkTeal
                        )
                        CashFormulaRow("নগদ বিক্রি (+)", uiState.cashSales, DarkTeal)
                        CashFormulaRow("বাকি জমা আদায় (নগদ) (+)", uiState.cashJoma, JomaGreen)
                        CashFormulaRow("খরচ (−)", uiState.totalExpenses, OverdueRed)
                        HorizontalDivider(color = DividerColor)
                        CashFormulaRow("ক্যাশে থাকার কথা", uiState.expectedCash, DarkTeal, bold = true)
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
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = actualCashText,
                            onValueChange = { actualCashText = it; errorMessage = null },
                            label = { Text("আসলে গুনে কত পাওয়া গেল (৳)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (diff != null) {
                            val diffStatus = when {
                                abs(diff) < 0.01 -> "একদম মিলে গেছে!"
                                diff > 0 -> "ক্যাশে বেশি আছে: ${BengaliFormat.formatTaka(diff)}"
                                else -> "ক্যাশে কম আছে: ${BengaliFormat.formatTaka(abs(diff))}"
                            }
                            val diffColor = when {
                                abs(diff) < 0.01 -> JomaGreen
                                diff > 0 -> DarkTeal
                                else -> OverdueRed
                            }
                            Text(
                                text = "পার্থক্য: $diffStatus",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = diffColor
                            )
                        }

                        if (errorMessage != null) {
                            Text(errorMessage!!, color = OverdueRed, style = MaterialTheme.typography.bodySmall)
                        }

                        Button(
                            onClick = {
                                val actual = BengaliFormat.parseAmount(actualCashText)
                                if (actual == null) {
                                    errorMessage = "আসলে গুনে পাওয়া টাকার অঙ্ক লিখুন"
                                } else {
                                    onSaveSession(actual) {
                                        actualCashText = ""
                                        scope.launch { snackbarHostState.showSnackbar("ক্যাশ হিসাব সংরক্ষণ করা হয়েছে") }
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkTeal),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("ক্যাশ মিলিয়ে সংরক্ষণ করুন", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "পূর্বের ক্যাশ মেলানোর রেকর্ড",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
            }

            if (uiState.sessions.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.AccountBalanceWallet,
                        message = "এখনো কোনো ক্যাশ মেলানোর রেকর্ড নেই"
                    )
                }
            } else {
                items(uiState.sessions, key = { it.id }) { session ->
                    val sDiff = session.actualCash - session.expectedCash
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, DividerColor),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = BengaliFormat.formatDate(session.date),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = DarkTeal
                            )
                            Text(
                                text = "থাকার কথা: ${BengaliFormat.formatTaka(session.expectedCash)}  |  পাওয়া গেছে: ${BengaliFormat.formatTaka(session.actualCash)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = when {
                                    abs(sDiff) < 0.01 -> "পার্থক্য: মিলেছে"
                                    sDiff > 0 -> "পার্থক্য: +${BengaliFormat.formatTaka(sDiff)} বেশি"
                                    else -> "পার্থক্য: -${BengaliFormat.formatTaka(abs(sDiff))} কম"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (abs(sDiff) < 0.01) JomaGreen else OverdueRed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CashFormulaRow(label: String, amount: Double, color: Color, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = TextPrimary
        )
        Text(
            text = BengaliFormat.formatTaka(amount),
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
