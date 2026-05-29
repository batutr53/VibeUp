package com.example.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.isCompactWidth
import com.example.ui.theme.responsiveHorizontalPadding
import com.example.ui.theme.responsiveMaxFormWidth
import com.example.ui.theme.responsiveScreenPadding

@Composable
fun Modifier.appFormWidth(): Modifier {
    val max = responsiveMaxFormWidth()
    return if (max == Dp.Unspecified) {
        fillMaxWidth()
    } else {
        fillMaxWidth().widthIn(max = max)
    }
}

@Composable
fun AppScreenFormContainer(
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .appFormWidth()
                .padding(horizontal = responsiveScreenPadding()),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(horizontalAlignment = horizontalAlignment) {
                content()
            }
        }
    }
}

@Composable
fun AppScrollableFormColumn(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalSpacing: Dp = 16.dp,
    includeImePadding: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (includeImePadding) Modifier.imePadding() else Modifier)
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content
    )
}

@Composable
fun AppSheetFormColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    AppScrollableFormColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = responsiveHorizontalPadding())
            .padding(bottom = 24.dp),
        content = content
    )
}

@Composable
fun AppAdaptiveFieldRow(
    modifier: Modifier = Modifier,
    spacing: Dp = 12.dp,
    forceStack: Boolean = false,
    first: @Composable () -> Unit,
    second: @Composable () -> Unit
) {
    val stack = forceStack || isCompactWidth()
    if (stack) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            Box(Modifier.fillMaxWidth()) { first() }
            Box(Modifier.fillMaxWidth()) { second() }
        }
    } else {
        androidx.compose.foundation.layout.Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            Box(Modifier.weight(1f)) { first() }
            Box(Modifier.weight(1f)) { second() }
        }
    }
}

@Composable
fun AppBodyText(
    text: String,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    textAlign: TextAlign? = null
) {
    Text(
        text = text,
        modifier = modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign
    )
}

@Composable
fun AppSectionTitle(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        modifier = modifier.fillMaxWidth(),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}
