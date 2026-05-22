package com.example.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Hata",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Bir Hata Oluştu",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Yeniden Dene", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun CategoryIcon(
    category: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val icon = when (category.lowercase().trim()) {
        "futbol" -> Icons.Default.SportsSoccer
        "voleybol" -> Icons.Default.SportsVolleyball
        "basketbol" -> Icons.Default.SportsBasketball
        "tenis" -> Icons.Default.SportsTennis
        "masa tenisi" -> Icons.Default.SportsKabaddi // alternative icon representation
        "sinema" -> Icons.Default.Movie
        "kahve" -> Icons.Default.Coffee
        "date" -> Icons.Default.Favorite
        "yürüyüş" -> Icons.Default.DirectionsWalk
        else -> Icons.Default.Event
    }
    Icon(
        imageVector = icon,
        contentDescription = "$category İkonu",
        tint = tint,
        modifier = modifier
    )
}

@Composable
fun getCategoryColor(category: String): Color {
    return when (category.lowercase().trim()) {
        "futbol" -> Color(0xFFE8DEF8)       // Vibrant Light Lavender
        "voleybol" -> Color(0xFFD3E4FF)     // Vibrant Soft Sky
        "basketbol" -> Color(0xFFFFD7C2)    // Warm sand
        "tenis" -> Color(0xFFC1F1D5)        // Vibrant Fresh Mint
        "masa tenisi" -> Color(0xFFE8DEF8)  // Light Lavender
        "sinema" -> Color(0xFFFFD8E4)       // Beautiful Lilac/Rose
        "kahve" -> Color(0xFFD3E4FF)        // Light Blue as per markup
        "date" -> Color(0xFFFFD8E4)         // Romantic Warm Pink
        "yürüyüş" -> Color(0xFFC1F1D5)      // Mint Green
        else -> MaterialTheme.colorScheme.primaryContainer
    }
}

@Composable
fun getCategoryOnColor(category: String): Color {
    return when (category.lowercase().trim()) {
        "futbol" -> Color(0xFF21005D)
        "voleybol" -> Color(0xFF001D35)
        "basketbol" -> Color(0xFF442C00)
        "tenis" -> Color(0xFF00210B)
        "masa tenisi" -> Color(0xFF21005D)
        "sinema" -> Color(0xFF410E0B)
        "kahve" -> Color(0xFF001D35)
        "date" -> Color(0xFF410E0B)
        "yürüyüş" -> Color(0xFF00210B)
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
}

@Composable
fun RatingBadge(
    rating: Double,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f),
        contentColor = MaterialTheme.colorScheme.tertiary,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.tertiary
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = rating.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
fun StaggeredReveal(
    delay: Int = 100,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(delay.toLong())
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(400)) + slideInVertically(
            initialOffsetY = { 30 },
            animationSpec = tween(400)
        )
    ) {
        content()
    }
}
