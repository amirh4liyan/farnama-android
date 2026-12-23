package ir.ac.kut.farnama

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val BRIEF_MESSAGE_DURATION_MS = 2_000L

private val LocalPageMessages = staticCompositionLocalOf<SnackbarHostState> {
    error("Page code shortcuts require a PageScaffold")
}

private class BriefMessage(override val message: String) : SnackbarVisuals {
    override val duration = SnackbarDuration.Indefinite
    override val actionLabel: String? = null
    override val withDismissAction = false
}

internal suspend fun SnackbarHostState.showBriefMessage(message: String) {
    currentSnackbarData?.dismiss()
    showSnackbar(BriefMessage(message))
}

@Composable
internal fun PageScaffold(
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    topBar: @Composable () -> Unit,
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    content: @Composable (PaddingValues) -> Unit
) {
    CompositionLocalProvider(LocalPageMessages provides snackbarHostState) {
        Scaffold(
            modifier = modifier,
            topBar = topBar,
            bottomBar = bottomBar,
            floatingActionButton = floatingActionButton,
            floatingActionButtonPosition = floatingActionButtonPosition,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    if (data.visuals is BriefMessage) {
                        val accessibility = LocalAccessibilityManager.current
                        LaunchedEffect(data) {
                            delay(accessibility?.calculateRecommendedTimeoutMillis(
                                BRIEF_MESSAGE_DURATION_MS, containsText = true
                            ) ?: BRIEF_MESSAGE_DURATION_MS)
                            data.dismiss()
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Surface(
                                modifier = Modifier.padding(12.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.inverseSurface,
                                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                                shadowElevation = 4.dp
                            ) {
                                Text(
                                    data.visuals.message,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    } else {
                        Snackbar(data)
                    }
                }
            },
            content = content
        )
    }
}

@Composable
internal fun Modifier.showPageCodeOnLongPress(code: String): Modifier {
    val host = LocalPageMessages.current
    val scope = rememberCoroutineScope()
    fun showCode() {
        scope.launch {
            val digits = code.map { '۰' + it.digitToInt() }.joinToString("")
            host.showBriefMessage("کد صفحه: $digits")
        }
    }

    return semantics {
        onLongClick("نمایش کد مستقیم صفحه") {
            showCode()
            true
        }
    }.pointerInput(host, code) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
            showCode()
            // Consume the release before the Material control can treat it as a click.
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
}
