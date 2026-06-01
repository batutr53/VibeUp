package com.example.presentation.screens.premium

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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
                        PlanCard(plan = plan, onMockUpgrade = {
                            viewModel.mockSubscribe(plan.code) { result ->
                                result.fold(
                                    onSuccess = {
                                        actionMessage = "${plan.name} test olarak etkinleştirildi."
                                        refreshSummary()
                                    },
                                    onFailure = { actionMessage = it.message }
                                )
                            }
                        })
                    }
                    actionMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                }
            }
        }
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
private fun PlanCard(plan: PremiumPlan, onMockUpgrade: () -> Unit) {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(plan.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            plan.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            plan.priceMonthly?.let { Text("₺$it / ay", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary) }
            plan.highlightedFeatures.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            Button(onClick = onMockUpgrade, modifier = Modifier.fillMaxWidth()) {
                Text("Test olarak etkinleştir")
            }
        }
    }
}

@Composable
private fun BoxCentered(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally, content = { content() })
}
