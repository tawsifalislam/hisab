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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisab.app.ui.components.DateSelectorRow
import com.hisab.app.ui.components.EmptyStateView
import com.hisab.app.ui.components.HisabTopBar
import com.hisab.app.ui.components.SummaryStatCard
import com.hisab.app.ui.theme.Cream
import com.hisab.app.ui.theme.DarkTeal
import com.hisab.app.ui.theme.DividerColor
import com.hisab.app.ui.theme.JomaGreen
import com.hisab.app.ui.theme.OverdueRed
import com.hisab.app.ui.theme.TextPrimary
import com.hisab.app.ui.theme.TextSecondary
import com.hisab.app.ui.viewmodel.DailyReportUiState
import com.hisab.app.util.BengaliFormat

@Composable
fun DailyReportScreen(
    uiState: DailyReportUiState,
    onBack: () -> Unit,
    onDateSelected: (Long) -> Unit
) {
    val summary = uiState.summary

    Scaffold(
        containerColor = Cream,
        topBar = { HisabTopBar(title = "দৈনিক হিসাব", onBack = onBack) }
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
                    label = "দিন বাছুন"
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryStatCard(
                        title = "মোট বিক্রি",
                        amountText = BengaliFormat.formatTaka(summary.totalSales),
                        subtitle = "নগদ ${BengaliFormat.formatTaka(summary.cashSales)} • বাকি ${BengaliFormat.formatTaka(summary.bakiSales)}",
                        accentColor = DarkTeal,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatCard(
                        title = "মোট খরচ",
                        amountText = BengaliFormat.formatTaka(summary.totalExpenses),
                        accentColor = OverdueRed,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryStatCard(
                        title = "লাভ (বিক্রি − খরচ)",
                        amountText = BengaliFormat.formatTaka(summary.profit),
                        accentColor = if (summary.profit >= 0) JomaGreen else OverdueRed,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatCard(
                        title = "বাকি আদায় (জমা)",
                        amountText = BengaliFormat.formatTaka(summary.totalJoma),
                        accentColor = JomaGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Text(
                    text = "সেদিনের বিক্রি (${BengaliFormat.formatInt(summary.sales.size)})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
            }

            if (summary.sales.isEmpty() && summary.expenses.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.Assessment,
                        message = "এই তারিখে কোনো বিক্রি বা খরচ নেই"
                    )
                }
            } else {
                items(summary.sales, key = { "s_${it.id}" }) { sale ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, DividerColor),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${sale.description.ifBlank { "বিক্রি" }} (${if (sale.isBaki) "বাকি" else "নগদ"})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = BengaliFormat.formatTaka(sale.amount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = DarkTeal
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "সেদিনের খরচ (${BengaliFormat.formatInt(summary.expenses.size)})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                }

                items(summary.expenses, key = { "e_${it.id}" }) { exp ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, DividerColor),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${exp.description.ifBlank { exp.category.bengaliLabel }} (${exp.category.bengaliLabel})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = BengaliFormat.formatTaka(exp.amount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = OverdueRed
                            )
                        }
                    }
                }
            }
        }
    }
}
