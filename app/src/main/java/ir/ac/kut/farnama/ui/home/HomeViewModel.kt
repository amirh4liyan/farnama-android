package ir.ac.kut.farnama.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.ac.kut.farnama.domain.AppearanceSettings
import ir.ac.kut.farnama.domain.AppearanceStore
import ir.ac.kut.farnama.ui.theme.Accent
import ir.ac.kut.farnama.ui.theme.AppFont
import ir.ac.kut.farnama.ui.theme.TextPreferences
import kotlinx.coroutines.flow.*

internal data class Appearance(
    val dark: Boolean? = null,
    val accent: Accent = Accent.Mint,
    val text: TextPreferences = TextPreferences()
)

private fun AppearanceSettings.toAppearance() = Appearance(
    dark = dark,
    accent = Accent.entries.find { it.name == accentName } ?: Accent.Mint,
    text = TextPreferences(
        font = AppFont.entries.find { it.name == fontName } ?: TextPreferences().font,
        percent = textPercent.takeIf { it in TextPreferences.sizes } ?: 100
    )
)

internal data class HomeBadges(val pending: Int = 0, val unread: Int = 0)

internal class HomeViewModel(
    private val preferences: AppearanceStore,
    pending: Flow<Int>,
    unread: Flow<Int>
) : ViewModel() {
    private val current = MutableStateFlow(preferences.read().toAppearance())
    val appearance = current.asStateFlow()
    val badges = combine(pending.catch { emit(0) }, unread.catch { emit(0) }, ::HomeBadges)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeBadges())

    fun setDark(enabled: Boolean) = save(current.value.copy(dark = enabled))
    fun setAccent(accent: Accent) = save(current.value.copy(accent = accent))
    fun setText(text: TextPreferences) = save(current.value.copy(text = text))

    private fun save(value: Appearance) {
        preferences.save(AppearanceSettings(value.dark, value.accent.name, value.text.font.name, value.text.percent))
        current.value = value
    }
}
