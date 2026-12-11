package com.lookupai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class MessagePart(
    val content: String,
    val isCode: Boolean,
    val language: String = ""
)

private fun splitMessage(text: String): List<MessagePart> {
    val regex = Regex("```([^\\n`]*)\\n([\\s\\S]*?)```")
    val parts = mutableListOf<MessagePart>()
    var position = 0

    for (match in regex.findAll(text)) {
        if (match.range.first > position) {
            parts.add(MessagePart(text.substring(position, match.range.first), false))
        }

        parts.add(
            MessagePart(
                match.groupValues[2].trimEnd(),
                true,
                match.groupValues[1].trim().ifBlank { "CODE" }
            )
        )
        position = match.range.last + 1
    }

    if (position < text.length) {
        parts.add(MessagePart(text.substring(position), false))
    }

    if (parts.isEmpty()) parts.add(MessagePart(text, false))
    return parts
}

private fun formatInline(text: String): AnnotatedString {
    val result = buildAnnotatedString {
        val regex = Regex("""(\*\*(.+?)\*\*|__(.+?)__|\*(.+?)\*|_(.+?)_)""")
        var position = 0

        for (match in regex.findAll(text)) {
            append(text.substring(position, match.range.first))

            val bold = match.groupValues[2].ifEmpty { match.groupValues[3] }
            val italic = match.groupValues[4].ifEmpty { match.groupValues[5] }

            when {
                bold.isNotEmpty() -> withStyle(
                    SpanStyle(fontWeight = FontWeight.SemiBold)
                ) { append(bold) }

                italic.isNotEmpty() -> withStyle(
                    SpanStyle(fontStyle = FontStyle.Italic)
                ) { append(italic) }
            }

            position = match.range.last + 1
        }

        append(text.substring(position))
    }

    return result
}

@Composable
fun MessageBubble(message: ChatMessage) {
    val palette = LocalFennPalette.current
    val generatedBitmap = remember(message.imageDataUrl) {
        message.imageDataUrl?.let { dataUrl ->
            try {
                val encoded = dataUrl.substringAfter(",", "")
                val bytes = Base64.decode(encoded, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }

    if (message.isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .background(
                        palette.surfaceHigh,
                        RoundedCornerShape(
                            topStart = FennRadius.Lg,
                            topEnd = FennRadius.Lg,
                            bottomStart = FennRadius.Lg,
                            bottomEnd = FennSpace.Xs
                        )
                    )
                    .border(
                        1.dp,
                        palette.border,
                        RoundedCornerShape(
                            topStart = FennRadius.Lg,
                            topEnd = FennRadius.Lg,
                            bottomStart = FennRadius.Lg,
                            bottomEnd = FennSpace.Xs
                        )
                    )
                    .padding(horizontal = FennSpace.Lg, vertical = FennSpace.Md)
            ) {
                FormattedText(message.text, palette.ink)
            }
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        FennLogo(logoSize = 28.dp)

        Spacer(Modifier.width(FennSpace.Md))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Fenn",
                color = palette.muted,
                style = FennType.Eyebrow
            )

            Spacer(Modifier.height(FennSpace.Sm))

            splitMessage(message.text).forEach { part ->
                if (part.isCode) {
                    CodeBlockView(part.content, part.language)
                } else {
                    FormattedText(part.content, palette.ink)
                }
            }

            if (generatedBitmap != null) {
                Spacer(Modifier.height(FennSpace.Sm))
                Image(
                    bitmap = generatedBitmap,
                    contentDescription = "Image generated by Fenn",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .background(palette.surface, RoundedCornerShape(FennRadius.Lg))
                        .border(1.dp, palette.border, RoundedCornerShape(FennRadius.Lg))
                )
            }
        }
    }
}

@Composable
private fun FormattedText(text: String, color: Color) {
    val lines = text.lines()

    Column(verticalArrangement = Arrangement.spacedBy(FennSpace.Xs)) {
        lines.forEach { line ->
            val heading = Regex("""^(#{1,3})\s+(.+)$""").find(line)
            val bullet = Regex("""^\s*[-*+]\s+(.+)$""").find(line)
            val numbered = Regex("""^\s*\d+[.)]\s+(.+)$""").find(line)

            when {
                heading != null -> {
                    val level = heading.groupValues[1].length
                    Text(
                        text = formatInline(heading.groupValues[2]),
                        color = color,
                        fontSize = when (level) {
                            1 -> 24.sp
                            2 -> 21.sp
                            else -> 18.sp
                        },
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 29.sp,
                        letterSpacing = (-0.2).sp
                    )
                }

                bullet != null -> {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            "•",
                            color = LocalFennPalette.current.accent,
                            style = FennType.Body
                        )
                        Spacer(Modifier.width(FennSpace.Sm))
                        Text(
                            formatInline(bullet.groupValues[1]),
                            color = color,
                            style = FennType.Body
                        )
                    }
                }

                numbered != null -> {
                    Text(
                        formatInline(line.trim()),
                        color = color,
                        style = FennType.Body
                    )
                }

                line.isBlank() -> Spacer(Modifier.height(FennSpace.Xs))

                else -> Text(
                    formatInline(line),
                    color = color,
                    style = FennType.Body
                )
            }
        }
    }
}

@Composable
private fun CodeBlockView(code: String, language: String) {
    val palette = LocalFennPalette.current
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = FennSpace.Sm)
            .background(palette.background, RoundedCornerShape(FennRadius.Md))
            .border(1.dp, palette.border, RoundedCornerShape(FennRadius.Md))
            .padding(FennSpace.Md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                language.uppercase(),
                color = palette.muted,
                style = FennType.Caption,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )

            Text(
                if (copied) "Copied" else "Copy",
                color = palette.accent,
                style = FennType.Caption,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clickable {
                        clipboard.setText(AnnotatedString(code))
                        copied = true
                    }
                    .padding(FennSpace.Xs)
            )
        }

        Spacer(Modifier.height(FennSpace.Sm))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            Text(
                code,
                color = palette.ink,
                style = FennType.Mono,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}


@Composable
fun FennImageGenerationAnimation() {
    val palette = LocalFennPalette.current
    val transition = rememberInfiniteTransition(label = "fenn-image-generation")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "particle-phase"
    )
    val glow by transition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow-pulse"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = FennSpace.Sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(58.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val orbit = size.minDimension * 0.36f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = glow),
                            palette.accent.copy(alpha = 0.035f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.49f
                    ),
                    radius = size.minDimension * 0.49f,
                    center = center
                )
                for (i in 0 until 6) {
                    val angle = (i * (2.0 * PI / 6.0)) + phase * (2.0 * PI)
                    val distance = orbit * (0.78f + 0.18f * sin(angle * 1.7).toFloat())
                    val point = Offset(
                        x = center.x + cos(angle).toFloat() * distance,
                        y = center.y + sin(angle).toFloat() * distance
                    )
                    drawCircle(
                        color = palette.accent.copy(alpha = 0.45f + 0.45f * glow),
                        radius = (1.7f + (i % 3) * 0.55f).dp.toPx(),
                        center = point
                    )
                }
            }
            FennLogo(logoSize = 27.dp)
        }

        Spacer(Modifier.width(FennSpace.Md))

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                "Creating your image",
                color = palette.ink,
                style = FennType.Callout,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Fenn is bringing it to life",
                color = palette.muted,
                style = FennType.Caption
            )
        }
    }
}
