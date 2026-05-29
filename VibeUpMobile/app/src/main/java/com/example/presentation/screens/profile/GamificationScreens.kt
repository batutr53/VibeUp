package com.example.presentation.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.Badge
import com.example.domain.model.GamificationSummary
import com.example.presentation.viewmodel.AppViewModel
import com.example.ui.theme.responsiveHorizontalPadding

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GamificationScreen(
    viewModel: AppViewModel,
    onBackClick: () -> Unit
) {
    val badges by viewModel.badges.collectAsState()
    val summary by viewModel.gamificationSummary.collectAsState()
    val loading by viewModel.gamificationLoading.collectAsState()
    var selectedCategory by remember { mutableStateOf("Tümü") }
    val categories = remember(badges) { listOf("Tümü") + badges.map { it.category }.distinct() }
    val visibleBadges = badges.filter { selectedCategory == "Tümü" || it.category == selectedCategory }

    LaunchedEffect(Unit) {
        viewModel.refreshGamification()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = responsiveHorizontalPadding(), vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Geri")
            }
            Text(
                text = "Rozetler ve Seviye",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { viewModel.refreshGamification() }) {
                Text("Yenile")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = responsiveHorizontalPadding(),
                end = responsiveHorizontalPadding(),
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                LevelSummaryCard(summary = summary, loading = loading)
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category) }
                        )
                    }
                }
            }
            if (visibleBadges.isEmpty()) {
                item {
                    EmptyBadgeState(loading = loading)
                }
            } else {
                items(visibleBadges, key = { it.id }) { badge ->
                    BadgeCard(
                        badge = badge,
                        onSeen = {
                            if (badge.isEarned && !badge.isSeen) {
                                viewModel.markBadgeSeen(badge.id)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelSummaryCard(summary: GamificationSummary?, loading: Boolean) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Seviye Durumu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            if (summary == null) {
                Text(
                    text = if (loading) "Yükleniyor..." else "Henüz seviye bilgisi yok.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
                )
                return@Column
            }
            Text("Seviye ${summary.level} • ${summary.levelName}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            Text("${summary.totalXp} XP", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
            LinearProgressIndicator(
                progress = { summary.progressToNextLevelPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
            val next = summary.nextLevelXp?.let { "${it - summary.totalXp} XP kaldı" } ?: "Son seviyedesin"
            Text("$next • ${summary.earnedBadgeCount} kazanılmış rozet", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun BadgeCard(
    badge: Badge,
    onSeen: () -> Unit
) {
    Card(
        onClick = onSeen,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (badge.isEarned) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = if (badge.isEarned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.20f),
                contentColor = if (badge.isEarned) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Box(modifier = Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                    Icon(if (badge.isEarned) Icons.Default.EmojiEvents else Icons.Default.Lock, contentDescription = null)
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = badge.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (badge.isEarned && !badge.isSeen) {
                        Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer) {
                            Text("Yeni", modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Text(
                    text = badge.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (badge.isEarned) "Kazanıldı" else "Henüz kazanılmadı",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (badge.isEarned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyBadgeState(loading: Boolean) {
    Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = if (loading) "Rozetler yükleniyor..." else "Bu kategoride rozet yok.",
            modifier = Modifier.padding(18.dp),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
    }
}
