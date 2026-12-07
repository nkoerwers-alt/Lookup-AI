package com.lookupai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LucidSettingsScreen(
    viewModel: ChatViewModel,
    authState: LucidAuthState,
    onBack: () -> Unit,
    onSignOut: () -> Unit
) {
    val thinkingMode by viewModel.thinkingMode.collectAsState()
    val webSearch by viewModel.webSearch.collectAsState()
    var memoryEnabled by remember { mutableStateOf(AIClient.isMemoryEnabled()) }
    var customInstructions by remember { mutableStateOf(AIClient.getCustomInstructions()) }
    var editingInstructions by remember { mutableStateOf(false) }
    var instructionsDraft by remember { mutableStateOf(customInstructions) }
    var confirmDeleteMemories by remember { mutableStateOf(false) }
    var legalDocument by remember { mutableStateOf<String?>(null) }
    val account = AIClient.getAccount()

    Column(Modifier.fillMaxSize().background(LucidColors.Background)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("‹  Back", color = LucidColors.Highlight) }
            Spacer(Modifier.width(8.dp))
            Text("Settings", color = LucidColors.Ink, fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().background(LucidColors.Surface, RoundedCornerShape(17.dp)).padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(43.dp).background(Color(0xFF263A55), CircleShape), contentAlignment = Alignment.Center) {
                        Text((account?.name?.firstOrNull() ?: 'U').uppercase(), color = LucidColors.Ink, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(account?.name?.ifBlank { "Your account" } ?: if (authState == LucidAuthState.GUEST) "Guest account" else "Not signed in", color = LucidColors.Ink, fontWeight = FontWeight.SemiBold)
                        Text(account?.email ?: if (authState == LucidAuthState.GUEST) "Temporary guest session" else "Sign in to sync your conversations", color = LucidColors.Muted, fontSize = 11.sp)
                    }
                }
            }
            item {
                SettingsSection("GENERAL") {
                    SettingsRow("Appearance", "LUCID's dark interface and muted blue palette", "Dark")
                    SettingsDivider()
                    SettingsRow("Language", "Uses your Android system language", "System")
                }
            }
            item {
                SettingsSection("PERSONALIZATION") {
                    SettingsSwitch("Memory", "Allow LUCID to save useful details for future chats", memoryEnabled) {
                        memoryEnabled = it
                        AIClient.setMemoryEnabled(it)
                    }
                    SettingsDivider()
                    SettingsRow(
                        "Custom instructions",
                        if (customInstructions.isBlank()) "Set preferences for how LUCID responds" else "Your response preferences are saved",
                        onClick = { instructionsDraft = customInstructions; editingInstructions = true }
                    )
                }
            }
            item {
                SettingsSection("AI & CHAT") {
                    Text("Default thinking mode", color = LucidColors.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("Choose how much reasoning LUCID uses by default.", color = LucidColors.Muted, fontSize = 11.sp)
                    Spacer(Modifier.height(5.dp))
                    LucidThinkingMode.entries.forEach { mode ->
                        Row(Modifier.fillMaxWidth().clickable { viewModel.setThinkingMode(mode) }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = thinkingMode == mode,
                                onClick = { viewModel.setThinkingMode(mode) },
                                colors = RadioButtonDefaults.colors(selectedColor = LucidColors.Highlight, unselectedColor = LucidColors.Muted)
                            )
                            Spacer(Modifier.width(5.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(mode.label, color = LucidColors.Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(mode.description, color = LucidColors.Muted, fontSize = 10.sp)
                            }
                        }
                    }
                    SettingsDivider()
                    SettingsSwitch("Web search by default", "Automatically enable web search for new chats", webSearch, viewModel::setWebSearch)
                }
            }
            item {
                SettingsSection("PRIVACY & SECURITY") {
                    SettingsRow(
                        "Delete saved memories",
                        if (authState == LucidAuthState.GOOGLE) "Remove memories saved to your account" else "Sign in with Google to manage saved memories",
                        enabled = authState == LucidAuthState.GOOGLE,
                        danger = true,
                        onClick = { confirmDeleteMemories = true }
                    )
                    SettingsDivider()
                    SettingsRow("Sign out", "Sign out of this LUCID session", danger = true, onClick = onSignOut)
                }
            }
            item {
                SettingsSection("ABOUT") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LucidLogo(31.dp, 18.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("LUCID", color = LucidColors.Ink, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
                            Text("Intelligence without limits.", color = LucidColors.Muted, fontSize = 11.sp)
                        }
                    }
                    SettingsDivider()
                    SettingsRow("AI infrastructure", "Powered by NVIDIA API")
                    SettingsRow("Developer", "Developed by Vibe")
                    SettingsDivider()
                    SettingsRow("Terms of Service", "Read the terms for using LUCID", onClick = { legalDocument = "terms" })
                    SettingsRow("Privacy Policy", "How LUCID handles account and chat data", onClick = { legalDocument = "privacy" })
                }
            }
            item {
                Text("LUCID  •  Intelligence without limits.", Modifier.fillMaxWidth().padding(top = 4.dp), color = LucidColors.Muted.copy(alpha = .65f), fontSize = 10.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }

    if (editingInstructions) {
        AlertDialog(
            onDismissRequest = { editingInstructions = false },
            containerColor = LucidColors.Surface,
            title = { Text("Custom instructions", color = LucidColors.Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Tell LUCID how you prefer responses. Maximum 2,000 characters.", color = LucidColors.Muted, fontSize = 12.sp)
                    OutlinedTextField(
                        value = instructionsDraft,
                        onValueChange = { instructionsDraft = it.take(2000) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 7,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = LucidColors.Ink,
                            unfocusedTextColor = LucidColors.Ink,
                            focusedBorderColor = LucidColors.Highlight,
                            unfocusedBorderColor = LucidColors.Border,
                            cursorColor = LucidColors.Highlight
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    customInstructions = instructionsDraft.trim()
                    AIClient.saveCustomInstructions(customInstructions)
                    editingInstructions = false
                }) { Text("Save", color = LucidColors.Highlight) }
            },
            dismissButton = { TextButton(onClick = { editingInstructions = false }) { Text("Cancel", color = LucidColors.Muted) } }
        )
    }

    
    if (legalDocument != null) {
        val isTerms = legalDocument == "terms"
        AlertDialog(
            onDismissRequest = { legalDocument = null },
            containerColor = LucidColors.Surface,
            title = { Text(if (isTerms) "Terms of Service" else "Privacy Policy", color = LucidColors.Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isTerms) "By using LUCID, you agree to use the service lawfully and respectfully. AI responses can be inaccurate, incomplete or outdated. You are responsible for checking important information before relying on it. Do not use LUCID to violate others' rights or applicable laws. Features may change or become unavailable. Access may be limited or suspended to protect the service or its users. These terms should be reviewed and completed with the operator's legal identity and contact details before public release."
                        else "LUCID processes the messages and content you submit to generate AI responses. If you sign in with Google, account and conversation data may be stored to provide chat history and memory features. Guest conversations are handled according to the guest-session design. Do not submit passwords, API keys or other highly sensitive information. Service providers may process request data to deliver inference and other enabled features. You can manage available memories and account data in the app. A complete public privacy notice must identify the operator, legal basis, retention periods, user rights and contact details before release.",
                        color = LucidColors.Muted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = { TextButton(onClick = { legalDocument = null }) { Text("Close", color = LucidColors.Highlight) } }
        )
    }

    if (confirmDeleteMemories) {
        AlertDialog(
            onDismissRequest = { confirmDeleteMemories = false },
            containerColor = LucidColors.Surface,
            title = { Text("Delete saved memories?", color = LucidColors.Ink) },
            text = { Text("This permanently deletes the memories saved to your LUCID account.", color = LucidColors.Muted) },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteMemories(); confirmDeleteMemories = false }) {
                    Text("Delete", color = LucidColors.Danger)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteMemories = false }) { Text("Cancel", color = LucidColors.Muted) } }
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(LucidColors.Surface, RoundedCornerShape(17.dp)).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Text(title, color = LucidColors.Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.25.sp)
        content()
    }
}

@Composable
private fun SettingsRow(
    title: String,
    description: String,
    trailing: String? = null,
    enabled: Boolean = true,
    danger: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = if (danger) LucidColors.Danger else if (enabled) LucidColors.Ink else LucidColors.Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(description, color = LucidColors.Muted, fontSize = 10.sp, lineHeight = 15.sp)
        }
        if (trailing != null) Text(trailing, color = LucidColors.Muted, fontSize = 11.sp)
        if (onClick != null) Text("›", color = LucidColors.Muted, fontSize = 22.sp)
    }
}

@Composable
private fun SettingsSwitch(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = LucidColors.Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(description, color = LucidColors.Muted, fontSize = 10.sp, lineHeight = 15.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = LucidColors.Ember, uncheckedThumbColor = LucidColors.Muted, uncheckedTrackColor = LucidColors.SurfaceHigh)
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(color = LucidColors.Border.copy(alpha = .8f))
}
