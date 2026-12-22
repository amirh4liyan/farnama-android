package ir.ac.kut.farnama

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import ir.ac.kut.farnama.ui.theme.Accent
import ir.ac.kut.farnama.ui.theme.withAccent
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentContrastTest {
    @Test
    fun textRemainsReadableAcrossAccentsAndThemes() {
        for (dark in listOf(false, true)) {
            val base = if (dark) darkColorScheme() else lightColorScheme()
            for (accent in Accent.entries) {
                fun checkText(text: Color, fill: Color, minimum: Float = 4.5f) {
                    val a = text.luminance()
                    val b = fill.luminance()
                    val ratio = (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
                    assertTrue("$accent dark=$dark $text on $fill contrast=$ratio", ratio >= minimum)
                }
                checkText(accent.foreground, accent.color)
                with(base.withAccent(accent, dark)) {
                    checkText(onPrimary, primary)
                    checkText(onPrimaryContainer, primaryContainer, 7f)
                    checkText(primary, primaryContainer)
                    checkText(onSecondaryContainer, secondaryContainer)
                    for (fill in listOf(surface, surfaceContainerHighest, background, secondaryContainer)) {
                        checkText(onSurface, fill, 7f)
                        checkText(onSurfaceVariant, fill)
                        checkText(primary, fill)
                    }
                }
            }
        }
    }
}
