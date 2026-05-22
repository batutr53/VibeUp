package com.example.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight

@Composable
fun PriceText(
    price: Double,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium
) {
    val formatted = if (price == 0.0) "Ücretsiz" else "${price.toInt()} ₺"
    val color = if (price == 0.0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary

    Text(
        text = formatted,
        style = style.copy(
            fontWeight = FontWeight.ExtraBold,
            color = color
        ),
        modifier = modifier
    )
}
