package com.hisab.app.ui.screens

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.widget.Toast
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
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
import com.hisab.app.util.DirectSmsSender
import com.hisab.app.util.ShareIntentHelper
import com.hisab.app.worker.SmsSentReceiver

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
                            onWhatsApp = { ShareIntentHelper.sendWhatsAppMessage(context, item.customer.phone, msg) },
                            disableWithoutPhone = false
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
    onOpenSettings: () -> Unit,
    onCustomerSelectionChanged: (Long, Boolean) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit
) {
    val context = LocalContext.current
    val messageStatuses = remember { mutableStateMapOf<Long, String>() }
    val currentSendIds = remember { mutableStateMapOf<Long, String>() }
    var pendingSmsCustomers by remember { mutableStateOf<List<CustomerSummary>>(emptyList()) }
    val statusReceiver = remember {
        object : BroadcastReceiver() {
            override fun onReceive(context: android.content.Context?, intent: Intent?) {
                if (intent?.action != SmsSentReceiver.ACTION_SMS_STATUS) return
                val customerId = intent.getLongExtra(SmsSentReceiver.EXTRA_CUSTOMER_ID, -1L)
                val sendId = intent.getStringExtra(SmsSentReceiver.EXTRA_SEND_ID) ?: return
                if (customerId < 0L || currentSendIds[customerId] != sendId) return
                if (intent.getBooleanExtra(SmsSentReceiver.EXTRA_COMPLETE, false)) {
                    messageStatuses[customerId] =
                        if (intent.getBooleanExtra(SmsSentReceiver.EXTRA_FAILED, false)) "ব্যর্থ"
                        else "পাঠানো হয়েছে"
                    currentSendIds.remove(customerId)
                }
            }
        }
    }

    DisposableEffect(context) {
        ContextCompat.registerReceiver(
            context,
            statusReceiver,
            IntentFilter(SmsSentReceiver.ACTION_SMS_STATUS),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { context.unregisterReceiver(statusReceiver) }
    }

    val sendSmsNow: (List<CustomerSummary>) -> Unit = { targets ->
        targets.filter {
            it.customer.id in uiState.selectedCustomerIds && it.customer.phone.isNotBlank()
        }.forEach { item ->
            val id = item.customer.id
            val message = ShareIntentHelper.formatTagadaMessage(
                uiState.settings.messageTemplate,
                item.customer.name,
                item.totalBaki
            )
            messageStatuses[id] = "পাঠানো হচ্ছে"
            try {
                currentSendIds[id] = DirectSmsSender.send(
                    context,
                    id,
                    item.customer.phone,
                    message
                )
            } catch (_: Exception) {
                currentSendIds.remove(id)
                messageStatuses[id] = "ব্যর্থ"
            }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val targets = pendingSmsCustomers
        pendingSmsCustomers = emptyList()
        if (granted) {
            sendSmsNow(targets)
        } else {
            Toast.makeText(context, "SMS পাঠাতে অনুমতি প্রয়োজন", Toast.LENGTH_LONG).show()
        }
    }
    val requestSms: (List<CustomerSummary>) -> Unit = { targets ->
        val eligible = targets.filter {
            it.customer.id in uiState.selectedCustomerIds && it.customer.phone.isNotBlank()
        }
        if (eligible.isNotEmpty()) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                sendSmsNow(eligible)
            } else {
                pendingSmsCustomers = eligible
                permissionLauncher.launch(Manifest.permission.SEND_SMS)
            }
        }
    }
    val selectedCustomers = uiState.bakiCustomers.filter {
        it.customer.id in uiState.selectedCustomerIds && it.customer.phone.isNotBlank()
    }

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
                    Text(
                        text = "নির্বাচিত: ${BengaliFormat.formatInt(selectedCustomers.size)} জন",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onSelectAll,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f))
                        ) {
                            Text("সব নির্বাচন", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = onClearSelection,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f))
                        ) {
                            Text("সব বাদ", color = Color.White)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenSettings,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f))
                        ) {
                            Text("টেমপ্লেট বদলান", color = Color.White)
                        }
                        if (uiState.bakiCustomers.isNotEmpty()) {
                            Button(
                                enabled = selectedCustomers.isNotEmpty(),
                                onClick = { requestSms(selectedCustomers) },
                                colors = ButtonDefaults.buttonColors(containerColor = JomaGreen)
                            ) {
                                Text("নির্বাচিতদের SMS", color = Color.White)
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
                            onSms = { requestSms(listOf(item)) },
                            onWhatsApp = { ShareIntentHelper.sendWhatsAppMessage(context, item.customer.phone, msg) },
                            isSelected = item.customer.id in uiState.selectedCustomerIds,
                            onSelectionChange = { selected ->
                                onCustomerSelectionChanged(item.customer.id, selected)
                            },
                            messageStatus = messageStatuses[item.customer.id],
                            disableWithoutPhone = true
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
    onWhatsApp: () -> Unit,
    isSelected: Boolean? = null,
    onSelectionChange: ((Boolean) -> Unit)? = null,
    messageStatus: String? = null,
    disableWithoutPhone: Boolean = false
) {
    val hasPhone = summary.customer.phone.isNotBlank()
    val messagingEnabled = hasPhone && (isSelected == null || isSelected)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer(alpha = if (disableWithoutPhone && !hasPhone) 0.5f else 1f)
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
                if (isSelected != null) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = onSelectionChange,
                        enabled = hasPhone
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.customer.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = if (hasPhone) {
                            "$subtitle • ${BengaliFormat.toBengaliDigits(summary.customer.phone)}"
                        } else {
                            "$subtitle • নম্বর নেই"
                        },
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

            if (messageStatus != null) {
                Text(
                    text = messageStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (messageStatus == "ব্যর্থ") OverdueRed else JomaGreen
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCall,
                    enabled = !disableWithoutPhone || hasPhone,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("কল", maxLines = 1, softWrap = false, fontSize = 12.sp)
                }
                Button(
                    onClick = onSms,
                    enabled = messagingEnabled,
                    colors = ButtonDefaults.buttonColors(containerColor = DarkTeal),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    modifier = Modifier.weight(0.9f)
                ) {
                    Text("SMS", color = Color.White, maxLines = 1, softWrap = false, fontSize = 12.sp)
                }
                Button(
                    onClick = onWhatsApp,
                    enabled = messagingEnabled,
                    colors = ButtonDefaults.buttonColors(containerColor = JomaGreen),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1.45f)
                ) {
                    Text(
                        "WhatsApp",
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        fontSize = 12.sp,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}
