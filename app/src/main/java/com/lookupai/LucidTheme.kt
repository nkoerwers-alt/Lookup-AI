package com.lookupai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight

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

/** Fenn's official app mark: black lowercase f and orange dot on an off-white rounded square. */
@Composable
fun LucidLogo(logoSize: Dp, fontSize: TextUnit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(logoSize)
            .clip(RoundedCornerShape(logoSize * 0.24f))
            .background(LucidColors.Ink),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "f",
            color = LucidColors.Background,
            fontSize = fontSize,
            fontWeight = FontWeight.Black,
            lineHeight = fontSize,
            modifier = Modifier.offset(y = -(logoSize * 0.035f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = -(logoSize * 0.20f), y = -(logoSize * 0.19f))
                .size(logoSize * 0.15f)
                .clip(RoundedCornerShape(50))
                .background(LucidColors.Ember)
        )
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
