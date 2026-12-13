package com.lookupai

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// When each step of the dot's journey happens (0 = start, 1 = end of loop).
private val KeyTimes = floatArrayOf(0f, 0.28f, 0.42f, 0.62f, 0.68f, 0.74f, 0.95f, 1f)

/**
 * Fenn's thinking animation.
 * The "f" stays still. An orange dot arrives from the top left, bounces off
 * the top of the "f", lands beside it like the dot in the Fenn logo,
 * rests for a moment, fades out and starts again.
 *
 * "cubeSize" controls how big the animation is. "message" is the label
 * that tells the reader what Fenn is doing.
 */
@Composable
fun FennAIThinking(
    modifier: Modifier = Modifier,
    cubeSize: Dp = 28.dp,
    message: String = "Thinking…"
) {
    val palette = LocalFennPalette.current
    val density = LocalDensity.current
    val fontSize = (cubeSize.value * 1.1f).sp
    val fontPx = with(density) { fontSize.toPx() }

    val leftPad = with(density) { (fontPx * 0.9f).toDp() }
    val topPad = with(density) { (fontPx * 0.6f).toDp() }
    val rightPad = with(density) { (fontPx * 0.7f).toDp() }
    val bottomPad = with(density) { (fontPx * 0.1f).toDp() }

    var baseline by remember { mutableStateOf(0f) }
    var fWidth by remember { mutableStateOf(0f) }

    val transition = rememberInfiniteTransition(label = "fenn_thinking")

    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing)
        ),
        label = "dot_journey"
    )

    Row(modifier = modifier, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Box {
            Text(
                text = "f",
                modifier = Modifier.padding(
                    start = leftPad,
                    top = topPad,
                    end = rightPad,
                    bottom = bottomPad
                ),
                color = palette.ink,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                onTextLayout = { layout ->
                    baseline = layout.getLineBaseline(0)
                    fWidth = layout.size.width.toFloat()
                }
            )

            Canvas(Modifier.matchParentSize()) {
            if (fWidth <= 0f) return@Canvas

            val left = leftPad.toPx()
            val baseY = topPad.toPx() + baseline

            val startX = left - 0.73f * fontPx
            val restX = left + fWidth + 0.15f * fontPx

            // Where the dot is at each key time.
            val xs = floatArrayOf(
                startX,
                left + fWidth * 0.65f,
                left + fWidth * 1.25f,
                restX,
                restX,
                restX,
                restX,
                startX
            )
            val ys = floatArrayOf(
                baseY - 1.46f * fontPx,
                baseY - 0.85f * fontPx,
                baseY - 1.27f * fontPx,
                baseY - 0.10f * fontPx,
                baseY - 0.27f * fontPx,
                baseY - 0.10f * fontPx,
                baseY - 0.10f * fontPx,
                baseY - 0.10f * fontPx
            )

            val t = progress

            var i = 0
            while (i < KeyTimes.size - 2 && t >= KeyTimes[i + 1]) i++

            val span = KeyTimes[i + 1] - KeyTimes[i]
            val p = ((t - KeyTimes[i]) / span).coerceIn(0f, 1f)

            // Falling steps speed up, rising steps slow down.
            val eased = when (i) {
                0, 2, 4 -> p * p
                1, 3 -> 1f - (1f - p) * (1f - p)
                else -> p
            }

            val x = xs[i] + (xs[i + 1] - xs[i]) * p
            val y = ys[i] + (ys[i + 1] - ys[i]) * eased

            val alpha = when {
                t < 0.05f -> t / 0.05f
                t < 0.85f -> 1f
                t < 0.95f -> 1f - (t - 0.85f) / 0.10f
                else -> 0f
            }

                drawCircle(
                    color = palette.accent.copy(alpha = alpha),
                    radius = fontPx * 0.10f,
                    center = Offset(x, y)
                )
            }
        }

        Spacer(Modifier.width(FennSpace.Sm))

        Text(
            text = message,
            color = palette.muted,
            style = FennType.Caption
        )
    }
}
