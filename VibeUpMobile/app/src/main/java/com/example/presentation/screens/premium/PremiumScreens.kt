package com.example.presentation.screens.premium

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.domain.model.PaywallInfo
import com.example.domain.model.PremiumPlan
import com.example.domain.model.PremiumSummary
import com.example.domain.premium.PremiumFeatureLabels
import com.example.presentation.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumPlansScreen(
    viewModel: AppViewModel,
    onBackClick: () -> Unit
) {
    var summary by remember { mutableStateOf<PremiumSummary?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var actionMessage by remember { mutableStateOf<String?>(null) }
    var selectedPlan by remember { mutableStateOf<PremiumPlan?>(null) }
    var cardHolder by remember { mutableStateOf("") }
    var cardNumber by remember { mutableStateOf("") }
    var expMonth by remember { mutableStateOf("") }
    var expYear by remember { mutableStateOf("") }
    var cv2 by remember { mutableStateOf("") }
    var isPaying by remember { mutableStateOf(false) }
    var trPosHtml by remember { mutableStateOf<String?>(null) }

    fun refreshSummary() {
        isLoading = true
        viewModel.loadPremiumSummary { result ->
            result.fold(
                onSuccess = { summary = it; error = null },
                onFailure = { error = it.message }
            )
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        refreshSummary()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Premium Planlar", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
                    }
                }
            )
        }
    ) { padding ->
        when {
            isLoading -> BoxCentered(Modifier.padding(padding)) { CircularProgressIndicator() }
            error != null -> BoxCentered(Modifier.padding(padding)) { Text(error.orEmpty(), color = MaterialTheme.colorScheme.error) }
            summary != null -> {
                val data = summary!!
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CurrentPlanCard(data)
                    PremiumValueCenter(summary = data)
                    Text("Kullanım", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    data.usage.forEach { usage ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(Modifier.padding(14.dp)) {
                                Text(
                                    PremiumFeatureLabels.featureName(usage.featureCode),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "${PremiumFeatureLabels.periodLabel(usage.period)} limit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                val limit = usage.limit ?: 0
                                if (limit > 0) {
                                    LinearProgressIndicator(
                                        progress = { (usage.used.toFloat() / limit.toFloat()).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "${usage.used} / $limit kullanıldı",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    usage.remaining?.let { remaining ->
                                        Text(
                                            "Kalan: $remaining",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                } else {
                                    Text("${usage.used} kullanım", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    Text("Yükseltme seçenekleri", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    data.availablePlans.forEach { plan ->
                        PlanCard(plan = plan, onUpgrade = { selectedPlan = plan; actionMessage = null })
                    }
                    actionMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                }
            }
        }
    }
    selectedPlan?.let { plan ->
        val digits = cardNumber.filter(Char::isDigit).take(19)
        AlertDialog(
            onDismissRequest = { if (!isPaying) selectedPlan = null },
            title = { Text("${plan.name} premium ödemesi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ödeme TRPOS 3D güvenli ödeme ekranında tamamlanır.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(cardHolder, { cardHolder = it }, label = { Text("Kart sahibi") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(digits.chunked(4).joinToString(" "), { cardNumber = it.filter(Char::isDigit).take(19) }, label = { Text("Kart numarası") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(expMonth, { expMonth = it.filter(Char::isDigit).take(2) }, label = { Text("Ay") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(expYear, { expYear = it.filter(Char::isDigit).take(4) }, label = { Text("Yıl") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(cv2, { cv2 = it.filter(Char::isDigit).take(4) }, label = { Text("CVV") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation(), modifier = Modifier.weight(1f))
                    }
                    if (isPaying) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            },
            dismissButton = { OutlinedButton(onClick = { selectedPlan = null }, enabled = !isPaying) { Text("Vazgeç") } },
            confirmButton = {
                Button(enabled = !isPaying && cardHolder.isNotBlank() && digits.length >= 15 && expMonth.length == 2 && expYear.length == 4 && cv2.length >= 3, onClick = {
                    isPaying = true
                    viewModel.startTrPosPremiumPayment(plan.code, "Monthly", cardHolder, digits, expMonth, expYear, cv2) { result ->
                        isPaying = false
                        result.fold(onSuccess = { html -> selectedPlan = null; trPosHtml = html }, onFailure = { actionMessage = it.message })
                    }
                }) { Text("TRPOS ile güvenli öde") }
            }
        )
    }
    trPosHtml?.let { html ->
        AlertDialog(
            onDismissRequest = { trPosHtml = null; refreshSummary() },
            title = { Text("TRPOS 3D güvenli ödeme") },
            text = { AndroidView(factory = { WebView(it).apply { webViewClient = WebViewClient(); settings.javaScriptEnabled = true; loadDataWithBaseURL("https://vpostest.trpos.com/", html, "text/html", "UTF-8", null) } }, modifier = Modifier.fillMaxWidth().height(520.dp)) },
            confirmButton = { Button(onClick = { trPosHtml = null; refreshSummary() }) { Text("Ödemeyi kontrol et") } }
        )
    }
}

@Composable
fun PaywallBottomSheet(
    paywall: PaywallInfo,
    onUpgrade: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(10.dp))
        Text(paywall.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Text(paywall.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (paywall.used != null && paywall.limit != null) {
            Spacer(Modifier.height(10.dp))
            Text("${paywall.used}/${paywall.limit} kullanıldı", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(16.dp))
        Button(onClick = onUpgrade, modifier = Modifier.fillMaxWidth()) {
            Text(paywall.ctaText.ifBlank { "Plana geç" })
        }
        OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text("Şimdilik vazgeç")
        }
    }
}

@Composable
private fun CurrentPlanCard(summary: PremiumSummary) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Star, contentDescription = null)
            Column(Modifier.padding(start = 12.dp)) {
                Text("Mevcut plan", style = MaterialTheme.typography.labelMedium)
                Text(summary.currentPlan.name, fontWeight = FontWeight.ExtraBold)
                Text(
                    PremiumFeatureLabels.planStatusLabel(summary.currentPlan.status),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun PremiumValueCenter(summary: PremiumSummary) {
    val values = listOf(
        PremiumValueItem("Haritali etkinlik", "event.map_route", "Rota, mola ve canli takip akislari", Icons.Default.Map),
        PremiumValueItem("QR check-in", "event.qr_checkin", "Katilimci girisini hizli dogrula", Icons.Default.QrCodeScanner),
        PremiumValueItem("AI asistan", "ai.event_assistant", "Duyuru ve etkinlik metni uret", Icons.Default.Star),
        PremiumValueItem("Toplu davet", "event.bulk_invite.monthly_limit", "Takim ve takipci kitlesini hizli cagir", Icons.Default.Groups),
        PremiumValueItem("Icerik limiti", "post.monthly_limit", "Daha fazla gonderi ve hikaye alani", Icons.Default.CheckCircle)
    )

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Premium Deger Merkezi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            Text(
                "Planin sahada hangi gucleri actigini tek bakista gor.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PremiumRealizedValue(summary = summary)
            values.chunked(2).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowItems.forEach { item ->
                        PremiumValueTile(
                            item = item,
                            unlocked = summary.entitlementEnabled(item.featureCode),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private data class PremiumValueItem(
    val title: String,
    val featureCode: String,
    val description: String,
    val icon: ImageVector
)

@Composable
private fun PremiumRealizedValue(summary: PremiumSummary) {
    val unlockedCount = summary.entitlements.values.count { value ->
        when (value) {
            is Boolean -> value
            is Number -> value.toInt() > 0
            else -> false
        }
    }
    val totalLimit = summary.usage.mapNotNull { it.limit }.sum()
    val totalUsed = summary.usage.sumOf { it.used }
    val remaining = summary.usage.mapNotNull { it.remaining }.sum()

    Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Bu ayki Premium kazanimi", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PremiumValueMetric("Acik guc", unlockedCount.toString(), Modifier.weight(1f))
                PremiumValueMetric("Kullanim", totalUsed.toString(), Modifier.weight(1f))
                PremiumValueMetric("Kalan", if (totalLimit > 0) remaining.toString() else "Limitsiz", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PremiumValueMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PremiumValueTile(
    item: PremiumValueItem,
    unlocked: Boolean,
    modifier: Modifier = Modifier
) {
    val tone = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = if (unlocked) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(item.icon, contentDescription = null, tint = tone)
            Text(item.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(if (unlocked) "Acik" else "Premium ile acilir", style = MaterialTheme.typography.labelSmall, color = tone, fontWeight = FontWeight.Bold)
        }
    }
}

private fun PremiumSummary.entitlementEnabled(featureCode: String): Boolean {
    val direct = entitlements[featureCode]
    if (direct is Boolean) return direct
    if (direct is Number) return direct.toInt() > 0
    val usageItem = usage.firstOrNull { it.featureCode == featureCode }
    return usageItem?.let { (it.limit ?: 0) > it.used || it.limit == null } ?: false
}

@Composable
private fun PlanCard(plan: PremiumPlan, onUpgrade: () -> Unit) {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(plan.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            plan.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            plan.priceMonthly?.let { Text("₺$it / ay", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary) }
            plan.highlightedFeatures.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            Button(onClick = onUpgrade, modifier = Modifier.fillMaxWidth()) {
                Text("Premium'a geç")
            }
        }
    }
}

@Composable
private fun BoxCentered(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally, content = { content() })
}
