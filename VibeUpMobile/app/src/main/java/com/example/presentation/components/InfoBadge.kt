package com.example.presentation.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class BadgeType {
    SUCCESS, WARNING, ERROR, INFO
}

@Composable
fun InfoBadge(
    text: String,
    type: BadgeType,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val bg = when (type) {
        BadgeType.SUCCESS -> Color(0xFFE2F9EB)
        BadgeType.WARNING -> Color(0xFFFFF2E2)
        BadgeType.ERROR -> Color(0xFFFFECEB)
        BadgeType.INFO -> Color(0xFFE5F1FF)
    }

    val tc = when (type) {
        BadgeType.SUCCESS -> Color(0xFF1EA853)
        BadgeType.WARNING -> Color(0xFFD47C03)
        BadgeType.ERROR -> Color(0xFFE53935)
        BadgeType.INFO -> Color(0xFF1976D2)
    }

    Surface(
        color = bg,
        contentColor = tc,
        shape = RoundedCornerShape(100.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            )
        }
    }
}
