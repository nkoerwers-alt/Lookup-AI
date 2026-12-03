
package com.lookupai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.exp
import kotlin.math.sqrt

private val SuggestionPrompts = listOf(
    "Explain something simply",
    "Help me write a message",
    "Brainstorm ideas with me",
    "Plan my day"
)

@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onGoogleSignIn: suspend () -> Unit,
    onSignOut: () -> Unit
) {
    val messages by viewModel.messages.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val error by viewModel.error.collectAsState()
    val conversations by viewModel.conversations.collectAsState()
    val currentConversationId by viewModel.currentConversationId.collectAsState()
    val authState by viewModel.authState.collectAsState()
    val account by viewModel.account.collectAsState()
    val webSearch by viewModel.webSearch.collectAsState()
    val fennRoom by viewModel.fennRoom.collectAsState()
    val roomLoading by viewModel.roomLoading.collectAsState()
    val roomError by viewModel.roomError.collectAsState()
    val roomHistory by viewModel.roomHistory.collectAsState()

    var input by remember { mutableStateOf("") }
    var showOwnerMode by remember { mutableStateOf(false) }
    var showVoiceMode by remember { mutableStateOf(false) }
    var showFennRoom by remember { mutableStateOf(false) }
    var historyCategory by remember { mutableStateOf("Chats") }
    var signingIn by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(messages.size, loading) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(
                if (loading) messages.size else messages.lastIndex
            )
        }
    }

    if (showOwnerMode) {
        OwnerMode(onClose = { showOwnerMode = false })
        return
    }

    if (showVoiceMode) {
        FennVoiceMode(
            viewModel = viewModel,
            onClose = { showVoiceMode = false }
        )
        return
    }

    if (showFennRoom || fennRoom != null) {
        FennRoomScreen(
            isGoogleSignedIn = authState == FennAuthState.GOOGLE,
            room = fennRoom,
            loading = roomLoading,
            error = roomError,
            onBack = {
                if (fennRoom != null) viewModel.leaveFennRoom { showFennRoom = false }
                else showFennRoom = false
            },
            onCreateRoom = { viewModel.createFennRoom() },
            onJoinRoom = { roomCode -> viewModel.joinFennRoom(roomCode) },
            onSendMessage = { text -> viewModel.sendFennRoomMessage(text) },
            onLeaveRoom = { viewModel.leaveFennRoom { showFennRoom = false } }
        )
        return
    }

    if (authState == FennAuthState.SIGNED_OUT) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(FennColors.Background)
                .fennDotGradientBackground()
                .padding(horizontal = 25.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 430.dp),
                horizontalAlignment = Alignment.Start
            ) {
                FennLogo(logoSize = 54.dp, fontSize = 35.sp)

                Spacer(Modifier.height(27.dp))

                Text(
                    "fenn",
                    color = FennColors.Ink,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.8).sp
                )

                Text(
                    "A little space to think.",
                    color = FennColors.Muted,
                    fontSize = 15.sp,
                    letterSpacing = 0.1.sp
                )

                Spacer(Modifier.height(35.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            FennColors.Surface.copy(alpha = 0.88f),
                            RoundedCornerShape(25.dp)
                        )
                        .border(
                            1.dp,
                            FennColors.Border.copy(alpha = 0.9f),
                            RoundedCornerShape(25.dp)
                        )
                        .padding(17.dp)
                ) {
                    Button(
                        onClick = {
                            if (!signingIn) {
                                signingIn = true
                                loginError = null
                                scope.launch {
                                    try {
                                        onGoogleSignIn()
                                    } catch (e: Exception) {
                                        loginError =
                                            e.message ?: "Google sign-in failed."
                                    } finally {
                                        signingIn = false
                                    }
                                }
                            }
                        },
                        enabled = !signingIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FennColors.Ink,
                            contentColor = Color(0xFF171412),
                            disabledContainerColor = FennColors.SurfaceHigh,
                            disabledContentColor = FennColors.Muted
                        )
                    ) {
                        if (signingIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(19.dp),
                                color = FennColors.Ember,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                "Continue with Google",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(11.dp))

                    OutlinedButton(
                        onClick = { viewModel.continueAsGuest() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, FennColors.Border),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = FennColors.Ink
                        )
                    ) {
                        Text(
                            "Continue as Guest",
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                    }

                    if (loginError != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            loginError.orEmpty(),
                            color = FennColors.Danger,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }

                Spacer(Modifier.height(19.dp))

                Text(
                    "Google accounts save your conversations and memories. Guest chats are temporary and are not saved to your account.",
                    color = FennColors.Muted,
                    fontSize = 11.sp,
                    lineHeight = 17.sp
                )

                Spacer(Modifier.height(28.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(FennColors.Border)
                    )
                    Text(
                        "  OWNER ACCESS  ",
                        color = FennColors.Muted.copy(alpha = 0.75f),
                        fontSize = 9.sp,
                        letterSpacing = 1.5.sp
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(FennColors.Border)
                    )
                }

                Spacer(Modifier.height(13.dp))

                OutlinedButton(
                    onClick = { showOwnerMode = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(47.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, FennColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = FennColors.Muted
                    )
                ) {
                    Text("Owner login", fontSize = 13.sp)
                }
            }
        }
        return
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.72f),
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 340.dp),
                drawerContainerColor = FennColors.Background,
                drawerContentColor = FennColors.Ink,
                drawerShape = RoundedCornerShape(
                    topEnd = 25.dp,
                    bottomEnd = 25.dp
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(FennColors.Background)
                        .fennDotGradientBackground()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 23.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (authState == FennAuthState.GUEST) "GUEST MODE" else "YOUR SPACE",
                                color = FennColors.Muted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.9.sp
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                if (authState == FennAuthState.GUEST) "Temporary chat" else "Conversations",
                                color = FennColors.Ink,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.7).sp
                            )
                        }

                        IconButton(
                            onClick = { scope.launch { drawerState.close() } }
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close menu",
                                tint = FennColors.Muted
                            )
                        }
                    }

                    Button(
                        onClick = {
                            viewModel.clearChat()
                            input = ""
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(51.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FennColors.Ink,
                            contentColor = Color(0xFF171412)
                        )
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(9.dp))
                        Text("New conversation", fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(Modifier.height(24.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Chats", "Rooms").forEach { category ->
                            NavigationDrawerItem(
                                label = { Text(category, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) },
                                selected = historyCategory == category,
                                onClick = { historyCategory = category },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(13.dp),
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = FennColors.SurfaceHigh,
                                    selectedTextColor = FennColors.Ink,
                                    unselectedTextColor = FennColors.Muted,
                                    selectedIconColor = FennColors.Ember
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    if (historyCategory == "Chats") {
                        if (authState == FennAuthState.GUEST) {
                            Text(
                                "Guest conversations are temporary and won't appear in saved history.",
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                                color = FennColors.Muted,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                            Spacer(Modifier.weight(1f))
                        } else {
                            Text(
                                "RECENT CHATS",
                                modifier = Modifier.padding(horizontal = 20.dp),
                                color = FennColors.Muted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.8.sp
                            )

                            Spacer(Modifier.height(10.dp))

                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (conversations.isEmpty()) {
                                    item {
                                        Text(
                                            "Your conversations will appear here.",
                                            modifier = Modifier.padding(12.dp),
                                            color = FennColors.Muted,
                                            fontSize = 13.sp
                                        )
                                    }
                                }

                                items(items = conversations, key = { it.id }) { conversation ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        NavigationDrawerItem(
                                            label = {
                                                Text(
                                                    conversation.title.ifBlank { "New conversation" },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontSize = 13.sp
                                                )
                                            },
                                            selected = currentConversationId == conversation.id,
                                            onClick = {
                                                viewModel.openConversation(conversation.id)
                                                input = ""
                                                scope.launch { drawerState.close() }
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(13.dp),
                                            colors = NavigationDrawerItemDefaults.colors(
                                                selectedContainerColor = FennColors.SurfaceHigh,
                                                selectedTextColor = FennColors.Ink,
                                                unselectedTextColor = FennColors.Muted,
                                                selectedIconColor = FennColors.Ember
                                            )
                                        )

                                        IconButton(onClick = { viewModel.deleteConversation(conversation.id) }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete conversation",
                                                tint = FennColors.Muted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            "SHARED AI ROOMS",
                            modifier = Modifier.padding(horizontal = 20.dp),
                            color = FennColors.Muted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.8.sp
                        )

                        Spacer(Modifier.height(10.dp))

                        if (roomHistory.isEmpty()) {
                            Text(
                                "Your rooms will be saved here. You can create up to 2 active rooms.",
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                                color = FennColors.Muted,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        } else {
                            roomHistory.forEach { savedRoom ->
                                NavigationDrawerItem(
                                    label = {
                                        Column {
                                            Text(
                                                "Room ${savedRoom.code}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                if (savedRoom.isCreator) "Created by you" else "Joined room",
                                                fontSize = 11.sp,
                                                color = FennColors.Muted
                                            )
                                        }
                                    },
                                    selected = fennRoom?.code == savedRoom.code,
                                    onClick = {
                                        if (fennRoom?.code != savedRoom.code) {
                                            viewModel.openFennRoom(savedRoom.code)
                                        }
                                        showFennRoom = true
                                        scope.launch { drawerState.close() }
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    shape = RoundedCornerShape(13.dp),
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = FennColors.SurfaceHigh,
                                        selectedTextColor = FennColors.Ink,
                                        unselectedContainerColor = FennColors.Surface,
                                        unselectedTextColor = FennColors.Ink
                                    )
                                )
                            }
                        }

                        Button(
                            onClick = {
                                showFennRoom = true
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).height(49.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FennColors.SurfaceHigh,
                                contentColor = FennColors.Ink
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (fennRoom != null) "Open room" else "Create or join a room")
                        }

                        Spacer(Modifier.weight(1f))
                    }

                    HorizontalDivider(
                        color = FennColors.Border,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    if (authState == FennAuthState.GOOGLE) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 15.dp)
                        ) {
                            Text(
                                account?.name?.ifBlank { "Google account" } ?: "Google account",
                                color = FennColors.Ink,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                account?.email ?: "",
                                color = FennColors.Muted,
                                fontSize = 12.sp
                            )

                            Spacer(Modifier.height(11.dp))

                            OutlinedButton(
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    onSignOut()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(13.dp),
                                border = BorderStroke(1.dp, FennColors.Border),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = FennColors.Ink
                                )
                            ) {
                                Text("Sign out")
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    drawerState.close()
                                    onSignOut()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            shape = RoundedCornerShape(13.dp),
                            border = BorderStroke(1.dp, FennColors.Border),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = FennColors.Ink
                            )
                        ) {
                            Text("Exit guest mode")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                drawerState.close()
                                showOwnerMode = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, FennColors.Border),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = FennColors.Muted
                        )
                    ) {
                        Text("Log in as owner", fontSize = 13.sp)
                    }

                    Spacer(Modifier.height(14.dp))
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(FennColors.Background)
                .fennDotGradientBackground()
                .padding(horizontal = 17.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (authState == FennAuthState.GOOGLE) {
                            viewModel.loadConversations()
                        }
                        viewModel.loadRoomHistory()
                        scope.launch { drawerState.open() }
                    }
                ) {
                    Icon(
                        Icons.Default.Menu,
                        contentDescription = "Chat menu",
                        tint = FennColors.Ink
                    )
                }

                Spacer(Modifier.width(3.dp))
                FennLogo(logoSize = 34.dp, fontSize = 22.sp)
                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "fenn",
                        color = FennColors.Ink,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.8).sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(5.dp)
                                .background(FennColors.Ember, CircleShape)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (authState == FennAuthState.GUEST) "Guest mode" else "A little space to think",
                            color = FennColors.Muted,
                            fontSize = 10.sp
                        )
                    }
                }

                IconButton(onClick = { showVoiceMode = true }) {
                    MicIcon(color = FennColors.Ink, iconSize = 22.dp)
                }

                // Fenn Room button
                IconButton(onClick = { showFennRoom = true }) {
                    Text(
                        text = "◎",
                        color = FennColors.Ember,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                IconButton(
                    onClick = {
                        viewModel.clearChat()
                        input = ""
                    }
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "New chat",
                        tint = FennColors.Ink
                    )
                }
            }

            HorizontalDivider(color = FennColors.Border.copy(alpha = 0.8f))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(top = 22.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 35.dp, bottom = 10.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                "A LITTLE SPACE TO THINK",
                                color = FennColors.Muted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.1.sp
                            )

                            Spacer(Modifier.height(17.dp))

                            Text(
                                "What's on\nyour mind?",
                                color = FennColors.Ink,
                                fontSize = 41.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 45.sp,
                                letterSpacing = (-1.7).sp
                            )

                            Spacer(Modifier.height(13.dp))

                            Text(
                                "Ideas, questions, problems.\nStart anywhere.",
                                color = FennColors.Muted,
                                fontSize = 14.sp,
                                lineHeight = 22.sp
                            )

                            Spacer(Modifier.height(27.dp))

                            Text(
                                "TRY ASKING",
                                color = FennColors.Muted,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.8.sp
                            )

                            Spacer(Modifier.height(11.dp))

                            SuggestionPrompts.forEachIndexed { index, prompt ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                        .background(
                                            FennColors.Surface.copy(alpha = 0.88f),
                                            RoundedCornerShape(15.dp)
                                        )
                                        .border(
                                            1.dp,
                                            FennColors.Border.copy(alpha = 0.85f),
                                            RoundedCornerShape(15.dp)
                                        )
                                        .clickable(enabled = !loading) {
                                            viewModel.askAI(prompt)
                                        }
                                        .padding(horizontal = 15.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        Modifier
                                            .size(6.dp)
                                            .background(
                                                if (index == 0) FennColors.Ember
                                                else FennColors.Muted.copy(alpha = 0.55f),
                                                CircleShape
                                            )
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        prompt,
                                        color = FennColors.Ink,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "↗",
                                        color = FennColors.Muted,
                                        fontSize = 16.sp
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(6.dp)
                                        .background(FennColors.Ember, CircleShape)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "READY WHEN YOU ARE",
                                    color = FennColors.Muted,
                                    fontSize = 9.sp,
                                    letterSpacing = 1.6.sp
                                )
                            }
                        }
                    }
                }

                items(messages) { message ->
                    MessageBubble(message)
                }

                if (loading) {
                    item(key = "fenn_thinking") {
                        FennAIThinking(
                            cubeSize = 29.dp,
                            name = "fenn",
                            message = if (webSearch) " is searching the web..." else " is thinking..."
                        )
                    }
                }

                if (error != null) {
                    item(key = "fenn_error") {
                        Text(
                            error.orEmpty(),
                            color = FennColors.Danger,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    FennColors.Danger.copy(alpha = 0.07f),
                                    RoundedCornerShape(12.dp)
                                )
                                .border(
                                    1.dp,
                                    FennColors.Danger.copy(alpha = 0.2f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(12.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 7.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModeButton(
                        text = "Normal Chat",
                        selected = !webSearch,
                        enabled = !loading,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setWebSearch(false) }
                    )

                    ModeButton(
                        text = "Fenn Web",
                        selected = webSearch,
                        enabled = !loading,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.setWebSearch(true) }
                    )
                }

                val canSend = input.isNotBlank() && !loading

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            FennColors.Surface.copy(alpha = 0.96f),
                            RoundedCornerShape(22.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = if (input.isNotBlank()) {
                                FennColors.Ember.copy(alpha = 0.58f)
                            } else {
                                FennColors.Border
                            },
                            shape = RoundedCornerShape(22.dp)
                        )
                        .padding(start = 7.dp, end = 7.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 11.dp, vertical = 12.dp),
                        textStyle = TextStyle(
                            color = FennColors.Ink,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        ),
                        cursorBrush = SolidColor(FennColors.Ember),
                        decorationBox = { innerTextField ->
                            Box {
                                if (input.isEmpty()) {
                                    Text(
                                        "Message Fenn...",
                                        color = FennColors.Muted,
                                        fontSize = 14.sp
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )

                    IconButton(
                        onClick = {
                            if (canSend) {
                                viewModel.askAI(input.trim())
                                input = ""
                            }
                        },
                        enabled = canSend,
                        modifier = Modifier
                            .size(43.dp)
                            .background(
                                brush = if (canSend) {
                                    Brush.linearGradient(
                                        listOf(FennColors.Ember, FennColors.Amber)
                                    )
                                } else {
                                    SolidColor(FennColors.SurfaceHigh)
                                },
                                shape = CircleShape
                            )
                    ) {
                        Icon(
                            Icons.Default.Send,
                            contentDescription = "Send message",
                            tint = if (canSend) FennColors.OnAccent else FennColors.Muted,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Text(
                    "Fenn can make mistakes. Check important information.",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 9.dp, bottom = 7.dp),
                    color = FennColors.Muted.copy(alpha = 0.62f),
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ModeButton(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isWeb = text == "Fenn Web"
    val backgroundColor = when {
        selected && isWeb -> FennColors.Ember
        selected -> FennColors.SurfaceHigh
        else -> FennColors.Surface.copy(alpha = 0.8f)
    }
    val contentColor = if (selected && isWeb) FennColors.OnAccent else FennColors.Ink

    Box(
        modifier = modifier
            .height(41.dp)
            .background(backgroundColor, RoundedCornerShape(13.dp))
            .border(
                width = 1.dp,
                color = if (selected) FennColors.Ember.copy(alpha = 0.5f)
                else FennColors.Border.copy(alpha = 0.85f),
                shape = RoundedCornerShape(13.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) contentColor else FennColors.Muted,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

/**
 * Fenn's signature dotted atmosphere.
 * The center has a faint warm glow, while the dots fade naturally toward the edges.
 */
private fun Modifier.fennDotGradientBackground(): Modifier = drawBehind {
    val center = androidx.compose.ui.geometry.Offset(
        x = size.width * 0.72f,
        y = size.height * 0.22f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                FennColors.Ember.copy(alpha = 0.055f),
                Color.Transparent
            ),
            center = center,
            radius = size.maxDimension * 0.72f
        ),
        radius = size.maxDimension * 0.72f,
        center = center
    )

    val spacing = 9.dp.toPx()
    val dotRadius = 0.55.dp.toPx()
    val centerX = size.width / 2f
    val centerY = size.height / 2f
    val maxDistance = sqrt(centerX * centerX + centerY * centerY).coerceAtLeast(1f)

    var y = spacing / 2f
    while (y < size.height) {
        var x = spacing / 2f
        while (x < size.width) {
            val dx = x - centerX
            val dy = y - centerY
            val distance = sqrt(dx * dx + dy * dy) / maxDistance
            val fade = (1f - distance).coerceIn(0f, 1f)
            val alpha = 0.014f + 0.13f * exp(-distance * 3.2f) * fade * fade

            drawCircle(
                color = Color(0xFFB8B8B8).copy(alpha = alpha),
                radius = dotRadius,
                center = androidx.compose.ui.geometry.Offset(x, y)
            )
            x += spacing
        }
        y += spacing
    }
}
