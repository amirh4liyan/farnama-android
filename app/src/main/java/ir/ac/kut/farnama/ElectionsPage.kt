package ir.ac.kut.farnama

import androidx.activity.compose.BackHandler
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

@Composable
internal fun ElectionsPage(onExit: () -> Unit) {
    BackHandler(onBack = onExit)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(topBar = { PageToolbar(Page.Elections.label, onExit, "خانه") }) { padding ->
            Box(Modifier.padding(padding).fillMaxSize().roundedPageContent())
        }
    }
}
