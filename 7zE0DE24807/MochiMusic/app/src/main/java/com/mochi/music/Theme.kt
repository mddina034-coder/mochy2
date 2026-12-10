package com.mochi.music

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Modos de apariencia. AMOLED = negro puro (#000) para pantallas OLED. */
object ThemeMode {
    const val AMOLED = 0
    const val DARK = 1
    const val LIGHT = 2
}

/** Todos los colores de la app salen de aquí. Se generan a partir de UN color de acento. */
data class MochiPalette(
    val bg: Color,
    val bgEnd: Color,
    val card: Color,
    val card2: Color,
    val text: Color,
    val textSoft: Color,
    val accent: Color,
    val accentSoft: Color,
    val peach: Color,
    val mint: Color,
    val sky: Color,
    val lavender: Color,
    val dark: Boolean,
    val amoled: Boolean
)

fun buildPalette(accentArgb: Int, mode: Int): MochiPalette {
    val accent = Color(accentArgb)
    fun tone(h: Float, s: Float, v: Float) =
        Color(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)))

    return when (mode) {
        ThemeMode.LIGHT -> MochiPalette(
            bg = Color.White, bgEnd = Color.White,
            card = Color(0xFFF2F2F7), card2 = Color(0xFFE5E5EA),
            text = Color(0xFF000000), textSoft = Color(0xFF8E8E93),
            accent = accent, accentSoft = accent.copy(alpha = 0.16f),
            peach = tone(30f, 0.30f, 1f), mint = tone(150f, 0.30f, 0.95f),
            sky = tone(210f, 0.30f, 1f), lavender = tone(270f, 0.30f, 1f),
            dark = false, amoled = false
        )
        ThemeMode.DARK -> MochiPalette(
            bg = Color(0xFF0F0F10), bgEnd = Color(0xFF0F0F10),
            card = Color(0xFF1C1C1E), card2 = Color(0xFF2C2C2E),
            text = Color(0xFFFFFFFF), textSoft = Color(0xFF98989F),
            accent = accent, accentSoft = accent.copy(alpha = 0.22f),
            peach = tone(30f, 0.45f, 0.80f), mint = tone(150f, 0.45f, 0.75f),
            sky = tone(210f, 0.45f, 0.85f), lavender = tone(270f, 0.45f, 0.85f),
            dark = true, amoled = false
        )
        else -> MochiPalette(
            bg = Color(0xFF000000), bgEnd = Color(0xFF000000),
            card = Color(0xFF1C1C1E), card2 = Color(0xFF2C2C2E),
            text = Color(0xFFFFFFFF), textSoft = Color(0xFF98989F),
            accent = accent, accentSoft = accent.copy(alpha = 0.22f),
            peach = tone(30f, 0.45f, 0.80f), mint = tone(150f, 0.45f, 0.75f),
            sky = tone(210f, 0.45f, 0.85f), lavender = tone(270f, 0.45f, 0.85f),
            dark = true, amoled = true
        )
    }
}

val LocalPalette = staticCompositionLocalOf { buildPalette(AppSettings.DEFAULT_ACCENT, ThemeMode.AMOLED) }

// Mismos nombres de siempre (los módulos los usan), pero ahora siguen la paleta elegida.
val Cream: Color @Composable get() = LocalPalette.current.bg
val BgEnd: Color @Composable get() = LocalPalette.current.bgEnd
val CardColor: Color @Composable get() = LocalPalette.current.card
val Surface2: Color @Composable get() = LocalPalette.current.card2
val Cocoa: Color @Composable get() = LocalPalette.current.text
val CocoaSoft: Color @Composable get() = LocalPalette.current.textSoft
val PinkDeep: Color @Composable get() = LocalPalette.current.accent
val Pink: Color @Composable get() = LocalPalette.current.accentSoft
val Peach: Color @Composable get() = LocalPalette.current.peach
val Mint: Color @Composable get() = LocalPalette.current.mint
val Sky: Color @Composable get() = LocalPalette.current.sky
val Lavender: Color @Composable get() = LocalPalette.current.lavender
val Pastels: List<Color>
    @Composable get() = LocalPalette.current.let {
        listOf(it.accentSoft, it.mint, it.lavender, it.peach, it.sky)
    }

@Composable
fun MochiTheme(content: @Composable () -> Unit) {
    val mode = AppSettings.mode
    val accent = AppSettings.accent
    val palette = remember(accent, mode) { buildPalette(accent, mode) }
    val dark = palette.dark

    val activity = LocalContext.current as? ComponentActivity
    SideEffect {
        val t = android.graphics.Color.TRANSPARENT
        val style = if (dark) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t)
        activity?.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    val scheme = if (dark) darkColorScheme(
        primary = palette.accent, onPrimary = Color.White,
        background = palette.bg, onBackground = palette.text,
        surface = palette.card, onSurface = palette.text,
        surfaceVariant = palette.card, onSurfaceVariant = palette.textSoft
    ) else lightColorScheme(
        primary = palette.accent, onPrimary = Color.White,
        background = palette.bg, onBackground = palette.text,
        surface = palette.card, onSurface = palette.text,
        surfaceVariant = palette.card, onSurfaceVariant = palette.textSoft
    )

    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            // Esquinas pequeñas y sobrias (estilo Apple Music), nada de formas "blandas".
            shapes = Shapes(
                small = RoundedCornerShape(8.dp),
                medium = RoundedCornerShape(12.dp),
                large = RoundedCornerShape(16.dp)
            ),
            content = content
        )
    }
}
