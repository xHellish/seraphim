package app.seraphimvision.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import app.seraphimvision.R

/** Paleta AXM, la misma que usa la web (src/css/axm.css). */
object Axm {
    val BgTop = Color(0xFF000308)
    val BgBottom = Color(0xFF03050F)
    val Face = Color(0xFF0F0A1A)
    val Dots = Color(0xFF241A3B)
    val Trace = Color(0xFF0099D9)
    val Pad = Color(0xFFFF8026)
    val Cyan = Color(0xFF5ED4F0)
    val CyanBorder = Color(0xFF00D9FF)
    val Violet = Color(0xFF9E73F2)
    val Gold = Color(0xFFFFC74C)
    val GoldButton = Color(0xFFFFCC59)
    val Pink = Color(0xFFF07AD9)
    val Red = Color(0xFFFF5966)
    val Green = Color(0xFF73FF8C)
    val TermWarn = Color(0xFFFF9E33)
    val LogoTop = Color(0xFFB2FFFF)
    val Text = Color(0xFFE9E6FF)
    val TextMuted = Color(0xFF8F88AD)
}

/** Color de acento por fuente, como en las tarjetas de la web. */
fun sourceAccent(source: String): Color = when (source) {
    "archive" -> Axm.Gold
    "arxiv" -> Axm.Pink
    else -> Axm.Cyan
}

val BitPap = FontFamily(Font(R.font.bitpap))

private fun style(size: Int, line: Int = size + 6) = TextStyle(fontFamily = BitPap, fontSize = size.sp, lineHeight = line.sp)

private val PixelTypography = Typography(
    displaySmall = style(30, 36),
    headlineSmall = style(22, 28),
    titleLarge = style(20, 26),
    titleMedium = style(16, 22),
    titleSmall = style(14, 20),
    bodyLarge = style(16, 22),
    bodyMedium = style(14, 20),
    bodySmall = style(12, 17),
    labelLarge = style(14, 18),
    labelMedium = style(12, 16),
    labelSmall = style(11, 14),
)

private val AxmColors = darkColorScheme(
    primary = Axm.CyanBorder,
    onPrimary = Axm.BgTop,
    secondary = Axm.Violet,
    onSecondary = Axm.BgTop,
    tertiary = Axm.GoldButton,
    background = Axm.BgTop,
    onBackground = Axm.Text,
    surface = Axm.Face,
    onSurface = Axm.Text,
    surfaceVariant = Axm.Face,
    onSurfaceVariant = Axm.TextMuted,
    surfaceContainer = Axm.Face,
    surfaceContainerHigh = Axm.Face,
    error = Axm.Red,
    outline = Axm.Violet,
)

@Composable
fun SeraphimTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AxmColors, typography = PixelTypography, content = content)
}
