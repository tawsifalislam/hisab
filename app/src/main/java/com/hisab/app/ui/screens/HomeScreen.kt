package com.hisab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisab.app.R
import com.hisab.app.ui.components.SummaryStatCard
import com.hisab.app.ui.theme.BrightTeal
import com.hisab.app.ui.theme.Cream
import com.hisab.app.ui.theme.DarkTeal
import com.hisab.app.ui.theme.DarkTealContainer
import com.hisab.app.ui.theme.DividerColor
import com.hisab.app.ui.theme.Gold
import com.hisab.app.ui.theme.JomaGreen
import com.hisab.app.ui.theme.OverdueRed
import com.hisab.app.ui.theme.OverdueRedBg
import com.hisab.app.ui.theme.PrimaryLight
import com.hisab.app.ui.theme.TextPrimary
import com.hisab.app.ui.theme.TextSecondary
import com.hisab.app.ui.viewmodel.HomeUiState
import com.hisab.app.util.DashboardVoiceDraft
import com.hisab.app.util.BengaliFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    accountName: String,
    onNavigateSales: () -> Unit,
    onNavigateExpenses: () -> Unit,
    onNavigateBaki: () -> Unit,
    onNavigateAreaBaki: () -> Unit,
    onNavigateDena: () -> Unit,
    onNavigateDailyReport: () -> Unit,
    onNavigateMonthlyHisab: () -> Unit,
    onNavigateCashReconciliation: () -> Unit,
    onNavigateReminders: () -> Unit,
    onNavigateHalkhata: () -> Unit,
    onNavigateSettings: () -> Unit,
    onSaveVoiceCommand: (DashboardVoiceDraft, Double, String, String, String, String, (String?) -> Unit) -> Unit
) {
    var showVoiceCommand by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Cream,
            topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .padding(3.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.hisab_logo),
                                contentDescription = "হিসাব",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = uiState.shopName,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "স্বাগতম, $accountName",
                                style = MaterialTheme.typography.labelSmall,
                                color = PrimaryLight
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateReminders) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = "তাগাদা")
                    }
                    IconButton(onClick = onNavigateSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "সেটিংস")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkTealContainer,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
            },
            bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Cream)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Button(
                    onClick = { showVoiceCommand = true },
                    colors = ButtonDefaults.buttonColors(containerColor = DarkTeal),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "কথা বলে হিসাব যোগ করুন",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    top = 14.dp,
                    end = 14.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            if (uiState.overdueCount > 0) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onNavigateReminders),
                        colors = CardDefaults.cardColors(containerColor = OverdueRedBg),
                        border = BorderStroke(1.dp, OverdueRed.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = OverdueRed
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "${BengaliFormat.formatInt(uiState.overdueCount)} জন কাস্টমারের ৩০ দিনের বেশি পুরনো বাকি আছে — তাগাদা পাঠান",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = OverdueRed
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "আজকের হিসাব",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryStatCard(
                        title = "আজকের বিক্রি",
                        amountText = BengaliFormat.formatTaka(uiState.todaySales),
                        accentColor = DarkTeal,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateSales
                    )
                    SummaryStatCard(
                        title = "আজকের খরচ",
                        amountText = BengaliFormat.formatTaka(uiState.todayExpenses),
                        accentColor = OverdueRed,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateExpenses
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryStatCard(
                        title = "আজ বাকি আদায়",
                        amountText = BengaliFormat.formatTaka(uiState.todayBakiCollection),
                        accentColor = JomaGreen,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateBaki
                    )
                    SummaryStatCard(
                        title = "ক্যাশে আছে (হিসাবে)",
                        amountText = BengaliFormat.formatTaka(uiState.cashInHand),
                        accentColor = DarkTeal,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateCashReconciliation
                    )
                }
            }

            item {
                Text(
                    text = "সর্বমোট বাকি ও দেনা",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryStatCard(
                        title = "মোট বাকি (পাবেন)",
                        amountText = BengaliFormat.formatTaka(uiState.totalBaki),
                        subtitle = "কাস্টমারের খাতা",
                        accentColor = JomaGreen,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateBaki
                    )
                    SummaryStatCard(
                        title = "মোট দেনা (দিবেন)",
                        amountText = BengaliFormat.formatTaka(uiState.totalDena),
                        subtitle = "সাপ্লায়ারের খাতা",
                        accentColor = OverdueRed,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateDena
                    )
                }
            }

            item {
                Text(
                    text = "দ্রুত কাজ",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionTile("বিক্রি যোগ", Icons.Default.AddShoppingCart, DarkTeal, Modifier.weight(1f), onNavigateSales)
                        QuickActionTile("খরচ যোগ", Icons.Default.Payments, OverdueRed, Modifier.weight(1f), onNavigateExpenses)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionTile("বাকির খাতা", Icons.Default.MenuBook, DarkTeal, Modifier.weight(1f), onNavigateBaki)
                        QuickActionTile("দেনার খাতা", Icons.Default.Storefront, Gold, Modifier.weight(1f), onNavigateDena)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionTile("দৈনিক হিসাব", Icons.Default.Assessment, DarkTeal, Modifier.weight(1f), onNavigateDailyReport)
                        QuickActionTile("ক্যাশ মেলানো", Icons.Default.AccountBalanceWallet, JomaGreen, Modifier.weight(1f), onNavigateCashReconciliation)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionTile("মাসিক হিসাব", Icons.Default.Assessment, JomaGreen, Modifier.weight(1f), onNavigateMonthlyHisab)
                        Spacer(Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionTile("হালখাতা প্যাকেজ", Icons.Default.AutoAwesome, Gold, Modifier.weight(1f), onNavigateHalkhata)
                        QuickActionTile("বাকির রিমাইন্ডার", Icons.Default.ReceiptLong, OverdueRed, Modifier.weight(1f), onNavigateReminders)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickActionTile("এলাকা/গ্রাম", Icons.Default.LocationOn, JomaGreen, Modifier.weight(1f), onNavigateAreaBaki)
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            }
        }

        if (showVoiceCommand) {
            DashboardVoiceCommandDialog(
                knownCustomers = uiState.knownCustomers,
                knownProducts = uiState.knownProducts,
                onDismiss = { showVoiceCommand = false },
                onSave = { draft, amount, name, village, description, product, onResult ->
                    onSaveVoiceCommand(draft, amount, name, village, description, product) { error ->
                        if (error == null) showVoiceCommand = false
                        onResult(error)
                    }
                }
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val gradientColor = if (title == "খরচ যোগ" || title == "বাকির রিমাইন্ডার") {
        Color(211, 47, 47).copy(alpha = 0.20f)
    } else {
        Color(69, 166, 106).copy(alpha = 0.28f)
    }
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, DividerColor),
        shape = shape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.horizontalGradient(listOf(gradientColor, Color.White)))
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(38.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
        }
    }
}
