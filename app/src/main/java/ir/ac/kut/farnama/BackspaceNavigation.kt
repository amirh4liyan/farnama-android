package ir.ac.kut.farnama

import android.view.inputmethod.InputConnectionWrapper
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun BackspaceNavigation(onEmptyDelete: (() -> Unit)?, content: @Composable () -> Unit) {
    val previous by rememberUpdatedState(onEmptyDelete)
    // Soft keyboards can delete surrounding text without sending a Backspace key event.
    val interceptor = remember {
        PlatformTextInputInterceptor { request, next ->
            next.startInputMethod { attrs ->
                object : InputConnectionWrapper(request.createInputConnection(attrs), false) {
                    private fun navigate(before: Int, after: Int): Boolean {
                        val action = previous ?: return false
                        if (before <= 0 || after != 0) return false
                        action()
                        return true
                    }

                    override fun deleteSurroundingText(beforeLength: Int, afterLength: Int) =
                        navigate(beforeLength, afterLength) ||
                            super.deleteSurroundingText(beforeLength, afterLength)

                    override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int) =
                        navigate(beforeLength, afterLength) ||
                            super.deleteSurroundingTextInCodePoints(beforeLength, afterLength)
                }
            }
        }
    }
    InterceptPlatformTextInput(interceptor) {
        Box(Modifier.onPreviewKeyEvent { event ->
            val action = previous
            if (action != null && event.type == KeyEventType.KeyDown && event.key == Key.Backspace) {
                action()
                true
            } else false
        }) { content() }
    }
}
