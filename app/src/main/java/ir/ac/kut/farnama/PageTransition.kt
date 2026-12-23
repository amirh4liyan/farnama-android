package ir.ac.kut.farnama

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

private const val ExitMillis = 80
private const val EnterMillis = 160

@Composable
internal fun <T> PageTransition(
    target: T,
    modifier: Modifier = Modifier,
    contentKey: (T) -> Any? = { it },
    content: @Composable (T) -> Unit
) {
    AnimatedContent(
        targetState = target,
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentKey = contentKey,
        label = "Page fade through",
        transitionSpec = {
            val enter = fadeIn(tween(EnterMillis, delayMillis = ExitMillis, easing = LinearOutSlowInEasing))
            val exit = fadeOut(tween(ExitMillis, easing = FastOutLinearInEasing))
            (enter togetherWith exit).using(null)
        }
    ) { page -> content(page) }
}
