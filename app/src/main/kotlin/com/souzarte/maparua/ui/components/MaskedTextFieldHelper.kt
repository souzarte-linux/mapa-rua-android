package com.souzarte.maparua.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.souzarte.maparua.util.MaskedInputResult

/**
 * Bridges a String-backed Compose state with a [TextFieldValue] so that input
 * masks (like CEP formatting) preserve the cursor position instead of jumping
 * backwards when separator characters are inserted or removed.
 */
@Composable
fun rememberMaskedTextFieldValue(
    value: String,
    onValueChange: (String) -> Unit,
    mask: (text: String, cursor: Int) -> MaskedInputResult
): Pair<TextFieldValue, (TextFieldValue) -> Unit> {
    var state by remember {
        mutableStateOf(
            value = TextFieldValue(text = value, selection = TextRange(value.length)),
            policy = referentialEqualityPolicy()
        )
    }

    val currentValue = if (state.text == value) {
        state
    } else {
        TextFieldValue(text = value, selection = TextRange(value.length))
    }

    SideEffect {
        if (state.text != value) {
            state = currentValue
        }
    }

    val handleChange: (TextFieldValue) -> Unit = { incoming ->
        val masked = mask(incoming.text, incoming.selection.end)
        val next = if (masked.text == incoming.text) {
            incoming
        } else {
            TextFieldValue(
                text = masked.text,
                selection = TextRange(masked.cursor)
            )
        }
        state = next
        if (next.text != value) {
            onValueChange(next.text)
        }
    }

    return currentValue to handleChange
}
