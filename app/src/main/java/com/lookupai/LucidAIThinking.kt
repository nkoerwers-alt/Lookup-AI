package com.lookupai

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LucidAIThinking(
    modifier: Modifier = Modifier,
    cubeSize: Dp = 26.dp,
    name: String = "Fenn",
    message: String = " is thinking…"
) {
    val transition = rememberInfiniteTransition(label = "lucid_thinking")
    val trace by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "logo_trace")
    val dot1 by transition.animateFloat(.25f, 1f, infiniteRepeatable(tween(720, delayMillis = 0), RepeatMode.Reverse), label = "dot_one")
    val dot2 by transition.animateFloat(.25f, 1f, infiniteRepeatable(tween(720, delayMillis = 170), RepeatMode.Reverse), label = "dot_two")
    val dot3 by transition.animateFloat(.25f, 1f, infiniteRepeatable(tween(720, delayMillis = 340), RepeatMode.Reverse), label = "dot_three")

    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Canvas(Modifier.size(cubeSize)) {
            val w = size.width
            val h = size.height
            val loop = Path().apply {
                moveTo(w * .57f, h * .12f)
                cubicTo(w * .39f, h * .12f, w * .34f, h * .24f, w * .34f, h * .40f)
                lineTo(w * .34f, h * .88f)
                moveTo(w * .20f, h * .47f)
                lineTo(w * .72f, h * .47f)
            }
            val stroke = w * .155f
            drawPath(loop, Color(0xFF572B18), style = Stroke(stroke * 1.28f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(loop, Brush.linearGradient(listOf(Color(0xFFFFC08F), Color(0xFFFF873D), Color(0xFFE85F22))), style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(Color(0xFFFF7A2F), radius = w * .075f, center = Offset(w * .72f, h * .20f))
            // A single short dash moves around the loop; the long gap prevents a second trace overlapping it.
            drawPath(loop, Color(0xFFFFE0C8).copy(alpha = .92f), style = Stroke(
                width = stroke * .20f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * .38f, w * 4.2f), phase = trace * w * 4.58f)
            ))
        }
        Text("Fenn", color = Color(0xFFF3EFEA), fontSize = (cubeSize.value * .43f).sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.45.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(dot1, dot2, dot3).forEach { alpha ->
                Canvas(Modifier.size(4.dp)) { drawCircle(Color(0xFFFF9A57).copy(alpha = alpha), size.minDimension / 2f) }
            }
        }
    }
}
