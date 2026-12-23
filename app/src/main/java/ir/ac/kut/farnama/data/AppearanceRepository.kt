package ir.ac.kut.farnama.data

import android.content.SharedPreferences
import ir.ac.kut.farnama.domain.AppearanceSettings
import ir.ac.kut.farnama.domain.AppearanceStore

internal class AppearanceRepository(private val preferences: SharedPreferences) : AppearanceStore {
    override fun read() = AppearanceSettings(
        dark = if (preferences.contains("dark")) preferences.getBoolean("dark", false) else null,
        accentName = preferences.getString("accent", null),
        fontName = preferences.getString("font", null),
        textPercent = preferences.getInt("textPercent", 100)
    )

    override fun save(settings: AppearanceSettings) {
        val edit = preferences.edit()
        if (settings.dark == null) edit.remove("dark") else edit.putBoolean("dark", settings.dark)
        edit.putString("accent", settings.accentName)
            .putString("font", settings.fontName)
            .putInt("textPercent", settings.textPercent)
            .apply()
    }
}
