package com.example.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    errorText: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    onTrailingIconClick: (() -> Unit)? = null,
    supportingText: String? = null,
    maxLength: Int? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    showCharCounter: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    valueFormatter: ((String) -> String)? = null,
    significantChar: (Char) -> Boolean = Char::isDigit
) {
    if (valueFormatter != null) {
        FormattedAppTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            modifier = modifier,
            placeholder = placeholder,
            errorText = errorText,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            onTrailingIconClick = onTrailingIconClick,
            supportingText = supportingText,
            maxLength = maxLength,
            keyboardType = keyboardType,
            imeAction = imeAction,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            showCharCounter = showCharCounter,
            minLines = minLines,
            maxLines = maxLines,
            valueFormatter = valueFormatter,
            significantChar = significantChar
        )
        return
    }

    var isPasswordVisible by remember { mutableStateOf(false) }
    val isPassword = keyboardType == KeyboardType.Password
    val visualTransformation = when {
        isPassword && !isPasswordVisible -> PasswordVisualTransformation()
        else -> VisualTransformation.None
    }
    val helperText = errorText ?: supportingText

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = { newValue ->
                if (maxLength == null || newValue.length <= maxLength) {
                    onValueChange(newValue)
                }
            },
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = placeholder?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
            leadingIcon = leadingIcon?.let {
                {
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = if (errorText != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            trailingIcon = {
                AppTextFieldTrailingIcon(
                    isPassword = isPassword,
                    isPasswordVisible = isPasswordVisible,
                    onTogglePassword = { isPasswordVisible = !isPasswordVisible },
                    trailingIcon = trailingIcon,
                    onTrailingIconClick = onTrailingIconClick
                )
            },
            supportingText = helperText?.let {
                {
                    Text(
                        text = it,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            isError = errorText != null,
            visualTransformation = visualTransformation,
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = imeAction
            ),
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            shape = RoundedCornerShape(8.dp),
            colors = AppTextFieldDefaults.colors(errorText != null),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        )

        if (showCharCounter && maxLength != null) {
            AppTextFieldCharCounter(value.length, maxLength)
        }
    }
}

@Composable
private fun FormattedAppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier,
    placeholder: String?,
    errorText: String?,
    leadingIcon: ImageVector?,
    trailingIcon: ImageVector?,
    onTrailingIconClick: (() -> Unit)?,
    supportingText: String?,
    maxLength: Int?,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    keyboardActions: KeyboardActions,
    singleLine: Boolean,
    showCharCounter: Boolean,
    minLines: Int,
    maxLines: Int,
    valueFormatter: (String) -> String,
    significantChar: (Char) -> Boolean
) {
    var textFieldValue by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }

    LaunchedEffect(value) {
        if (value != textFieldValue.text) {
            textFieldValue = TextFieldValue(
                text = value,
                selection = TextRange(value.length.coerceIn(0, value.length))
            )
        }
    }

    var isPasswordVisible by remember { mutableStateOf(false) }
    val isPassword = keyboardType == KeyboardType.Password
    val visualTransformation = when {
        isPassword && !isPasswordVisible -> PasswordVisualTransformation()
        else -> VisualTransformation.None
    }
    val helperText = errorText ?: supportingText

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = textFieldValue,
            onValueChange = { proposed ->
                val updated = FormattedTextFieldHelper.applyFormatChange(
                    proposed = proposed,
                    formatter = valueFormatter,
                    significantChar = significantChar,
                    maxLength = maxLength
                )
                textFieldValue = updated
                onValueChange(updated.text)
            },
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = placeholder?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
            leadingIcon = leadingIcon?.let {
                {
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = if (errorText != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            trailingIcon = {
                AppTextFieldTrailingIcon(
                    isPassword = isPassword,
                    isPasswordVisible = isPasswordVisible,
                    onTogglePassword = { isPasswordVisible = !isPasswordVisible },
                    trailingIcon = trailingIcon,
                    onTrailingIconClick = onTrailingIconClick
                )
            },
            supportingText = helperText?.let {
                {
                    Text(
                        text = it,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            isError = errorText != null,
            visualTransformation = visualTransformation,
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = imeAction
            ),
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            shape = RoundedCornerShape(8.dp),
            colors = AppTextFieldDefaults.colors(errorText != null),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        )

        if (showCharCounter && maxLength != null) {
            AppTextFieldCharCounter(textFieldValue.text.length, maxLength)
        }
    }
}

@Composable
private fun AppTextFieldTrailingIcon(
    isPassword: Boolean,
    isPasswordVisible: Boolean,
    onTogglePassword: () -> Unit,
    trailingIcon: ImageVector?,
    onTrailingIconClick: (() -> Unit)?
) {
    when {
        isPassword -> {
            IconButton(onClick = onTogglePassword) {
                Icon(
                    imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = if (isPasswordVisible) "Gizle" else "Göster"
                )
            }
        }
        trailingIcon != null && onTrailingIconClick != null -> {
            IconButton(onClick = onTrailingIconClick) {
                Icon(imageVector = trailingIcon, contentDescription = "Seç")
            }
        }
        trailingIcon != null -> {
            Icon(imageVector = trailingIcon, contentDescription = null)
        }
    }
}

@Composable
private fun AppTextFieldCharCounter(currentLength: Int, maxLength: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, start = 4.dp, end = 4.dp),
        horizontalArrangement = Arrangement.End
    ) {
        Text(
            text = "$currentLength / $maxLength",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
    }
}

private object AppTextFieldDefaults {
    @Composable
    fun colors(isError: Boolean) = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
        errorBorderColor = MaterialTheme.colorScheme.error
    )
}
