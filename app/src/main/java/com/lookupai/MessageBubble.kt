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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

/** The backend adds a markdown source list at the end of web answers. */
private val sourceTailRegex = Regex(
    "\\n*---\\s*\\n\\*\\*Sources\\*\\*[\\s\\S]*$",
    RegexOption.IGNORE_CASE
)

/** Link or emphasis in one pass. Group 1 + 2 = markdown link, 3 = bare link. */
private val inlineRegex = Regex(
    "\\[([^\\]]+)\\]\\((https?://[^)\\s]+)\\)" +
        "|(https?://[^\\s<>()\\[\\]]+)" +
        "|(\\*\\*.+?\\*\\*|__.+?__|\\*.+?\\*|_.+?_|`[^`\\n]+`)"
)

private fun cleanUrl(raw: String): String =
    raw.trimEnd('.', ',', ';', ':', '!', '?', '\'')

private fun formatInline(text: String, linkColor: Color): AnnotatedString {
    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = linkColor,
            fontWeight = FontWeight.Medium,
            textDecoration = TextDecoration.Underline
        )
    )

    return buildAnnotatedString {
        var position = 0

        for (match in inlineRegex.findAll(text)) {
            if (match.range.first > position) {
                append(text.substring(position, match.range.first))
            }

            val groups = match.groupValues
            val label = groups[1]
            val markdownUrl = groups[2]
            val bareUrl = groups[3]
            val emphasis = groups[4]

            when {
                markdownUrl.isNotEmpty() -> {
                    withLink(LinkAnnotation.Url(markdownUrl, linkStyles)) {
                        append(label.ifBlank { markdownUrl })
                    }
                }

                bareUrl.isNotEmpty() -> {
                    val url = cleanUrl(bareUrl)
                    withLink(LinkAnnotation.Url(url, linkStyles)) {
                        append(url)
                    }
                    append(bareUrl.removePrefix(url))
                }

                emphasis.isNotEmpty() -> {
                    when {
                        emphasis.startsWith("`") ->
                            withStyle(
                                SpanStyle(
                                    fontFamily = FontFamily.Monospace,
                                    background = linkColor.copy(alpha = 0.12f)
                                )
                            ) {
                                append(emphasis.removePrefix("`").removeSuffix("`"))
                            }

                        emphasis.startsWith("**") || emphasis.startsWith("__") ->
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                append(
                                    emphasis
                                        .removePrefix("**").removeSuffix("**")
                                        .removePrefix("__").removeSuffix("__")
                                )
                            }

                        else -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(
                                emphasis
                                    .removePrefix("*").removeSuffix("*")
                                    .removePrefix("_").removeSuffix("_")
                            )
                        }
                    }
                }
            }

            position = match.range.last + 1
        }

        append(text.substring(position))
    }
}

/**
 * One chat message.
 *
 * "bodyStyle" carries the text size and the font from the appearance settings.
 * "bubbleStyle" is the user bubble shape: Rounded, Square or Minimal.
 */
@Composable
fun MessageBubble(
    message: ChatMessage,
    bodyStyle: TextStyle = FennType.Body,
    bubbleStyle: String = "Rounded",
    showTimestamp: Boolean = false
) {
    val palette = LocalFennPalette.current

    if (message.isUser) {
        val shape = when (bubbleStyle) {
            "Square" -> RoundedCornerShape(FennRadius.Sm)
            "Minimal" -> RoundedCornerShape(FennRadius.Md)
            else -> RoundedCornerShape(
                topStart = FennRadius.Lg,
                topEnd = FennRadius.Lg,
                bottomStart = FennRadius.Lg,
                bottomEnd = FennSpace.Xs
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .then(
                        if (bubbleStyle == "Minimal") {
                            Modifier.padding(vertical = FennSpace.Xs)
                        } else {
                            Modifier
                                .background(palette.surfaceHigh, shape)
                                .border(1.dp, palette.border, shape)
                                .padding(
                                    horizontal = FennSpace.Lg,
                                    vertical = FennSpace.Md
                                )
                        }
                    )
            ) {
                FormattedText(message.text, palette.ink, bodyStyle)
            }

            MessageTimestamp(message.createdAt, showTimestamp, Alignment.End)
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

            val body = if (message.sources.isEmpty()) {
                message.text
            } else {
                message.text.replace(sourceTailRegex, "").trimEnd()
            }

            splitMessage(body).forEach { part ->
                if (part.isCode) {
                    CodeBlockView(part.content, part.language)
                } else {
                    FormattedText(part.content, palette.ink, bodyStyle)
                }
            }

            if (message.sources.isNotEmpty()) {
                SourcesSection(message.sources)
            }

            MessageActions(message.text)
            MessageTimestamp(message.createdAt, showTimestamp, Alignment.Start)
        }
    }
}

@Composable
private fun MessageActions(text: String) {
    val palette = LocalFennPalette.current
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.padding(top = FennSpace.Sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            if (copied) "Copied" else "Copy",
            color = if (copied) palette.accent else palette.muted,
            style = FennType.Caption,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .clip(RoundedCornerShape(FennRadius.Sm))
                .clickable {
                    clipboard.setText(AnnotatedString(text))
                    copied = true
                }
                .padding(horizontal = FennSpace.Sm, vertical = FennSpace.Xs)
        )
    }
}

@Composable
private fun MessageTimestamp(
    createdAt: Long,
    show: Boolean,
    alignment: Alignment.Horizontal
) {
    if (!show || createdAt <= 0L) return

    val palette = LocalFennPalette.current
    val label = remember(createdAt) {
        SimpleDateFormat("HH:mm", Locale.getDefault())
            .format(Date(createdAt))
    }

    Text(
        label,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = FennSpace.Xs),
        color = palette.muted.copy(alpha = 0.7f),
        style = FennType.Caption,
        textAlign = if (alignment == Alignment.End) {
            androidx.compose.ui.text.style.TextAlign.End
        } else {
            androidx.compose.ui.text.style.TextAlign.Start
        }
    )
}

@Composable
private fun SourcesSection(sources: List<WebSource>) {
    val palette = LocalFennPalette.current
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier.padding(top = FennSpace.Md),
        verticalArrangement = Arrangement.spacedBy(FennSpace.Sm)
    ) {
        Text(
            "SOURCES",
            color = palette.muted,
            style = FennType.Caption,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.1.sp
        )

        sources.forEach { source ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(FennRadius.Md))
                    .background(palette.surfaceHigh)
                    .border(1.dp, palette.border, RoundedCornerShape(FennRadius.Md))
                    .clickable {
                        runCatching { uriHandler.openUri(source.url) }
                    }
                    .padding(horizontal = FennSpace.Md, vertical = FennSpace.Md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(FennRadius.Sm))
                        .background(palette.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        source.id.toString(),
                        color = palette.accent,
                        style = FennType.Caption,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.width(FennSpace.Md))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        source.title.ifBlank { source.url },
                        color = palette.ink,
                        style = FennType.Caption,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (source.domain.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            source.domain,
                            color = palette.muted,
                            style = FennType.Caption
                        )
                    }
                }

                Spacer(Modifier.width(FennSpace.Sm))

                Text(
                    "↗",
                    color = palette.accent,
                    style = FennType.Caption,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun FormattedText(
    text: String,
    color: Color,
    bodyStyle: TextStyle = FennType.Body
) {
    val palette = LocalFennPalette.current
    val lines = text.lines()
    val scale = bodyStyle.fontSize.value / 15f

    Column(verticalArrangement = Arrangement.spacedBy(FennSpace.Xs)) {
        lines.forEach { line ->
            val heading = Regex("""^(#{1,3})\s+(.+)$""").find(line)
            val bullet = Regex("""^\s*[-*+]\s+(.+)$""").find(line)
            val numbered = Regex("""^\s*\d+[.)]\s+(.+)$""").find(line)

            when {
                heading != null -> {
                    val level = heading.groupValues[1].length
                    Text(
                        text = formatInline(heading.groupValues[2], palette.accent),
                        color = color,
                        fontSize = (when (level) {
                            1 -> 24f
                            2 -> 21f
                            else -> 18f
                        } * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = (29f * scale).sp,
                        letterSpacing = (-0.2).sp
                    )
                }

                bullet != null -> {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            "•",
                            color = palette.accent,
                            style = bodyStyle
                        )
                        Spacer(Modifier.width(FennSpace.Sm))
                        Text(
                            formatInline(bullet.groupValues[1], palette.accent),
                            color = color,
                            style = bodyStyle
                        )
                    }
                }

                numbered != null -> {
                    Text(
                        formatInline(line.trim(), palette.accent),
                        color = color,
                        style = bodyStyle
                    )
                }

                line.isBlank() -> Spacer(Modifier.height(FennSpace.Xs))

                else -> Text(
                    formatInline(line, palette.accent),
                    color = color,
                    style = bodyStyle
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
