package com.hisab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hisab.app.data.repository.CustomerSummary
import com.hisab.app.ui.components.DateSelectorRow
import com.hisab.app.ui.components.HisabTopBar
import com.hisab.app.ui.components.SummaryStatCard
import com.hisab.app.ui.theme.Cream
import com.hisab.app.ui.theme.DarkTeal
import com.hisab.app.ui.theme.DarkTealContainer
import com.hisab.app.ui.theme.DividerColor
import com.hisab.app.ui.theme.Gold
import com.hisab.app.ui.theme.JomaGreen
import com.hisab.app.ui.theme.OverdueRed
import com.hisab.app.ui.theme.TextPrimary
import com.hisab.app.ui.theme.TextSecondary
import com.hisab.app.ui.viewmodel.HalkhataInviteGroup
import com.hisab.app.ui.viewmodel.HalkhataUiState
import com.hisab.app.util.BengaliFormat
import com.hisab.app.util.HalkhataCardDesign
import com.hisab.app.util.HalkhataCardHelper
import com.hisab.app.util.ShareIntentHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HalkhataScreen(
    uiState: HalkhataUiState,
    onBack: () -> Unit,
    onSetDate: (Long) -> Unit,
    onSetDiscountPercent: (Double) -> Unit,
    onSetCarryForward: (Boolean) -> Unit,
    onSetNote: (String) -> Unit,
    onSetInviteGroup: (HalkhataInviteGroup) -> Unit,
    onSetSelectedVillage: (String) -> Unit,
    onSetInvitationTemplate: (String) -> Unit,
    onSetSelectedDesign: (HalkhataCardDesign) -> Unit,
    onSetCardInvitationText: (String) -> Unit,
    onSaveEvent: (onSaved: () -> Unit) -> Unit,
    onSettleCustomer: (CustomerSummary) -> Unit,
    onWaiveCustomer: (CustomerSummary) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val tabs = listOf("আয়োজন ও দাওয়াত", "বাকি সিদ্ধান্ত ও রিপোর্ট", "ছাপার কার্ড")

    Scaffold(
        containerColor = Cream,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { HisabTopBar(title = "হালখাতা প্যাকেজ", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = DarkTealContainer,
                contentColor = Color.White
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> HalkhataInviteTab(
                    uiState = uiState,
                    onSetDate = onSetDate,
                    onSetDiscountPercent = onSetDiscountPercent,
                    onSetCarryForward = onSetCarryForward,
                    onSetNote = onSetNote,
                    onSetInviteGroup = onSetInviteGroup,
                    onSetSelectedVillage = onSetSelectedVillage,
                    onSetInvitationTemplate = onSetInvitationTemplate,
                    onSaveEvent = {
                        onSaveEvent {
                            scope.launch { snackbarHostState.showSnackbar("হালখাতার তথ্য সংরক্ষণ করা হয়েছে") }
                        }
                    }
                )
                1 -> HalkhataSettlementTab(
                    uiState = uiState,
                    onSettleCustomer = { cust ->
                        onSettleCustomer(cust)
                        scope.launch { snackbarHostState.showSnackbar("${cust.customer.name}-এর হিসাব ছাড়সহ পরিশোধ হয়েছে") }
                    },
                    onWaiveCustomer = { cust ->
                        onWaiveCustomer(cust)
                        scope.launch { snackbarHostState.showSnackbar("${cust.customer.name}-এর বাকি মাফ করা হয়েছে") }
                    }
                )
                2 -> HalkhataCardTab(
                    uiState = uiState,
                    onSetSelectedDesign = onSetSelectedDesign,
                    onSetCardInvitationText = onSetCardInvitationText
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HalkhataInviteTab(
    uiState: HalkhataUiState,
    onSetDate: (Long) -> Unit,
    onSetDiscountPercent: (Double) -> Unit,
    onSetCarryForward: (Boolean) -> Unit,
    onSetNote: (String) -> Unit,
    onSetInviteGroup: (HalkhataInviteGroup) -> Unit,
    onSetSelectedVillage: (String) -> Unit,
    onSetInvitationTemplate: (String) -> Unit,
    onSaveEvent: () -> Unit
) {
    val context = LocalContext.current
    var discountInput by remember {
        mutableStateOf(BengaliFormat.formatNumber(uiState.discountPercent).replace(",", ""))
    }
    androidx.compose.runtime.LaunchedEffect(uiState.discountPercent) {
        val currentParsed = BengaliFormat.parseAmount(discountInput)
        if (currentParsed == null || kotlin.math.abs(currentParsed - uiState.discountPercent) > 0.001) {
            discountInput = BengaliFormat.formatNumber(uiState.discountPercent).replace(",", "")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, DividerColor),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "হালখাতার তারিখ ও নিয়ম",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DarkTeal
                    )

                    DateSelectorRow(
                        dateMillis = uiState.eventDateMillis,
                        onDateChange = onSetDate,
                        label = "হালখাতার তারিখ"
                    )

                    OutlinedTextField(
                        value = discountInput,
                        onValueChange = {
                            discountInput = it
                            BengaliFormat.parseAmount(it)?.let(onSetDiscountPercent)
                        },
                        label = { Text("হালখাতার দিনে ছাড় (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "পুরনো বাকি নতুন খাতায় নেওয়া হবে",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Text(
                                text = if (uiState.carryForwardDefault) "অপরিশোধিত বাকি পরের খাতায় থাকবে" else "শোধের পর বাকি মাফ করার জন্য প্রস্তুত",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = uiState.carryForwardDefault,
                            onCheckedChange = onSetCarryForward
                        )
                    }

                    OutlinedTextField(
                        value = uiState.note,
                        onValueChange = onSetNote,
                        label = { Text("আয়োজনের নোট (যেমন: মিষ্টি ও শরবতের ব্যবস্থা)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uiState.invitationTemplate,
                        onValueChange = onSetInvitationTemplate,
                        label = { Text("দাওয়াত মেসেজ টেমপ্লেট ({নাম}, {টাকা}, {তারিখ}, {দোকান})") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = onSaveEvent,
                        colors = ButtonDefaults.buttonColors(containerColor = DarkTeal),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("হালখাতার আয়োজন সংরক্ষণ করুন", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text(
                text = "কাদের দাওয়াত দেবেন",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HalkhataInviteGroup.entries.forEach { group ->
                    FilterChip(
                        selected = uiState.inviteGroup == group,
                        onClick = { onSetInviteGroup(group) },
                        label = { Text(group.bengaliLabel) }
                    )
                }
            }
            if (uiState.inviteGroup == HalkhataInviteGroup.BY_VILLAGE && uiState.villages.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.villages.forEach { village ->
                        FilterChip(
                            selected = uiState.selectedVillage == village,
                            onClick = { onSetSelectedVillage(village) },
                            label = { Text(village) }
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "দাওয়াতের তালিকা (${BengaliFormat.formatInt(uiState.invitedCustomers.size)} জন)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextSecondary
            )
        }

        items(uiState.invitedCustomers, key = { it.customer.id }) { item ->
            val msg = ShareIntentHelper.formatHalkhataMessage(
                template = uiState.invitationTemplate,
                customerName = item.customer.name,
                bakiAmount = item.totalBaki,
                eventDateMillis = uiState.eventDateMillis,
                shopName = uiState.settings.shopName
            )
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, DividerColor),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${item.customer.name} (${item.customer.village.ifBlank { "-" }})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = BengaliFormat.formatTaka(item.totalBaki),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (item.totalBaki > 0) OverdueRed else JomaGreen
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { ShareIntentHelper.sendSms(context, item.customer.phone, msg) },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkTeal),
                            modifier = Modifier.weight(1f)
                        ) { Text("SMS দাওয়াত", color = Color.White) }
                        Button(
                            onClick = { ShareIntentHelper.sendWhatsAppMessage(context, item.customer.phone, msg) },
                            colors = ButtonDefaults.buttonColors(containerColor = JomaGreen),
                            modifier = Modifier.weight(1f)
                        ) { Text("WhatsApp দাওয়াত", color = Color.White) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HalkhataSettlementTab(
    uiState: HalkhataUiState,
    onSettleCustomer: (CustomerSummary) -> Unit,
    onWaiveCustomer: (CustomerSummary) -> Unit
) {
    val customersWithBaki = uiState.allCustomers.filter { it.totalBaki > 0.005 }
    var carriedForwardIds by remember { mutableStateOf(setOf<Long>()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "হালখাতার দিনের হিসাব (${BengaliFormat.formatDate(uiState.eventDateMillis)})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkTeal
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryStatCard(
                    title = "সেদিন আদায় হয়েছে",
                    amountText = BengaliFormat.formatTaka(uiState.report.collectedCashOnDay),
                    accentColor = JomaGreen,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatCard(
                    title = "মোট বাকি থাকল",
                    amountText = BengaliFormat.formatTaka(uiState.report.totalRemainingBaki),
                    accentColor = OverdueRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryStatCard(
                    title = "ছাড় দেওয়া হয়েছে",
                    amountText = BengaliFormat.formatTaka(uiState.report.discountGivenOnDay),
                    accentColor = Gold,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatCard(
                    title = "বাকি মাফ করা হয়েছে",
                    amountText = BengaliFormat.formatTaka(uiState.report.waivedOnDay),
                    accentColor = TextSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                text = "বাকিদারের হিসাব নিষ্পত্তি (ছাড় ${BengaliFormat.formatNumber(uiState.discountPercent)}%)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextSecondary
            )
        }

        if (customersWithBaki.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, DividerColor)
                ) {
                    Text(
                        text = "সব কাস্টমারের বাকি পরিশোধ হয়ে গেছে!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = JomaGreen,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(customersWithBaki, key = { it.customer.id }) { cust ->
                val discountAmt = (cust.totalBaki * uiState.discountPercent) / 100.0
                val payableAmt = (cust.totalBaki - discountAmt).coerceAtLeast(0.0)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, DividerColor),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(cust.customer.name, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text(
                                    text = "${cust.customer.village.ifBlank { "-" }} • ছাড় বাদে: ${BengaliFormat.formatTaka(payableAmt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = BengaliFormat.formatTaka(cust.totalBaki),
                                fontWeight = FontWeight.Bold,
                                color = OverdueRed
                            )
                        }

                        val isCarriedForward = carriedForwardIds.contains(cust.customer.id)
                        if (isCarriedForward) {
                            Text(
                                text = "সিদ্ধান্ত: নতুন খাতায় নেওয়া হয়েছে",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = DarkTeal
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    carriedForwardIds = carriedForwardIds - cust.customer.id
                                    onSettleCustomer(cust)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = JomaGreen),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("ছাড়সহ শোধ", color = Color.White, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    carriedForwardIds = carriedForwardIds + cust.customer.id
                                },
                                border = BorderStroke(1.dp, DarkTeal.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isCarriedForward) "নতুন খাতায় ✓" else "নতুন খাতায়",
                                    color = DarkTeal,
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    carriedForwardIds = carriedForwardIds - cust.customer.id
                                    onWaiveCustomer(cust)
                                },
                                border = BorderStroke(1.dp, OverdueRed.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("বাকি মাফ", color = OverdueRed, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HalkhataCardTab(
    uiState: HalkhataUiState,
    onSetSelectedDesign: (HalkhataCardDesign) -> Unit,
    onSetCardInvitationText: (String) -> Unit
) {
    val context = LocalContext.current
    var guestName by remember { mutableStateOf("") }

    val previewBitmap = remember(
        uiState.selectedDesign,
        uiState.settings,
        uiState.eventDateMillis,
        uiState.cardInvitationText,
        guestName
    ) {
        HalkhataCardHelper.renderCardBitmap(
            context = context,
            design = uiState.selectedDesign,
            settings = uiState.settings,
            eventDateMillis = uiState.eventDateMillis,
            invitationText = uiState.cardInvitationText,
            guestName = guestName.trim()
        ).asImageBitmap()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "কার্ডের ডিজাইন বাছুন",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HalkhataCardDesign.entries.forEach { design ->
                    FilterChip(
                        selected = uiState.selectedDesign == design,
                        onClick = { onSetSelectedDesign(design) },
                        label = { Text(design.bengaliName) }
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = guestName,
                onValueChange = { guestName = it },
                label = { Text("অতিথির নাম (খালি রাখলে \"সুধী\" বসবে)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Text(
                text = "দাওয়াতের লেখার সাজেশন (ট্যাপ করে বদলান)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HalkhataCardHelper.SUGGESTED_INVITATION_TEXTS.forEachIndexed { idx, text ->
                    FilterChip(
                        selected = uiState.cardInvitationText == text,
                        onClick = { onSetCardInvitationText(text) },
                        label = { Text("সাজেশন ${BengaliFormat.formatInt(idx + 1)}") }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = uiState.cardInvitationText,
                onValueChange = onSetCardInvitationText,
                label = { Text("কার্ডের দাওয়াতের লেখা") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, DividerColor),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "কার্ড প্রিভিউ",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = DarkTeal
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Image(
                        bitmap = previewBitmap,
                        contentDescription = "হালখাতা কার্ড প্রিভিউ",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(HalkhataCardHelper.cardAspectRatio(uiState.selectedDesign))
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        HalkhataCardHelper.printCard(
                            context = context,
                            design = uiState.selectedDesign,
                            settings = uiState.settings,
                            eventDateMillis = uiState.eventDateMillis,
                            invitationText = uiState.cardInvitationText,
                            guestName = guestName.trim()
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkTeal),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("প্রিন্ট", color = Color.White)
                }

                Button(
                    onClick = {
                        val pdf = HalkhataCardHelper.exportCardPdf(
                            context = context,
                            design = uiState.selectedDesign,
                            settings = uiState.settings,
                            eventDateMillis = uiState.eventDateMillis,
                            invitationText = uiState.cardInvitationText,
                            guestName = guestName.trim()
                        )
                        ShareIntentHelper.shareFile(
                            context = context,
                            file = pdf,
                            mimeType = "application/pdf",
                            caption = "হালখাতা দাওয়াত কার্ড PDF",
                            preferWhatsApp = false
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PDF", color = Color.White)
                }

                Button(
                    onClick = {
                        val png = HalkhataCardHelper.exportCardPng(
                            context = context,
                            design = uiState.selectedDesign,
                            settings = uiState.settings,
                            eventDateMillis = uiState.eventDateMillis,
                            invitationText = uiState.cardInvitationText,
                            guestName = guestName.trim()
                        )
                        ShareIntentHelper.shareFile(
                            context = context,
                            file = png,
                            mimeType = "image/png",
                            caption = "শুভ হালখাতা দাওয়াত — ${uiState.settings.shopName}",
                            preferWhatsApp = true
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JomaGreen),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WhatsApp", color = Color.White)
                }
            }
        }
    }
}
