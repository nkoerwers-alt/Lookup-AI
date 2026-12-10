package com.lookupai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

object LucidColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF171513)
    val SurfaceHigh = Color(0xFF29211B)
    val Border = Color(0xFF352A23)
    val Ink = Color(0xFFF3EFEA)
    val Muted = Color(0xFFA69A8E)
    val Ember = Color(0xFFFF7A2F)
    val Amber = Color(0xFFFF7A2F)
    val OnAccent = Color(0xFF17100B)
    val Danger = Color(0xFFE57373)
    val Highlight = Color(0xFFFF9A57)
    val Subtle = Color(0xFF8C7768)
    val SurfaceElevated = Color(0xFF100D0B)
}

/** Fenn's lowercase f mark with its orange dot, drawn on a transparent canvas. */
@Composable
fun LucidLogo(logoSize: Dp, fontSize: TextUnit, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(logoSize)) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val mark = Path().apply {
            moveTo(w * .57f, h * .12f)
            cubicTo(w * .39f, h * .12f, w * .34f, h * .24f, w * .34f, h * .40f)
            lineTo(w * .34f, h * .88f)
            moveTo(w * .20f, h * .47f)
            lineTo(w * .72f, h * .47f)
        }
        drawPath(mark, Color(0xFFF3EFEA), style = Stroke(w * .13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(Color(0xFFFF7A2F), radius = w * .075f, center = Offset(w * .72f, h * .20f))
    }
}

@Composable
fun MicIcon(color: Color, iconSize: Dp = 24.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val stroke = w * .085f
        drawRoundRect(color, Offset(w * .36f, h * .08f), Size(w * .28f, h * .50f), CornerRadius(w * .14f, w * .14f))
        drawArc(color, 0f, 180f, false, Offset(w * .22f, h * .30f), Size(w * .56f, h * .46f), style = Stroke(stroke, cap = StrokeCap.Round))
        drawLine(color, Offset(w * .50f, h * .76f), Offset(w * .50f, h * .92f), stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(w * .36f, h * .92f), Offset(w * .64f, h * .92f), stroke, cap = StrokeCap.Round)
    }
}

@Composable
fun LucidMaterialTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = LucidColors.Highlight,
        onPrimary = LucidColors.Background,
        secondary = LucidColors.Ember,
        onSecondary = LucidColors.Ink,
        background = LucidColors.Background,
        onBackground = LucidColors.Ink,
        surface = LucidColors.Surface,
        onSurface = LucidColors.Ink,
        surfaceVariant = LucidColors.SurfaceHigh,
        onSurfaceVariant = LucidColors.Muted,
        outline = LucidColors.Border,
        error = LucidColors.Danger
    )
    MaterialTheme(colorScheme = scheme, content = content)
}
