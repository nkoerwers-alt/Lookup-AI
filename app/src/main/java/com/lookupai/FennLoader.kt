package com.lookupai

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Fenn's loading mark: a small sphere made of dots that turns slowly.
 * The dots on the near side are brighter and larger than the far side,
 * so the sphere still looks round while it turns.
 */
@Composable
fun FennOrb(
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    color: Color = LocalFennPalette.current.accent
) {
    val transition = rememberInfiniteTransition(label = "fenn_orb")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing)
        ),
        label = "orb_turn"
    )

    Canvas(modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = this.size.minDimension * 0.40f
        val dotRadius = radius * 0.10f
        val rings = 7

        for (ring in 0 until rings) {
            val lat = (-72.0 + ring * (144.0 / (rings - 1))) * PI / 180.0
            val ringRadius = cos(lat).toFloat()
            val y = sin(lat).toFloat()
            val dots = max(4, (18 * ringRadius).roundToInt())

            for (dot in 0 until dots) {
                val lon = (angle + dot * 360.0 / dots) * PI / 180.0
                val x = (cos(lon) * ringRadius).toFloat()
                val z = (sin(lon) * ringRadius).toFloat() // -1 far side, 1 near side

                val depth = ((z + 1f) / 2f).coerceIn(0f, 1f)
                val alpha = if (z < 0f) {
                    0.10f + 0.22f * depth
                } else {
                    0.35f + 0.65f * depth
                }

                drawCircle(
                    color = color.copy(alpha = alpha),
                    radius = dotRadius * (0.55f + 0.55f * depth),
                    center = Offset(center.x + x * radius, center.y + y * radius)
                )
            }
        }
    }
}

/**
 * Fenn loading row: the dot orb plus a short label that says what is running.
 * Use this for every wait state in the app.
 */
@Composable
fun FennLoader(
    message: String,
    modifier: Modifier = Modifier,
    orbSize: Dp = 34.dp,
    color: Color = LocalFennPalette.current.accent,
    textColor: Color = LocalFennPalette.current.muted
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        FennOrb(size = orbSize, color = color)
        Spacer(Modifier.width(FennSpace.Sm))
        Text(
            text = message,
            color = textColor,
            style = FennType.Caption
        )
    }
}
