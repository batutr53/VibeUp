package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class WindowWidthSizeClass {
    Compact,
    Medium,
    Expanded
}

@Composable
fun rememberWindowWidthSizeClass(): WindowWidthSizeClass {
    val width = LocalConfiguration.current.screenWidthDp
    return when {
        width < 360 -> WindowWidthSizeClass.Compact
        width < 600 -> WindowWidthSizeClass.Medium
        else -> WindowWidthSizeClass.Expanded
    }
}

@Composable
fun isCompactWidth(): Boolean = rememberWindowWidthSizeClass() == WindowWidthSizeClass.Compact

@Composable
fun responsiveHorizontalPadding(): Dp {
    return when (rememberWindowWidthSizeClass()) {
        WindowWidthSizeClass.Compact -> 16.dp
        WindowWidthSizeClass.Medium -> 20.dp
        WindowWidthSizeClass.Expanded -> 28.dp
    }
}

@Composable
fun responsiveScreenPadding(): Dp {
    return when (rememberWindowWidthSizeClass()) {
        WindowWidthSizeClass.Compact -> 16.dp
        WindowWidthSizeClass.Medium -> 20.dp
        WindowWidthSizeClass.Expanded -> 24.dp
    }
}

@Composable
fun responsiveHeroHeight(): Dp {
    val configuration = LocalConfiguration.current
    val width = configuration.screenWidthDp.dp
    val viewportCap = (configuration.screenHeightDp * 0.44f).dp
    return when (rememberWindowWidthSizeClass()) {
        WindowWidthSizeClass.Compact -> (width * 0.88f).coerceIn(250.dp, viewportCap.coerceAtLeast(250.dp))
        WindowWidthSizeClass.Medium -> (width * 0.92f).coerceIn(300.dp, viewportCap.coerceAtLeast(300.dp))
        WindowWidthSizeClass.Expanded -> 420.dp.coerceAtMost(viewportCap.coerceAtLeast(320.dp))
    }
}

@Composable
fun responsiveMediaHeight(): Dp {
    val width = LocalConfiguration.current.screenWidthDp.dp
    return when (rememberWindowWidthSizeClass()) {
        WindowWidthSizeClass.Compact -> (width * 0.66f).coerceIn(200.dp, 240.dp)
        WindowWidthSizeClass.Medium -> (width * 0.68f).coerceIn(230.dp, 280.dp)
        WindowWidthSizeClass.Expanded -> 320.dp
    }
}

@Composable
fun responsiveTitleSizeSp() = when (rememberWindowWidthSizeClass()) {
    WindowWidthSizeClass.Compact -> 20.sp
    WindowWidthSizeClass.Medium -> 22.sp
    WindowWidthSizeClass.Expanded -> 24.sp
}
