package com.lookupai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LucidPageHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(40.dp).background(LucidColors.Surface, CircleShape)
                .border(1.dp, LucidColors.Border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("‹", color = LucidColors.Ink, fontSize = 29.sp, modifier = Modifier.offset(y = (-2).dp))
        }.then(Modifier)
        androidx.compose.foundation.layout.Box(Modifier.offset(x = (-40).dp).size(40.dp).clickableNoRipple(onBack))
        Spacer(Modifier.width(7.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = LucidColors.Ink, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-.35).sp)
            Text(subtitle, color = LucidColors.Muted, fontSize = 11.sp)
        }
        trailing?.invoke()
    }
}

@Composable
fun LucidSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), modifier = modifier, color = LucidColors.Subtle, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.55.sp)
}

@Composable
fun LucidPanel(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(15.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier.fillMaxWidth().background(LucidColors.Surface, RoundedCornerShape(18.dp))
            .border(1.dp, LucidColors.Border.copy(alpha = .82f), RoundedCornerShape(18.dp))
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun LucidStatusDot(active: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.size(7.dp).background(if (active) LucidColors.Highlight else LucidColors.Subtle, CircleShape))
}

@Composable
fun LucidSoftDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(LucidColors.Border.copy(alpha = .72f)))
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.then(androidx.compose.foundation.clickable(onClick = onClick))
