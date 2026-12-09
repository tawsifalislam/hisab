package com.hisab.app.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.LocationOn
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
import com.hisab.app.data.repository.CustomerSummary
import com.hisab.app.ui.components.EmptyStateView
import com.hisab.app.ui.components.HisabTopBar
import com.hisab.app.ui.theme.Cream
import com.hisab.app.ui.theme.DarkTeal
import com.hisab.app.ui.theme.DividerColor
import com.hisab.app.ui.theme.TextSecondary
import com.hisab.app.util.BengaliFormat

private const val NO_AREA = "এলাকা দেওয়া নেই"

private data class AreaBakiSummary(
    val name: String,
    val people: List<CustomerSummary>
) {
    val totalBaki: Double = people.sumOf { it.totalBaki }
}

@Composable
fun AreaBakiScreen(
    summaries: List<CustomerSummary>,
    onBack: () -> Unit,
    onAreaClick: (String) -> Unit
) {
    val areas = summaries
        .filter { it.totalBaki > 0.0 }
        .groupBy { it.customer.village.trim().ifBlank { NO_AREA } }
        .map { (name, people) -> AreaBakiSummary(name, people) }
        .sortedByDescending { it.totalBaki }

    Scaffold(
        containerColor = Cream,
        topBar = { HisabTopBar(title = "এলাকা/গ্রাম অনুযায়ী বাকি", onBack = onBack) }
    ) { padding ->
        if (areas.isEmpty()) {
            EmptyStateView(
                icon = Icons.Default.LocationOn,
                message = "এলাকা অনুযায়ী কোনো বাকি পাওয়া যায়নি।",
                modifier = Modifier.fillMaxSize().padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(areas, key = { it.name }) { area ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onAreaClick(area.name) },
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DividerColor),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = area.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkTeal
                                )
                                Text(
                                    text = "${BengaliFormat.formatInt(area.people.size)} জনের বাকি",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = BengaliFormat.formatTaka(area.totalBaki),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DarkTeal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AreaPeopleScreen(
    summaries: List<CustomerSummary>,
    areaName: String,
    onBack: () -> Unit,
    onCustomerClick: (Long) -> Unit
) {
    val people = summaries
        .filter { it.totalBaki > 0.0 }
        .filter { it.customer.village.trim().ifBlank { NO_AREA } == areaName }
        .sortedBy { it.customer.name.lowercase() }

    Scaffold(
        containerColor = Cream,
        topBar = { HisabTopBar(title = areaName, onBack = onBack) }
    ) { padding ->
        if (people.isEmpty()) {
            EmptyStateView(
                icon = Icons.Default.LocationOn,
                message = "এই এলাকায় কোনো বাকি পাওয়া যায়নি।",
                modifier = Modifier.fillMaxSize().padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(people, key = { it.customer.id }) { summary ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable {
                            onCustomerClick(summary.customer.id)
                        },
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(1.dp, DividerColor),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = summary.customer.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DarkTeal
                                )
                                Text(
                                    text = "ফোন: ${BengaliFormat.toBengaliDigits(summary.customer.phone.ifBlank { "-" })}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = BengaliFormat.formatTaka(summary.totalBaki),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DarkTeal
                            )
                        }
                    }
                }
            }
        }
    }
}
