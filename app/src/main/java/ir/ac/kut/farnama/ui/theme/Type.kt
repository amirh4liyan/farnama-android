package ir.ac.kut.farnama.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import ir.ac.kut.farnama.R

enum class AppFont(val label: String, val family: FontFamily) {
    IranSans("ایران سنس", FontFamily(
        Font(R.font.iransans_regular),
        Font(R.font.iransans_medium, FontWeight.Medium),
        Font(R.font.iransans_bold, FontWeight.Bold)
    )),
    Vazirmatn("وزیرمتن", FontFamily(
        Font(R.font.vazirmatn_regular),
        Font(R.font.vazirmatn_medium, FontWeight.Medium),
        Font(R.font.vazirmatn_bold, FontWeight.Bold)
    )),
    Nazanin("بی نازنین", FontFamily(Font(R.font.b_nazanin))),
    DastNevis("دست‌نویس", FontFamily(Font(R.font.dast_nevis)))
}

data class TextPreferences(val font: AppFont = AppFont.IranSans, val percent: Int = 100) {
    companion object {
        val sizes = 80..140 step 10
    }
}

internal val LocalTextPreferences = staticCompositionLocalOf { TextPreferences() }

internal fun appTypography(family: FontFamily) = with(Typography()) {
    copy(
        displayLarge = displayLarge.copy(fontFamily = family),
        displayMedium = displayMedium.copy(fontFamily = family),
        displaySmall = displaySmall.copy(fontFamily = family),
        headlineLarge = headlineLarge.copy(fontFamily = family),
        headlineMedium = headlineMedium.copy(fontFamily = family),
        headlineSmall = headlineSmall.copy(fontFamily = family),
        titleLarge = titleLarge.copy(fontFamily = family),
        titleMedium = titleMedium.copy(fontFamily = family),
        titleSmall = titleSmall.copy(fontFamily = family),
        bodyLarge = bodyLarge.copy(fontFamily = family),
        bodyMedium = bodyMedium.copy(fontFamily = family),
        bodySmall = bodySmall.copy(fontFamily = family),
        labelLarge = labelLarge.copy(fontFamily = family),
        labelMedium = labelMedium.copy(fontFamily = family),
        labelSmall = labelSmall.copy(fontFamily = family)
    )
}
