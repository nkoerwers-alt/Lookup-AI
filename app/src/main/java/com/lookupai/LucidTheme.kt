package com.lookupai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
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
    val Surface = Color(0xFF0D1117)
    val SurfaceHigh = Color(0xFF17212D)
    val Border = Color(0xFF253140)
    val Ink = Color(0xFFF0F4FA)
    val Muted = Color(0xFF91A0B2)
    val Ember = Color(0xFF536D8D)
    val Amber = Color(0xFF536D8D)
    val OnAccent = Color(0xFFFFFFFF)
    val Danger = Color(0xFFE17D82)
    val Highlight = Color(0xFFA8BED9)
    val Subtle = Color(0xFF687B91)
    val SurfaceElevated = Color(0xFF111923)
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

/** LUCID's continuous impossible-loop mark. Its silhouette stays deliberately unchanged. */
@Composable
fun LucidLogo(logoSize: Dp, fontSize: TextUnit, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(logoSize)) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val loop = Path().apply {
            moveTo(w * .51f, h * .09f)
            cubicTo(w * .73f, h * .09f, w * .90f, h * .25f, w * .90f, h * .45f)
            cubicTo(w * .90f, h * .61f, w * .77f, h * .72f, w * .62f, h * .80f)
            lineTo(w * .40f, h * .92f)
            cubicTo(w * .22f, h * 1.01f, w * .08f, h * .87f, w * .08f, h * .69f)
            cubicTo(w * .08f, h * .55f, w * .18f, h * .47f, w * .32f, h * .39f)
            lineTo(w * .64f, h * .20f)
            cubicTo(w * .72f, h * .15f, w * .72f, h * .10f, w * .64f, h * .08f)
        }
        val stroke = w * .155f
        drawPath(loop, Color(0xFF17283D).copy(alpha = .8f), style = Stroke(stroke * 1.55f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(loop, Brush.linearGradient(listOf(Color(0xFFE0EAF6), Color(0xFF9FB5D0), Color(0xFF587392))), style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val crossing = Path().apply { moveTo(w * .32f, h * .39f); lineTo(w * .64f, h * .20f) }
        drawPath(crossing, Color(0xFFDCE7F4), style = Stroke(stroke * .94f, cap = StrokeCap.Round))
        drawLine(Color.White.copy(alpha = .36f), Offset(w * .34f, h * .375f), Offset(w * .62f, h * .205f), strokeWidth = stroke * .10f, cap = StrokeCap.Round)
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
