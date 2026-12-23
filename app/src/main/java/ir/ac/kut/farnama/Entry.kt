package ir.ac.kut.farnama

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Composable
internal fun Entry(
    label: String,
    hint: String,
    value: String,
    update: (String) -> Unit,
    multiline: Boolean = false,
    allowLineBreaks: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text,
    transformation: VisualTransformation = VisualTransformation.None,
    requester: FocusRequester? = null,
    previous: (() -> Unit)? = null,
    advance: (() -> Unit)? = null,
    enabled: Boolean = true,
    required: Boolean = false,
    showErrors: Boolean = false
) {
    val focus = LocalFocusManager.current
    val handleAction = advance ?: { focus.clearFocus() }
    var wasFocused by remember { mutableStateOf(false) }
    val fieldStyle = if (keyboard == KeyboardType.Phone) {
        LocalTextStyle.current.copy(
            fontFamily = FontFamily.Monospace,
            textDirection = TextDirection.Ltr
        )
    } else LocalTextStyle.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (required) "$label *" else label)
        BackspaceNavigation(if (enabled && value.isEmpty()) previous else null) {
            OutlinedTextField(
                enabled = enabled,
                isError = showErrors && required && value.isBlank(),
                value = value,
                onValueChange = update,
                modifier = Modifier.fillMaxWidth()
                    .then(if (requester == null) Modifier else Modifier.focusRequester(requester))
                    .onFocusChanged { state ->
                        if (wasFocused && !state.isFocused) {
                            val trimmed = value.trim()
                            if (trimmed != value) update(trimmed)
                        }
                        wasFocused = state.isFocused
                    },
                placeholder = {
                    if (keyboard == KeyboardType.Phone) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(hint, Modifier.fillMaxWidth(), style = fieldStyle)
                        }
                    } else {
                        Text(hint)
                    }
                },
                textStyle = fieldStyle,
                singleLine = !multiline,
                minLines = if (multiline) 5 else 1,
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboard,
                    imeAction = when {
                        allowLineBreaks -> ImeAction.Default
                        advance != null -> ImeAction.Next
                        else -> ImeAction.Done
                    }
                ),
                keyboardActions = KeyboardActions(
                    onNext = { handleAction() },
                    onDone = { handleAction() }
                ),
                visualTransformation = transformation,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        }
    }
}

internal fun groupedPhone(digits: String) = buildString {
    digits.forEachIndexed { index, digit ->
        if (index == 4 || index == 7) append(' ')
        append(digit)
    }
}
