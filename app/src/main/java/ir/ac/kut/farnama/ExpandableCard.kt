package ir.ac.kut.farnama

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

@Composable
internal fun ExpandableCard(
    title: String,
    expanded: Boolean,
    toggle: () -> Unit,
    headerModifier: Modifier = Modifier,
    subtitle: String = "",
    action: @Composable () -> Unit = {},
    content: @Composable () -> Unit
) {
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "Chevron")
    val focus = LocalFocusManager.current
    OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Row(
            headerModifier.fillMaxWidth()
                .semantics { stateDescription = if (expanded) "باز" else "بسته" }
                .clickable(role = Role.Button, onClickLabel = if (expanded) "بستن" else "باز کردن") {
                    focus.clearFocus()
                    toggle()
                }
                .padding(horizontal = 16.dp, vertical = 8.dp).heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            }
            action()
            val color = LocalContentColor.current
            Canvas(Modifier.size(20.dp).rotate(rotation)) {
                val tip = Offset(center.x, size.height * 0.65f)
                for (x in listOf(0.2f, 0.8f)) {
                    drawLine(color, Offset(size.width * x, size.height * 0.35f), tip,
                        strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        }
        AnimatedVisibility(visible = expanded) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                HorizontalDivider()
                content()
            }
        }
    }
}
