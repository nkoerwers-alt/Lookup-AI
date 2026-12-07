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
    name: String = "LUCID",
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
            drawPath(loop, Color(0xFF263B56), style = Stroke(stroke * 1.28f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(loop, Brush.linearGradient(listOf(Color(0xFFC5D7EC), Color(0xFF819FC3), Color(0xFF405D82))), style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            val crossing = Path().apply { moveTo(w * .32f, h * .39f); lineTo(w * .64f, h * .20f) }
            drawPath(crossing, Color(0xFFD0DDED), style = Stroke(stroke * .94f, cap = StrokeCap.Round))
            // A single short dash moves around the loop; the long gap prevents a second trace overlapping it.
            drawPath(loop, Color(0xFFE1ECFA).copy(alpha = .92f), style = Stroke(
                width = stroke * .20f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * .38f, w * 4.2f), phase = trace * w * 4.58f)
            ))
        }
        Text("LUCID", color = Color(0xFFE8EDF5), fontSize = (cubeSize.value * .43f).sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.45.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(dot1, dot2, dot3).forEach { alpha ->
                Canvas(Modifier.size(4.dp)) { drawCircle(Color(0xFF91B1D9).copy(alpha = alpha), size.minDimension / 2f) }
            }
        }
    }
}
