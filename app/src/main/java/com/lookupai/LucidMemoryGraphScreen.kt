package com.lookupai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LucidMemoryGraphScreen(onBack: () -> Unit) {
    var graph by remember { mutableStateOf<LucidMemoryGraph?>(null) }
    var selected by remember { mutableStateOf<LucidMemoryGraphNode?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    fun reload() {
        scope.launch {
            loading = true
            error = null
            try {
                graph = AIClient.getMemoryGraph()
            } catch (e: Exception) {
                error = e.message ?: "Could not load memory graph."
            } finally {
                loading = false
            }
        }
    }
    LaunchedEffect(Unit) { reload() }

    Column(
        modifier = Modifier.fillMaxSize().background(LucidColors.Background).padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = LucidColors.Ink)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Memory Graph", color = LucidColors.Ink, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                Text("Your private knowledge map", color = LucidColors.Muted, fontSize = 12.sp)
            }
            Icon(Icons.Default.Lock, contentDescription = "Private", tint = LucidColors.Highlight)
        }

        Row(
            modifier = Modifier.fillMaxWidth().background(LucidColors.Surface, RoundedCornerShape(14.dp)).padding(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = LucidColors.Highlight, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(9.dp))
            Text("Private to your signed-in account. Stored securely in your account database.", color = LucidColors.Muted, fontSize = 11.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.height(18.dp))

        when {
            loading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LucidColors.Highlight, strokeWidth = 2.dp)
            }
            error != null -> Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(error.orEmpty(), color = LucidColors.Muted, fontSize = 13.sp)
                TextButton(onClick = { reload() }) { Text("Retry", color = LucidColors.Highlight) }
            }
            graph?.nodes.isNullOrEmpty() -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No memories yet", color = LucidColors.Ink, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(7.dp))
                    Text("As LUCID saves useful memories, they will appear here.", color = LucidColors.Muted, fontSize = 12.sp)
                }
            }
            else -> {
                val current = graph!!
                Text("${current.nodes.size} memories  ·  ${current.edges.size} connections", color = LucidColors.Muted, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().height(300.dp).background(LucidColors.Surface, RoundedCornerShape(18.dp))
                ) {
                    val positions = remember(current.nodes) {
                        current.nodes.mapIndexed { index, node ->
                            val angle = (2.0 * Math.PI * index / current.nodes.size) - Math.PI / 2.0
                            val radius = if (current.nodes.size == 1) 0.0 else 0.34
                            node.id to Offset(
                                (0.5 + cos(angle) * radius).toFloat(),
                                (0.5 + sin(angle) * radius).toFloat()
                            )
                        }.toMap()
                    }
                    Canvas(Modifier.fillMaxSize()) {
                        current.edges.forEach { edge ->
                            val start = positions[edge.source]
                            val end = positions[edge.target]
                            if (start != null && end != null) {
                                drawLine(
                                    LucidColors.Highlight.copy(alpha = 0.35f),
                                    Offset(start.x * size.width, start.y * size.height),
                                    Offset(end.x * size.width, end.y * size.height),
                                    strokeWidth = 1.5.dp.toPx()
                                )
                            }
                        }
                    }
                    current.nodes.forEach { node ->
                        val point = positions[node.id] ?: Offset(0.5f, 0.5f)
                        Box(
                            modifier = Modifier.offset(
                                x = (maxWidth * point.x) - 8.dp,
                                y = (300.dp * point.y) - 8.dp
                            ).size(16.dp).background(LucidColors.Highlight, CircleShape)
                                .clickable { selected = node }
                        )
                    }
                }
                Spacer(Modifier.height(15.dp))
                Text("MEMORIES", color = LucidColors.Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(current.nodes, key = { it.id }) { node ->
                        Column(
                            modifier = Modifier.fillMaxWidth().background(
                                if (selected?.id == node.id) LucidColors.SurfaceHigh else LucidColors.Surface,
                                RoundedCornerShape(13.dp)
                            ).clickable { selected = if (selected?.id == node.id) null else node }.padding(13.dp)
                        ) {
                            Text(node.category.uppercase(), color = LucidColors.Highlight, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Spacer(Modifier.height(5.dp))
                            Text(node.label, color = LucidColors.Ink, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                    }
                }
            }
        }
    }
}
