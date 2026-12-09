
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class MessagePart(val content: String, val isCode: Boolean, val language: String = "")
private data class ContentSegment(val content: String, val isMath: Boolean)

private fun splitMessage(text: String): List<MessagePart> {
    val regex = Regex("""(?s)```([^\n`]*)\n(.*?)```""")
    val parts = mutableListOf<MessagePart>()
    var position = 0
    for (match in regex.findAll(text)) {
        if (match.range.first > position) parts.add(MessagePart(text.substring(position, match.range.first), false))
        parts.add(MessagePart(match.groupValues[2].trimEnd(), true, match.groupValues[1].trim().ifBlank { "CODE" }))
        position = match.range.last + 1
    }
    if (position < text.length) parts.add(MessagePart(text.substring(position), false))
    if (parts.isEmpty()) parts.add(MessagePart(text, false))
    return parts
}

private fun splitMathSegments(text: String): List<ContentSegment> {
    val regex = Regex("""(?s)(\$\$.*?\$\$|\\\[.*?\\\]|\\\(.*?\\\)|\\begin\{aligned\}.*?\\end\{aligned\})""")
    val segments = mutableListOf<ContentSegment>()
    var position = 0
    for (match in regex.findAll(text)) {
        if (match.range.first > position) segments.add(ContentSegment(text.substring(position, match.range.first), false))
        segments.add(ContentSegment(match.value, true))
        position = match.range.last + 1
    }
    if (position < text.length) segments.add(ContentSegment(text.substring(position), false))
    if (segments.isEmpty()) segments.add(ContentSegment(text, false))
    return segments
}

private fun formatInline(text: String): AnnotatedString = buildAnnotatedString {
    val regex = Regex("""(`[^`]+`|\*\*(.+?)\*\*|__(.+?)__|\*(.+?)\*|_(.+?)_)""")
    var position = 0
    for (match in regex.findAll(text)) {
        append(text.substring(position, match.range.first))
        val token = match.value
        val bold = match.groupValues[2].ifEmpty { match.groupValues[3] }
        val italic = match.groupValues[4].ifEmpty { match.groupValues[5] }
        when {
            token.startsWith("`") -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = Color(0xFF202B3A))) { append(token.removeSurrounding("`")) }
            bold.isNotEmpty() -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(bold) }
            italic.isNotEmpty() -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(italic) }
        }
        position = match.range.last + 1
    }
    append(text.substring(position))
}

private fun normalizeLatex(source: String): String {
    var value = source.trim()
    value = value
        .removePrefix("$$").removeSuffix("$$")
        .removePrefix("\\[").removeSuffix("\\]")
        .removePrefix("\\(").removeSuffix("\\)")
        .replace("\\begin{aligned}", "").replace("\\end{aligned}", "")
        .replace("\\begin{array}{rcl}", "").replace("\\end{array}", "")
        .replace("\\\\", "\n")
        .replace("\\qquad", "      ").replace("\\quad", "   ")
        .replace("\\;", " ").replace("\\,", "").replace("\\!", "")
        .replace("\\left", "").replace("\\right", "")
        .replace("\\times", " × ").replace("\\cdot", " · ").replace("\\div", " ÷ ")
        .replace("\\pm", " ± ").replace("\\leq", " ≤ ").replace("\\geq", " ≥ ")
        .replace("\\neq", " ≠ ").replace("\\approx", " ≈ ")
        .replace("\\rightarrow", " → ").replace("\\to", " → ")
        .replace("\\pi", "π").replace("\\infty", "∞")
        .replace("\\%", "%").replace("\\&", "&").replace("\\_", "_")
        .replace("\\{", "{").replace("\\}", "}")
    value = Regex("""\\text\{([^{}]*)\}""").replace(value) { match -> match.groupValues[1] }
    value = Regex("""\\mathrm\{([^{}]*)\}""").replace(value) { match -> match.groupValues[1] }
    value = Regex("""\\mathbf\{([^{}]*)\}""").replace(value) { match -> match.groupValues[1] }
    value = Regex("""\\frac\{([^{}]+)\}\{([^{}]+)\}""").replace(value) { match -> "(\${match.groupValues[1]})/(\${match.groupValues[2]})" }
    value = Regex("""\\sqrt\{([^{}]+)\}""").replace(value) { match -> "√(\${match.groupValues[1]})" }
    value = Regex("""\\(?:begin|end)\{[^}]+\}""").replace(value, "")
    value = Regex("""\\[a-zA-Z]+""").replace(value, "")
    value = value.replace("{", "").replace("}", "")
    value = Regex("""[ \t]*&[ \t]*=""").replace(value, "  = ")
    value = Regex("""[ \t]{2,}""").replace(value, "  ")
    return value.trim().lines().joinToString("\n") { line -> line.trim() }
}

@Composable
fun MessageBubble(message: ChatMessage) {
    val clipboard = LocalClipboardManager.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!message.isUser) {
            LucidLogo(logoSize = 27.dp, fontSize = 18.sp, modifier = Modifier.padding(end = 10.dp, top = 2.dp))
        }
        Column(
            modifier = Modifier
                .widthIn(max = if (message.isUser) 310.dp else 340.dp)
                .then(
                    if (message.isUser) Modifier
                         .background(LucidColors.SurfaceHigh, RoundedCornerShape(19.dp))
                        .border(1.dp, LucidColors.Border, RoundedCornerShape(19.dp))
                        .padding(horizontal = 16.dp, vertical = 13.dp)
                    else Modifier.padding(top = 1.dp, bottom = 17.dp)
                )
        ) {
            if (!message.isUser) {
                Text("LUCID", color = LucidColors.Highlight, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.15.sp)
                Spacer(Modifier.height(7.dp))
            }
            if (message.text.isNotBlank()) {
                splitMessage(message.text).forEach { part ->
                    if (part.isCode) CodeBlockView(part.content, part.language)
                    else FormattedText(part.content, LucidColors.Ink)
                }
            }
            if (!message.isUser) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Copy response",
                    color = LucidColors.Muted,
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { clipboard.setText(AnnotatedString(message.text)) }.padding(vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun FormattedText(text: String, color: Color) {
    splitMathSegments(text).forEach { segment ->
        if (segment.isMath) MathBlockView(segment.content)
        else FormattedParagraphs(segment.content, color)
    }
}

private fun splitLongLine(line: String, maxChars: Int = 420): List<String> {
    if (line.length <= maxChars) return listOf(line)
    val pieces = mutableListOf<String>()
    var start = 0
    while (start < line.length) {
        val limit = (start + maxChars).coerceAtMost(line.length)
        val breakAt = if (limit < line.length) {
            line.lastIndexOf(' ', limit).takeIf { it > start + maxChars / 2 } ?: limit
        } else limit
        pieces.add(line.substring(start, breakAt).trim())
        start = if (breakAt < line.length && line[breakAt] == ' ') breakAt + 1 else breakAt
    }
    return pieces.filter { it.isNotEmpty() }
}

@Composable
private fun FormattedParagraphs(text: String, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        text.lines().forEach { line ->
            val heading = Regex("""^(#{1,3})\s+(.+)$""").find(line)
            val bullet = Regex("""^\s*[-*+]\s+(.+)$""").find(line)
            val numbered = Regex("""^\s*(\d+)[.)]\s+(.+)$""").find(line)

            when {
                heading != null -> {
                    val level = heading.groupValues[1].length
                    splitLongLine(heading.groupValues[2], 320).forEach { safeLine ->
                        Text(
                            formatInline(safeLine),
                            color = color,
                            fontSize = when (level) { 1 -> 23.sp; 2 -> 20.sp; else -> 18.sp },
                            fontWeight = FontWeight.Bold,
                            lineHeight = 29.sp
                        )
                    }
                }
                bullet != null -> {
                    splitLongLine(bullet.groupValues[1], 320).forEachIndexed { index, safeLine ->
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                if (index == 0) "•  " else "   ",
                                color = LucidColors.Highlight,
                                fontSize = 15.sp
                            )
                            Text(
                                formatInline(safeLine),
                                color = color,
                                fontSize = 15.sp,
                                lineHeight = 24.sp
                            )
                        }
                    }
                }
                numbered != null -> {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(numbered.groupValues[1] + ".  ", color = LucidColors.Highlight, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(formatInline(numbered.groupValues[2]), color = color, fontSize = 15.sp, lineHeight = 23.sp)
                    }
                }
                line.isBlank() -> Spacer(Modifier.height(4.dp))
                else -> {
                    splitLongLine(line, 320).forEach { safeLine ->
                        Text(
                            formatInline(safeLine),
                            color = color,
                            fontSize = 15.sp,
                            lineHeight = 24.sp
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun MathBlockView(source: String) {
    val math = normalizeLatex(source)
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            .background(LucidColors.Surface, RoundedCornerShape(15.dp))
            .border(1.dp, LucidColors.Border, RoundedCornerShape(15.dp))
            .padding(horizontal = 15.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(math, color = LucidColors.Ink, fontSize = 16.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun CodeBlockView(code: String, language: String) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            .background(LucidColors.Surface, RoundedCornerShape(14.dp))
            .border(1.dp, LucidColors.Border, RoundedCornerShape(14.dp)).padding(13.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(language.uppercase(), color = LucidColors.Highlight, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(
                if (copied) "Copied" else "Copy code",
                color = LucidColors.Muted,
                fontSize = 11.sp,
                modifier = Modifier.clickable { clipboard.setText(AnnotatedString(code)); copied = true }.padding(4.dp)
            )
        }
        Spacer(Modifier.height(9.dp))
        Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            Text(code, color = LucidColors.Ink.copy(alpha = .94f), fontSize = 12.sp, lineHeight = 20.sp, fontFamily = FontFamily.Monospace)
        }
    }
}
