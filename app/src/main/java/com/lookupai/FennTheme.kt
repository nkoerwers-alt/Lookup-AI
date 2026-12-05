package com.lookupai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit

/** Rift's shared visual system. */
object FennColors {
    val Background = Color(0xFF101010)
    val Surface = Color(0xFF151515)
    val SurfaceHigh = Color(0xFF202020)
    val Border = Color(0xFF292929)
    val Ink = Color(0xFFF4F4F4)
    val Muted = Color(0xFF929292)
    val Ember = Color(0xFFE88778)
    val Amber = Color(0xFFE88778)
    val OnAccent = Color(0xFF171111)
    val Danger = Color(0xFFE57373)
}

/** Abstract Rift symbol in its coral rounded-square container. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun FennLogo(logoSize: Dp, fontSize: TextUnit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(logoSize)
            .background(FennColors.Ember, RoundedCornerShape(logoSize * 0.30f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(logoSize * 0.68f)) {
            val w = size.width
            val h = size.height
            val stroke = w * 0.105f
            val left = Path().apply {
                moveTo(w * 0.25f, h * 0.25f)
                cubicTo(w * 0.46f, h * 0.18f, w * 0.65f, h * 0.37f, w * 0.52f, h * 0.53f)
                lineTo(w * 0.38f, h * 0.78f)
            }
            val right = Path().apply {
                moveTo(w * 0.75f, h * 0.25f)
                cubicTo(w * 0.60f, h * 0.32f, w * 0.48f, h * 0.45f, w * 0.50f, h * 0.58f)
                cubicTo(w * 0.51f, h * 0.69f, w * 0.63f, h * 0.77f, w * 0.73f, h * 0.80f)
            }
            drawPath(left, Color(0xFF171111), style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(right, Color(0xFF171111), style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun MicIcon(
    color: Color,
    iconSize: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.085f

        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.36f, h * 0.08f),
            size = Size(w * 0.28f, h * 0.50f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )

        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.22f, h * 0.30f),
            size = Size(w * 0.56f, h * 0.46f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        drawLine(
            color = color,
            start = Offset(w * 0.50f, h * 0.76f),
            end = Offset(w * 0.50f, h * 0.92f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )

        drawLine(
            color = color,
            start = Offset(w * 0.36f, h * 0.92f),
            end = Offset(w * 0.64f, h * 0.92f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}
