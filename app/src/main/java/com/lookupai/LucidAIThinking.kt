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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    val transition = rememberInfiniteTransition(label = "fenn_thinking")
    val trace by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "logo_trace")
    val dot1 by transition.animateFloat(.25f, 1f, infiniteRepeatable(tween(720, delayMillis = 0), RepeatMode.Reverse), label = "dot_one")
    val dot2 by transition.animateFloat(.25f, 1f, infiniteRepeatable(tween(720, delayMillis = 170), RepeatMode.Reverse), label = "dot_two")
    val dot3 by transition.animateFloat(.25f, 1f, infiniteRepeatable(tween(720, delayMillis = 340), RepeatMode.Reverse), label = "dot_three")

    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        LucidLogo(logoSize = cubeSize, fontSize = (cubeSize.value * .70f).sp)
        Text("fenn", color = Color(0xFFF3EFEA), fontSize = (cubeSize.value * .43f).sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.45.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(dot1, dot2, dot3).forEach { alpha ->
                Canvas(Modifier.size(4.dp)) { drawCircle(Color(0xFFFF9A57).copy(alpha = alpha), size.minDimension / 2f) }
            }
        }
    }
}
