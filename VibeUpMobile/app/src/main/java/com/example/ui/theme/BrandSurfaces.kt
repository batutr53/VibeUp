package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Composable
fun vibeUpBrandGradient(): Brush {
    return Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.background,
            Color.Transparent
        )
    )
}

@Composable
fun vibeUpAuthHeaderGradient(): Brush {
    val dark = isSystemInDarkTheme()
    return Brush.verticalGradient(
        colors = if (dark) {
            listOf(SurfaceVariantDark, BackgroundDark)
        } else {
            listOf(Color(0xFF063D5F), Color(0xFF121212), BackgroundLight)
        }
    )
}

@Composable
fun vibeUpPremiumGradient(): Brush {
    val dark = isSystemInDarkTheme()
    return Brush.horizontalGradient(
        colors = if (dark) {
            listOf(TertiaryContainerDark, SurfaceVariantDark)
        } else {
            listOf(PremiumGoldContainerLight, TertiaryContainerLight)
        }
    )
}
