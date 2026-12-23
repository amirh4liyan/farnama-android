package ir.ac.kut.farnama

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.ac.kut.farnama.ui.home.HomeViewModel
import ir.ac.kut.farnama.ui.theme.FarnamaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        // Let the app background show through even with three-button navigation.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        val dependencies = AppDependencies(application)
        setContent {
            val home = viewModel {
                HomeViewModel(dependencies.appearance, dependencies.requests.pendingCount,
                    dependencies.messages.unreadCount)
            }
            val appearance by home.appearance.collectAsStateWithLifecycle()
            val dark = appearance.dark ?: isSystemInDarkTheme()
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            FarnamaTheme(darkTheme = dark, accent = appearance.accent, textPreferences = appearance.text) {
                CompositionLocalProvider(LocalPosterLoader provides dependencies.posters::load) {
                    FarnamaNavHost(dependencies, home)
                }
            }
        }
    }
}
