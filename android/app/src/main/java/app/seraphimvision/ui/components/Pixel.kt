package app.seraphimvision.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.seraphimvision.ui.theme.Axm

/**
 * Esquinas en escalón arriba a la izquierda y abajo a la derecha (tres peldaños),
 * igual que --step_outer / --step_inner de axm.css.
 */
class StepShape(private val step: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val s = with(density) { step.toPx() }
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, 3 * s)
            lineTo(s, 3 * s); lineTo(s, 2 * s); lineTo(2 * s, 2 * s); lineTo(2 * s, s); lineTo(3 * s, s); lineTo(3 * s, 0f)
            lineTo(w, 0f)
            lineTo(w, h - 3 * s)
            lineTo(w - s, h - 3 * s); lineTo(w - s, h - 2 * s); lineTo(w - 2 * s, h - 2 * s); lineTo(w - 2 * s, h - s)
            lineTo(w - 3 * s, h - s); lineTo(w - 3 * s, h)
            lineTo(0f, h)
            close()
        }
        return Outline.Generic(path)
    }
}

private val OuterShape = StepShape(3.dp)
private val InnerShape = StepShape(2.dp)

/** Marco pixel: borde de color de acento y cara oscura con puntos de placa. */
@Composable
fun PixelFrame(
    modifier: Modifier = Modifier,
    accent: Color = Axm.Violet,
    face: Color = Axm.Face,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val clickModifier = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    Box(
        modifier
            .background(accent, OuterShape)
            .then(clickModifier)
            .padding(3.dp)
    ) {
        Box(
            Modifier
                .matchParentSize()
                .background(face, InnerShape)
        ) { BoardDots(Modifier.fillMaxSize()) }
        Box(Modifier.padding(contentPadding), content = content)
    }
}

/** Puntos de 2 px cada 8 px (nunca damero), como --dots. */
@Composable
fun BoardDots(modifier: Modifier = Modifier, color: Color = Axm.Dots) {
    Canvas(modifier) {
        val gap = 8.dp.toPx()
        val dot = 2.dp.toPx()
        var y = 3.dp.toPx()
        while (y < size.height) {
            var x = 3.dp.toPx()
            while (x < size.width) {
                drawRect(color, Offset(x, y), Size(dot, dot))
                x += gap
            }
            y += gap
        }
    }
}

/** Fondo de pantalla: degradado oscuro con puntos. */
@Composable
fun ScreenBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Axm.BgTop, Axm.BgBottom)))
    ) {
        BoardDots(Modifier.fillMaxSize(), color = Color(0xFF0C0A1C))
        content()
    }
}

/** Botón pixel: relleno (acción principal) o con marco. */
@Composable
fun PixelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = Axm.GoldButton,
    filled: Boolean = true,
    enabled: Boolean = true,
) {
    val face = if (filled) accent else Axm.Face
    val textColor = if (filled) Axm.BgTop else accent
    val alpha = if (enabled) 1f else 0.4f
    PixelFrame(
        modifier = modifier,
        accent = accent.copy(alpha = alpha),
        face = face.copy(alpha = if (filled) alpha else 1f),
        onClick = if (enabled) onClick else null,
        contentPadding = 10.dp,
    ) {
        Row(
            Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) Icon(icon, contentDescription = null, tint = textColor.copy(alpha = alpha), modifier = Modifier.size(18.dp))
            Text(text.uppercase(), color = textColor.copy(alpha = alpha), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Pestaña de tipo de texto o filtro. */
@Composable
fun PixelChip(text: String, selected: Boolean, onClick: () -> Unit, accent: Color = Axm.CyanBorder) {
    PixelFrame(
        accent = if (selected) accent else Axm.Dots,
        face = if (selected) accent.copy(alpha = 0.18f) else Axm.Face,
        onClick = onClick,
        contentPadding = 8.dp,
    ) {
        Text(text, color = if (selected) accent else Axm.TextMuted, style = MaterialTheme.typography.labelMedium)
    }
}

/** Etiqueta pequeña de fuente (Web, Internet Archive, arXiv). */
@Composable
fun SourceTag(text: String, accent: Color) {
    Box(
        Modifier
            .background(accent.copy(alpha = 0.16f), InnerShape)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, color = accent, style = MaterialTheme.typography.labelSmall)
    }
}
