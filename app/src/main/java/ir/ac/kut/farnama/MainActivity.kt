package ir.ac.kut.farnama

import android.graphics.Color
import ir.ac.kut.farnama.ui.theme.AppFont
import ir.ac.kut.farnama.ui.theme.TextPreferences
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
import ir.ac.kut.farnama.ui.theme.FarnamaTheme
import ir.ac.kut.farnama.ui.theme.Accent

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
        val preferences = getSharedPreferences("appearance", MODE_PRIVATE)
        setContent {
            var themeOverride by remember {
                mutableStateOf(if (preferences.contains("dark")) preferences.getBoolean("dark", false) else null)
            }
            var accent by remember {
                val saved = preferences.getString("accent", null)
                mutableStateOf(Accent.entries.find { it.name == saved } ?: Accent.Mint)
            }
            var textPreferences by remember {
                val fontName = preferences.getString("font", null)
                val size = preferences.getInt("textPercent", 100)
                mutableStateOf(TextPreferences(
                    font = AppFont.entries.find { it.name == fontName } ?: TextPreferences().font,
                    percent = size.takeIf { it in TextPreferences.sizes } ?: 100
                ))
            }
            val dark = themeOverride ?: isSystemInDarkTheme()
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            FarnamaTheme(darkTheme = dark, accent = accent, textPreferences = textPreferences) {
                val model = viewModel<RequestsViewModel>()
                val messages = viewModel<MessagesViewModel>()
                HomeScreen(
                    onTextChange = { selected ->
                        textPreferences = selected
                        preferences.edit().putString("font", selected.font.name)
                            .putInt("textPercent", selected.percent).apply()
                    },
                    onAccentChange = { selected ->
                        accent = selected
                        preferences.edit().putString("accent", selected.name).apply()
                    },
                    onThemeChange = { enabled ->
                        themeOverride = enabled
                        preferences.edit().putBoolean("dark", enabled).apply()
                    },
                    pendingCount = model.pendingCount.collectAsStateWithLifecycle(0).value,
                    unreadCount = messages.unreadCount.collectAsStateWithLifecycle(0).value
                )
            }
        }
    }
}
