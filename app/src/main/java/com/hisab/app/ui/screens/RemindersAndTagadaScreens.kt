package com.hisab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisab.app.data.repository.CustomerSummary
import com.hisab.app.ui.components.EmptyStateView
import com.hisab.app.ui.components.HisabTopBar
import com.hisab.app.ui.theme.Cream
import com.hisab.app.ui.theme.DarkTeal
import com.hisab.app.ui.theme.DividerColor
import com.hisab.app.ui.theme.JomaGreen
import com.hisab.app.ui.theme.OverdueRed
import com.hisab.app.ui.theme.OverdueRedBg
import com.hisab.app.ui.theme.TextPrimary
import com.hisab.app.ui.theme.TextSecondary
import com.hisab.app.ui.viewmodel.BulkTagadaUiState
import com.hisab.app.ui.viewmodel.RemindersUiState
import com.hisab.app.util.BengaliFormat
import com.hisab.app.util.ShareIntentHelper

@Composable
fun RemindersScreen(
    uiState: RemindersUiState,
    onBack: () -> Unit,
    onCustomerClick: (Long) -> Unit,
    onBulkTagadaClick: () -> Unit
) {
    val context = LocalContext.current

    Scaffold(
        containerColor = Cream,
        topBar = {
            HisabTopBar(
                title = "বাকির রিমাইন্ডার (৩০+ দিন)",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onBulkTagadaClick) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "সবাইকে তাগাদা")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Surface(color = OverdueRedBg, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "৩০ দিনের বেশি পুরনো বাকি: ${BengaliFormat.formatInt(uiState.overdueCustomers.size)} জন",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OverdueRed
                    )
                    Text(
                        text = "মোট বকেয়া: ${BengaliFormat.formatTaka(uiState.totalOverdueAmount)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }

            if (uiState.overdueCustomers.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.NotificationsActive,
                    message = "৩০ দিনের বেশি পুরনো কোনো বাকি নেই!",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.overdueCustomers, key = { it.customer.id }) { item ->
                        val msg = ShareIntentHelper.formatTagadaMessage(
                            uiState.settings.messageTemplate,
                            item.customer.name,
                            item.totalBaki
                        )
                        TagadaCustomerCard(
                            summary = item,
                            subtitle = "${BengaliFormat.formatInt(item.overdueDays)} দিন ধরে বাকি",
                            messagePreview = msg,
                            onOpenCustomer = { onCustomerClick(item.customer.id) },
                            onCall = { ShareIntentHelper.dialPhone(context, item.customer.phone) },
                            onSms = { ShareIntentHelper.sendSms(context, item.customer.phone, msg) },
                            onWhatsApp = { ShareIntentHelper.sendWhatsAppMessage(context, item.customer.phone, msg) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BulkTagadaScreen(
    uiState: BulkTagadaUiState,
    onBack: () -> Unit,
    onCustomerClick: (Long) -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current

    Scaffold(
        containerColor = Cream,
        topBar = { HisabTopBar(title = "একসাথে তাগাদা পাঠান", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Surface(color = DarkTeal, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "বাকিদার: ${BengaliFormat.formatInt(uiState.bakiCustomers.size)} জন  •  মোট বাকি: ${BengaliFormat.formatTaka(uiState.totalBaki)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "টেমপ্লেট: ${uiState.settings.messageTemplate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenSettings,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f))
                        ) {
                            Text("টেমপ্লেট বদলান", color = Color.White)
                        }
                        if (uiState.bakiCustomers.isNotEmpty()) {
                            Button(
                                onClick = {
                                    val allPhones = uiState.bakiCustomers
                                        .map { BengaliFormat.fromBengaliDigits(it.customer.phone).trim() }
                                        .filter { it.isNotBlank() }
                                        .joinToString(",")
                                    val combinedSummary = uiState.bakiCustomers.joinToString("\n\n") {
                                        ShareIntentHelper.formatTagadaMessage(
                                            uiState.settings.messageTemplate,
                                            it.customer.name,
                                            it.totalBaki
                                        )
                                    }
                                    if (allPhones.isNotBlank()) {
                                        ShareIntentHelper.sendSms(
                                            context,
                                            allPhones,
                                            uiState.settings.messageTemplate
                                                .replace("{নাম}", "সম্মানিত কাস্টমার")
                                                .replace("{টাকা}", "আপনার বকেয়া টাকা")
                                        )
                                    } else {
                                        ShareIntentHelper.shareText(context, combinedSummary, "তাগাদা তালিকা")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = JomaGreen)
                            ) {
                                Text("সবাইকে একসাথে SMS", color = Color.White)
                            }
                        }
                    }
                }
            }

            if (uiState.bakiCustomers.isEmpty()) {
                EmptyStateView(
                    icon = Icons.AutoMirrored.Filled.Message,
                    message = "কোনো কাস্টমারের বাকি নেই!",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.bakiCustomers, key = { it.customer.id }) { item ->
                        val msg = ShareIntentHelper.formatTagadaMessage(
                            uiState.settings.messageTemplate,
                            item.customer.name,
                            item.totalBaki
                        )
                        TagadaCustomerCard(
                            summary = item,
                            subtitle = item.customer.village.ifBlank { "অন্যান্য" },
                            messagePreview = msg,
                            onOpenCustomer = { onCustomerClick(item.customer.id) },
                            onCall = { ShareIntentHelper.dialPhone(context, item.customer.phone) },
                            onSms = { ShareIntentHelper.sendSms(context, item.customer.phone, msg) },
                            onWhatsApp = { ShareIntentHelper.sendWhatsAppMessage(context, item.customer.phone, msg) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TagadaCustomerCard(
    summary: CustomerSummary,
    subtitle: String,
    messagePreview: String,
    onOpenCustomer: () -> Unit,
    onCall: () -> Unit,
    onSms: () -> Unit,
    onWhatsApp: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenCustomer),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, if (summary.isOverdue30Days) OverdueRed.copy(alpha = 0.45f) else DividerColor),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.customer.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "$subtitle • ${BengaliFormat.toBengaliDigits(summary.customer.phone.ifBlank { "ফোন নেই" })}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (summary.isOverdue30Days) OverdueRed else TextSecondary
                    )
                }
                Text(
                    text = BengaliFormat.formatTaka(summary.totalBaki),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OverdueRed
                )
            }

            Text(
                text = messagePreview,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCall, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Call, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("কল")
                }
                Button(
                    onClick = onSms,
                    colors = ButtonDefaults.buttonColors(containerColor = DarkTeal),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("SMS", color = Color.White)
                }
                Button(
                    onClick = onWhatsApp,
                    colors = ButtonDefaults.buttonColors(containerColor = JomaGreen),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("WhatsApp", color = Color.White)
                }
            }
        }
    }
}
