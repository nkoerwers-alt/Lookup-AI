package com.lookupai

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class LucidProject(
    val id: String,
    val name: String,
    val description: String,
    val notes: String = "",
    val plan: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

data class LucidSavedChat(val id: String, val title: String, val savedAt: Long)

object LucidWorkspaceStore {
    private const val PREFS = "lucid_workspace"
    private const val PROJECTS = "projects_v1"
    private const val SAVED = "saved_chats_v1"

    private fun prefs(context: Context): android.content.SharedPreferences {
        val accountKey = AIClient.getAccount()?.email?.lowercase()?.hashCode()?.toString()
            ?: if (AIClient.isGuest()) "guest" else "local"
        return context.getSharedPreferences(PREFS + "_" + accountKey, Context.MODE_PRIVATE)
    }

    fun projects(context: Context): List<LucidProject> = try {
        val array = JSONArray(prefs(context).getString(PROJECTS, "[]"))
        (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            LucidProject(
                id = o.optString("id"), name = o.optString("name"),
                description = o.optString("description"), notes = o.optString("notes"),
                plan = o.optString("plan"), updatedAt = o.optLong("updatedAt")
            )
        }
    } catch (_: Exception) { emptyList() }

    fun saveProject(context: Context, project: LucidProject) {
        val all = projects(context).filterNot { it.id == project.id } + project.copy(updatedAt = System.currentTimeMillis())
        val array = JSONArray()
        all.forEach { p -> array.put(JSONObject().put("id", p.id).put("name", p.name)
            .put("description", p.description).put("notes", p.notes).put("plan", p.plan).put("updatedAt", p.updatedAt)) }
        prefs(context).edit().putString(PROJECTS, array.toString()).apply()
    }

    fun deleteProject(context: Context, id: String) {
        val array = JSONArray()
        projects(context).filterNot { it.id == id }.forEach { p -> array.put(JSONObject().put("id", p.id)
            .put("name", p.name).put("description", p.description).put("notes", p.notes)
            .put("plan", p.plan).put("updatedAt", p.updatedAt)) }
        prefs(context).edit().putString(PROJECTS, array.toString()).apply()
    }

    fun savedChats(context: Context): List<LucidSavedChat> = try {
        val array = JSONArray(prefs(context).getString(SAVED, "[]"))
        (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            LucidSavedChat(o.optString("id"), o.optString("title"), o.optLong("savedAt"))
        }
    } catch (_: Exception) { emptyList() }

    fun saveChat(context: Context, chat: LucidSavedChat) {
        val all = listOf(chat) + savedChats(context).filterNot { it.id == chat.id }
        val array = JSONArray()
        all.forEach { item -> array.put(JSONObject().put("id", item.id).put("title", item.title).put("savedAt", item.savedAt)) }
        prefs(context).edit().putString(SAVED, array.toString()).apply()
    }

    fun removeSavedChat(context: Context, id: String) {
        val array = JSONArray()
        savedChats(context).filterNot { it.id == id }.forEach { item ->
            array.put(JSONObject().put("id", item.id).put("title", item.title).put("savedAt", item.savedAt))
        }
        prefs(context).edit().putString(SAVED, array.toString()).apply()
    }
}

@Composable
fun LucidProjectsScreen(context: Context, onBack: () -> Unit) {
    var projects by remember { mutableStateOf(LucidWorkspaceStore.projects(context)) }
    var editing by remember { mutableStateOf<LucidProject?>(null) }
    var creating by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(LucidColors.Background).lucidAmbientGradient()) {
        LucidPageHeader("Projects", "A workspace for the things you're building.", onBack)
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("YOUR WORKSPACE", color = LucidColors.Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                Text("${projects.size} projects", color = LucidColors.Ink, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
            }
            Button(onClick = { editing = LucidProject(UUID.randomUUID().toString(), "", "") },
                colors = ButtonDefaults.buttonColors(containerColor = LucidColors.Highlight, contentColor = Color(0xFF080B10)),
                shape = RoundedCornerShape(13.dp)) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(6.dp)); Text("New project")
            }
        }
        if (projects.isEmpty()) {
            WorkspaceEmptyState("Nothing in progress yet", "Create a project to keep notes, plans and related work together.", Icons.Default.Folder)
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                items(projects, key = { it.id }) { project ->
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF192638), LucidColors.Surface, Color(0xFF111820))))
                        .border(1.dp, LucidColors.Border.copy(alpha = .8f), RoundedCornerShape(19.dp))
                        .clickable { editing = project }.padding(17.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(LucidColors.Highlight.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Folder, null, tint = LucidColors.Highlight)
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(project.name, color = LucidColors.Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(project.description.ifBlank { "Personal workspace" }, color = LucidColors.Muted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { showDelete = project.id }) { Icon(Icons.Default.Delete, null, tint = LucidColors.Muted) }
                        }
                        Spacer(Modifier.height(13.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WorkspaceTag("Notes", project.notes.isNotBlank())
                            WorkspaceTag("Plan", project.plan.isNotBlank())
                            Spacer(Modifier.weight(1f))
                            Text("OPEN  ↗", color = LucidColors.Highlight, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                    }
                }
            }
        }
    }

    if (editing != null) {
        val project = editing!!
        var name by remember(project.id) { mutableStateOf(project.name) }
        var description by remember(project.id) { mutableStateOf(project.description) }
        var notes by remember(project.id) { mutableStateOf(project.notes) }
        var plan by remember(project.id) { mutableStateOf(project.plan) }
        AlertDialog(
            onDismissRequest = { editing = null },
            containerColor = LucidColors.Surface,
            title = { Text(if (project.name.isBlank()) "New project" else "Project workspace", color = LucidColors.Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.heightIn(max = 480.dp)) {
                    WorkspaceInput(name, { name = it }, "Project name")
                    WorkspaceInput(description, { description = it }, "What is this project about?")
                    Text("NOTES", color = LucidColors.Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    WorkspaceInput(notes, { notes = it }, "Ideas, references and useful context...", minLines = 3)
                    Text("PLAN", color = LucidColors.Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    WorkspaceInput(plan, { plan = it }, "Milestones and next steps...", minLines = 3)
                }
            },
            confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = {
                val updated = project.copy(name = name.trim(), description = description.trim(), notes = notes, plan = plan)
                LucidWorkspaceStore.saveProject(context, updated); projects = LucidWorkspaceStore.projects(context); editing = null
            }) { Text("Save project", color = LucidColors.Highlight) } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel", color = LucidColors.Muted) } }
        )
    }
    if (showDelete != null) AlertDialog(
        onDismissRequest = { showDelete = null }, containerColor = LucidColors.Surface,
        title = { Text("Delete project?", color = LucidColors.Ink) },
        text = { Text("This removes the project and its notes and plan from this device.", color = LucidColors.Muted) },
        confirmButton = { TextButton(onClick = { LucidWorkspaceStore.deleteProject(context, showDelete!!); projects = LucidWorkspaceStore.projects(context); showDelete = null }) { Text("Delete", color = LucidColors.Danger) } },
        dismissButton = { TextButton(onClick = { showDelete = null }) { Text("Cancel") } }
    )
}

@Composable
fun LucidSavedScreen(
    context: Context,
    conversations: List<SavedConversation>,
    onOpenConversation: (String) -> Unit,
    onBack: () -> Unit
) {
    var saved by remember { mutableStateOf(LucidWorkspaceStore.savedChats(context)) }
    var showAllChats by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(LucidColors.Background).lucidAmbientGradient()) {
        LucidPageHeader("Saved", "Keep important conversations close.", onBack)
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("BOOKMARKS", color = LucidColors.Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                Text("${saved.size} saved chats", color = LucidColors.Ink, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = { showAllChats = !showAllChats }) { Text(if (showAllChats) "Done" else "Save a chat", color = LucidColors.Highlight) }
        }
        if (showAllChats) {
            if (conversations.isEmpty()) WorkspaceEmptyState("No cloud chats to save", "Sign in and start a conversation. Your saved chats sync locally on this device.", Icons.Default.Bookmark)
            else LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(conversations, key = { it.id }) { conversation ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(LucidColors.Surface).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(conversation.title, color = LucidColors.Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("Conversation", color = LucidColors.Muted, fontSize = 10.sp)
                        }
                        IconButton(onClick = {
                            LucidWorkspaceStore.saveChat(context, LucidSavedChat(conversation.id, conversation.title, System.currentTimeMillis()))
                            saved = LucidWorkspaceStore.savedChats(context)
                        }) { Icon(Icons.Default.Bookmark, null, tint = LucidColors.Highlight) }
                    }
                }
            }
        } else if (saved.isEmpty()) {
            WorkspaceEmptyState("Your saved space is empty", "Save conversations from here to keep useful answers and ideas easy to find.", Icons.Default.Bookmark)
        } else LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items(saved, key = { it.id }) { item ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF192638), LucidColors.Surface)))
                    .border(1.dp, LucidColors.Border, RoundedCornerShape(16.dp)).padding(start = 15.dp, end = 7.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Bookmark, null, tint = LucidColors.Highlight)
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f).clickable { onOpenConversation(item.id) }.padding(vertical = 7.dp)) {
                        Text(item.title, color = LucidColors.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("Saved on this device", color = LucidColors.Muted, fontSize = 10.sp)
                    }
                    IconButton(onClick = { onOpenConversation(item.id) }) { Icon(Icons.Default.OpenInNew, null, tint = LucidColors.Muted) }
                    IconButton(onClick = { LucidWorkspaceStore.removeSavedChat(context, item.id); saved = LucidWorkspaceStore.savedChats(context) }) { Icon(Icons.Default.Delete, null, tint = LucidColors.Muted) }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceEmptyState(title: String, body: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Column(Modifier.fillMaxSize().padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(66.dp).clip(RoundedCornerShape(22.dp)).background(LucidColors.Highlight.copy(alpha = .12f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = LucidColors.Highlight, modifier = Modifier.size(29.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(title, color = LucidColors.Ink, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
        Spacer(Modifier.height(7.dp))
        Text(body, color = LucidColors.Muted, fontSize = 12.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun WorkspaceTag(text: String, active: Boolean) {
    Text(text, color = if (active) LucidColors.Highlight else LucidColors.Muted, fontSize = 10.sp,
        modifier = Modifier.clip(RoundedCornerShape(30.dp)).background(if (active) LucidColors.Highlight.copy(alpha = .12f) else LucidColors.SurfaceHigh).padding(horizontal = 10.dp, vertical = 5.dp))
}

@Composable
private fun WorkspaceInput(value: String, onValueChange: (String) -> Unit, placeholder: String, minLines: Int = 1) {
    OutlinedTextField(value = value, onValueChange = onValueChange, placeholder = { Text(placeholder, color = LucidColors.Muted.copy(alpha = .7f)) },
        modifier = Modifier.fillMaxWidth(), minLines = minLines, maxLines = if (minLines == 1) 2 else 5,
        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = LucidColors.Ink, unfocusedTextColor = LucidColors.Ink,
            focusedBorderColor = LucidColors.Highlight, unfocusedBorderColor = LucidColors.Border,
            cursorColor = LucidColors.Highlight, focusedContainerColor = LucidColors.Background, unfocusedContainerColor = LucidColors.Background))
}

fun Modifier.lucidAmbientGradient(): Modifier = this
    .background(
        Brush.linearGradient(
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
            colorStops = arrayOf(
                0.0f to Color(0xFF101D2D),
                0.22f to Color(0xFF0B1420),
                0.48f to Color(0xFF070C13),
                0.76f to Color(0xFF030609),
                1.0f to Color(0xFF000000)
            )
        )
    )
    .drawBehind {
        val radius = size.maxDimension * 0.92f
        drawRect(
            Brush.radialGradient(
                colors = listOf(Color(0xFF29486D).copy(alpha = 0.24f), Color.Transparent),
                center = Offset(size.width * 0.84f, size.height * 0.10f),
                radius = radius
            )
        )
        drawRect(
            Brush.radialGradient(
                colors = listOf(Color(0xFF182A40).copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.05f, size.height * 0.72f),
                radius = radius * 0.72f
            )
        )
    }
