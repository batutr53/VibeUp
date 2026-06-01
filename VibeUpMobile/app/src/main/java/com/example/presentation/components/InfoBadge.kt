package com.example.presentation.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.StatusPalette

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
    val dark = isSystemInDarkTheme()
    val tone = when (type) {
        BadgeType.SUCCESS -> if (dark) StatusPalette.successDark else StatusPalette.successLight
        BadgeType.WARNING -> if (dark) StatusPalette.warningDark else StatusPalette.warningLight
        BadgeType.ERROR -> if (dark) StatusPalette.errorDark else StatusPalette.errorLight
        BadgeType.INFO -> if (dark) StatusPalette.infoDark else StatusPalette.infoLight
    }

    Surface(
        color = tone.background,
        contentColor = tone.foreground,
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
