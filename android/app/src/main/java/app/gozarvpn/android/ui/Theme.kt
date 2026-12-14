package app.gozarvpn.android.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Amber = Color(0xFFF59E0B)
val Good = Color(0xFF34D399)
val Warn = Color(0xFFFBBF24)
val Bad = Color(0xFFF87171)

/**
 * One look of the app. [id] is what Settings.uiTheme stores.
 * classic = the look up to 0.15.11; halo, glass and route are the new themes.
 */
data class Palette(
    val id: String,
    val name: String,
    val bg: Color,
    val card: Color,
    val cardBorder: Color,
    val cardBorder2: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val accent2: Color,
    val nav: Color,
    val field: Color,
)

val ClassicPalette = Palette(
    "classic", "کلاسیک", bg = Color(0xFF090B11), card = Color(0xC7141822), cardBorder = Color(0x33FFFFFF), cardBorder2 = Color(0x0DFFFFFF),
    text = Color(0xFFE8EAEE), muted = Color(0xFF8B93A1), accent = Color(0xFFFF8A3D), accent2 = Color(0xFFF2557A),
    nav = Color(0xF20E1118), field = Color(0xFF1C202B),
)
val HaloPalette = Palette(
    "halo", "هاله‌ی تیره", bg = Color(0xFF0B0F17), card = Color(0xFF121A26), cardBorder = Color(0xFF1F2A3A), cardBorder2 = Color(0xFF1A2433),
    text = Color(0xFFE8EEF7), muted = Color(0xFF9AA7B8), accent = Color(0xFF38AAFF), accent2 = Color(0xFF6A7DFF),
    nav = Color(0xF20D131D), field = Color(0xFF182233),
)
// dark frosted cards: the colour blobs show through softly, and white text keeps its contrast
val GlassPalette = Palette(
    "glass", "شیشه‌ی مایع", bg = Color(0xFF161A33), card = Color(0x9E161A36), cardBorder = Color(0x66FFFFFF), cardBorder2 = Color(0x1FFFFFFF),
    text = Color(0xFFFFFFFF), muted = Color(0xFFC9CEE6), accent = Color(0xFF8C9BFF), accent2 = Color(0xFFFF7DBA),
    nav = Color(0xCC161A36), field = Color(0x66262B4F),
)
val RoutePalette = Palette(
    "route", "نقشه و مسیر", bg = Color(0xFF0A1614), card = Color(0xEB142623), cardBorder = Color(0xFF23443E), cardBorder2 = Color(0xFF1B332F),
    text = Color(0xFFEAF5F2), muted = Color(0xFF9FB8B2), accent = Color(0xFF7EE0C3), accent2 = Color(0xFF39D0C4),
    nav = Color(0xF20D1C19), field = Color(0xFF1B332F),
)
val PALETTES = listOf(HaloPalette, GlassPalette, RoutePalette, ClassicPalette)
fun paletteOf(id: String): Palette = PALETTES.firstOrNull { it.id == id } ?: ClassicPalette

val LocalPalette = staticCompositionLocalOf { ClassicPalette }

// The names every screen already uses; they now follow the chosen theme.
val Orange: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.accent
val Rose: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.accent2
val Muted: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.muted
val Ink: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.bg

/** Each engine has its own colour pair, used by the connect button and the engine picker. */
fun engineColors(engine: String): Pair<Color, Color> = when (engine) {
    "aether" -> Color(0xFFFF8A3D) to Color(0xFFF2557A)
    "singbox" -> Color(0xFF38BDF8) to Color(0xFF6366F1)
    "mihomo" -> Color(0xFFA78BFA) to Color(0xFFEC4899)
    "tor" -> Color(0xFF8B5CF6) to Color(0xFF6D28D9)
    "psiphon" -> Color(0xFF2DD4BF) to Color(0xFF0EA5E9)
    else -> Color(0xFFFF8A3D) to Color(0xFFF2557A)
}

private fun schemeOf(p: Palette) = darkColorScheme(
    primary = p.accent,
    onPrimary = Color(0xFF0B0D14),
    secondary = p.accent2,
    background = p.bg,
    // dialogs, menus and sheets use surface: keep it opaque
    surface = p.card.copy(alpha = 1f).let { if (p.id == "glass") Color(0xFF20254A) else it },
    onBackground = p.text,
    onSurface = p.text,
    onSurfaceVariant = p.muted,
    surfaceVariant = p.field,
    surfaceContainer = if (p.id == "glass") Color(0xFF1C2044) else p.bg,
    surfaceContainerHigh = if (p.id == "glass") Color(0xFF242A52) else p.field,
    surfaceContainerHighest = if (p.id == "glass") Color(0xFF2A3060) else p.field,
    secondaryContainer = p.accent.copy(alpha = 0.18f),
    onSecondaryContainer = p.text,
    outline = p.cardBorder,
    error = Bad,
)

@Composable
fun GozarTheme(themeId: String = "classic", content: @Composable () -> Unit) {
    // The app is dark-only on purpose, like the desktop version; every theme is a dark one.
    val p = paletteOf(themeId)
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = schemeOf(p), content = content)
    }
}

/** The backdrop behind every screen, drawn by the chosen theme. */
@Composable
fun Backdrop(accent: Color, content: @Composable BoxScope.() -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxSize().background(p.bg)) {
        when (p.id) {
            "halo" -> Box(Modifier.fillMaxSize().drawBehind {
                drawCircle(Brush.radialGradient(listOf(p.accent.copy(alpha = 0.20f), Color.Transparent), Offset(size.width * 0.5f, size.height * 0.22f), size.width * 0.85f))
                drawCircle(Brush.radialGradient(listOf(p.accent2.copy(alpha = 0.10f), Color.Transparent), Offset(size.width * 0.1f, size.height * 0.9f), size.width * 0.8f))
            })
            "glass" -> {
                // Android 12+: a real blur over solid blobs; older phones get soft gradients instead
                val real = Build.VERSION.SDK_INT >= 31
                Box(Modifier.fillMaxSize().then(if (real) Modifier.blur(70.dp) else Modifier).drawBehind {
                    val blobs = listOf(
                        Triple(Color(0xFF6A7DFF), Offset(size.width * 0.85f, size.height * 0.08f), size.width * 0.55f),
                        Triple(Color(0xFFFF6FB1), Offset(size.width * 0.05f, size.height * 0.62f), size.width * 0.5f),
                        Triple(Color(0xFF39D0C4), Offset(size.width * 0.95f, size.height * 0.95f), size.width * 0.42f),
                    )
                    for ((c, at, r) in blobs) {
                        if (real) drawCircle(c.copy(alpha = 0.55f), r, at)
                        else drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.5f), Color.Transparent), at, r * 1.4f), r * 1.4f, at)
                    }
                })
            }
            "route" -> Box(Modifier.fillMaxSize().drawBehind {
                val step = 14.dp.toPx(); val dot = Color(0xFF16302B)
                var y = step / 2
                while (y < size.height) { var x = step / 2; while (x < size.width) { drawCircle(dot, 1.2.dp.toPx(), Offset(x, y)); x += step }; y += step }
                drawCircle(Brush.radialGradient(listOf(p.accent.copy(alpha = 0.10f), Color.Transparent), Offset(size.width * 0.5f, size.height * 0.15f), size.width * 0.8f))
            })
            else -> Box(Modifier.fillMaxSize().drawBehind {
                drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.20f), Color.Transparent), Offset(size.width * 0.85f, size.height * 0.08f), size.width * 0.9f))
                drawCircle(Brush.radialGradient(listOf(Color(0xFF6366F1).copy(alpha = 0.13f), Color.Transparent), Offset(size.width * 0.1f, size.height * 0.75f), size.width))
            })
        }
        content()
    }
}
