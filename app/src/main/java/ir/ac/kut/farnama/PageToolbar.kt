package ir.ac.kut.farnama

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val pageShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

@Composable
internal fun Modifier.roundedPageContent(): Modifier {
    val colors = MaterialTheme.colorScheme
    return background(colors.primaryContainer)
        .clip(pageShape)
        .background(colors.background)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun toolbarColors() = with(MaterialTheme.colorScheme) {
    TopAppBarDefaults.topAppBarColors(
        containerColor = primaryContainer,
        scrolledContainerColor = primaryContainer,
        titleContentColor = onPrimaryContainer,
        navigationIconContentColor = primary,
        actionIconContentColor = primary
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PageToolbar(
    title: String,
    onBack: () -> Unit,
    backLabel: String = "بازگشت",
    enabled: Boolean = true,
    backPage: Page? = Page.Home
) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        actions = {
            TextButton(
                onClick = onBack,
                enabled = enabled,
                modifier = if (enabled && backPage != null) Modifier.showPageCodeOnLongPress(backPage.code) else Modifier
            ) { Text(backLabel) }
        },
        colors = toolbarColors()
    )
}
