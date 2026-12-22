package ir.ac.kut.farnama.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

enum class Accent(val label: String, val swatch: Color) {
    Mint("نعنایی", Color(0xFFC4EEE6)),
    Blue("آبی", Color(0xFF3584E4)),
    Teal("فیروزه‌ای", Color(0xFF2190A4)),
    Green("سبز", Color(0xFF3A944A)),
    Gold("طلایی", Color(0xFFC88800)),
    Orange("نارنجی", Color(0xFFED5B00)),
    Red("قرمز", Color(0xFFE62D42)),
    Pink("صورتی", Color(0xFFD56199)),
    Purple("بنفش", Color(0xFF9141AC)),
    Slate("خاکستری", Color(0xFF6F8396));

    // Keep pale fills light. Shade midtones only as far as white lettering needs.
    private val pale = swatch.luminance() >= 0.6f
    val color = if (pale) swatch else swatch.readableOn(Color.Black, listOf(Color.White), 4.7f)
    val foreground = if (pale) Color(0xFF124B43).readableOn(Color.Black, listOf(color), 7f)
        else Color.White
}

private fun contrastRatio(first: Color, second: Color): Float {
    val a = first.luminance()
    val b = second.luminance()
    return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
}

private fun readableForeground(background: Color): Color {
    // Prefer softer gray on pale backgrounds when contrast is still high.
    val gray = Color(0xFF333333)
    return when {
        contrastRatio(gray, background) >= 7f -> gray
        contrastRatio(background, Color.Black) >= contrastRatio(background, Color.White) -> Color.Black
        else -> Color.White
    }
}

internal val LocalAccent = staticCompositionLocalOf { Accent.Mint }

val FarnamaAccent: Color
    @Composable get() = LocalAccent.current.color

val OnFarnamaAccent: Color
    @Composable get() = LocalAccent.current.foreground

val FarnamaYellow = Color(0xFFFFEDB1)
val OnFarnamaYellow = Color(0xFF523D00)

// Blend toward the target ink until the contrast holds on every background.
private fun Color.readableOn(ink: Color, backgrounds: List<Color>, minimum: Float): Color {
    for (step in 0..100) {
        val candidate = ink.copy(alpha = step / 100f).compositeOver(this)
        if (backgrounds.all { contrastRatio(candidate, it) >= minimum }) return candidate
    }
    return ink
}

internal fun ColorScheme.withAccent(accent: Accent, dark: Boolean): ColorScheme {
    val ink = if (dark) Color.White else Color.Black
    val swatch = accent.swatch
    fun tint(amount: Float) = swatch.copy(alpha = amount).compositeOver(surface)
    val toolbar = tint(if (dark) 0.24f else 0.32f)
    val panel = tint(if (dark) 0.13f else 0.16f)
    val surfaces = listOf(background, surface, surfaceContainerHighest, panel)
    val action = swatch.readableOn(ink, surfaces + toolbar, 4.6f)
    val body = swatch.copy(alpha = 0.12f).compositeOver(onSurface)
        .readableOn(ink, surfaces, 7f)
    val secondaryText = swatch.copy(alpha = 0.25f).compositeOver(onSurfaceVariant)
        .readableOn(ink, surfaces, 4.6f)
    val title = swatch.readableOn(ink, listOf(toolbar), 7f)
    return copy(
        primary = action, onPrimary = readableForeground(action),
        primaryContainer = toolbar, onPrimaryContainer = title,
        secondary = action, onSecondary = readableForeground(action),
        secondaryContainer = panel, onSecondaryContainer = body,
        onBackground = body, onSurface = body, onSurfaceVariant = secondaryText,
        surfaceTint = action
    )
}
