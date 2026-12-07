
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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import android.content.Context
import androidx.compose.ui.platform.LocalContext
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

@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onGoogleSignIn: suspend () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val messages by viewModel.messages.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val error by viewModel.error.collectAsState()
    val conversations by viewModel.conversations.collectAsState()
    val currentConversationId by viewModel.currentConversationId.collectAsState()
    val authState by viewModel.authState.collectAsState()
    val account by viewModel.account.collectAsState()
    val webSearch by viewModel.webSearch.collectAsState()
    val thinkingMode by viewModel.thinkingMode.collectAsState()
    val fennRoom by viewModel.fennRoom.collectAsState()
    val roomLoading by viewModel.roomLoading.collectAsState()
    val roomError by viewModel.roomError.collectAsState()
    val roomHistory by viewModel.roomHistory.collectAsState()

    var input by remember { mutableStateOf("") }
    var showOwnerMode by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var workspaceNotice by remember { mutableStateOf<String?>(null) }
    var showProviderIntro by remember {
        mutableStateOf(!context.getSharedPreferences("lucid_app_preferences", Context.MODE_PRIVATE).getBoolean("provider_intro_seen", false))
    }
    fun dismissProviderIntro() {
        context.getSharedPreferences("lucid_app_preferences", Context.MODE_PRIVATE).edit().putBoolean("provider_intro_seen", true).apply()
        showProviderIntro = false
    }
    if (showProviderIntro) {
        AlertDialog(
            onDismissRequest = { dismissProviderIntro() },
            containerColor = FennColors.Surface,
            title = { Row(verticalAlignment = Alignment.CenterVertically) {
                FennLogo(logoSize = 31.dp, fontSize = 18.sp)
                Spacer(Modifier.width(10.dp))
                Text("LUCID", color = FennColors.Ink, fontWeight = FontWeight.SemiBold)
            } },
            text = { Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Intelligence without limits.", color = FennColors.Muted, fontSize = 13.sp)
                Text("Powered by NVIDIA API", color = FennColors.Highlight, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Built to think. Designed to help.", color = FennColors.Muted, fontSize = 12.sp)
            } },
            confirmButton = { TextButton(onClick = { dismissProviderIntro() }) { Text("Continue", color = FennColors.Highlight) } }
        )
    }
    if (workspaceNotice != null) {
        AlertDialog(
            onDismissRequest = { workspaceNotice = null },
            containerColor = FennColors.Surface,
            title = { Text(workspaceNotice!!.substringBefore(":"), color = FennColors.Ink) },
            text = { Text(workspaceNotice!!.substringAfter(":", ""), color = FennColors.Muted) },
            confirmButton = { TextButton(onClick = { workspaceNotice = null }) { Text("Close", color = FennColors.Highlight) } }
        )
    }
    if (showSettings) {
        LucidSettingsScreen(viewModel, authState, onBack = { showSettings = false }, onSignOut = {
            showSettings = false
            onSignOut()
        })
        return
    }
    var showVoiceMode by remember { mutableStateOf(false) }
    var showFennRoom by remember { mutableStateOf(false) }
    var historyCategory by remember { mutableStateOf("Chats") }
    var signingIn by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<String?>(null) }
    var thinkingMenuExpanded by remember { mutableStateOf(false) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        selectedImageUri = uri
    }

    val listState = rememberLazyListState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Scroll when a new message arrives and only occasionally while a long
    // answer grows. Avoid triggering a full scroll/layout pass for every update.
    val visibleTextLength = messages.lastOrNull()?.text?.length ?: 0
    LaunchedEffect(messages.size, visibleTextLength / 320, loading) {
        if (messages.isNotEmpty()) {
            val targetIndex = if (loading && messages.last().isUser) {
                messages.size
            } else {
                messages.lastIndex
            }
            val lastVisibleIndex = listState.layoutInfo.totalItemsCount - 1
            if (targetIndex >= 0 && lastVisibleIndex >= 0) {
                listState.scrollToItem(targetIndex.coerceAtMost(lastVisibleIndex))
            }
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
                    "lucid",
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
                                color = FennColors.Highlight,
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wideLayout = maxWidth >= 700.dp
        Row(modifier = Modifier.fillMaxSize()) {
            // The permanent sidebar is for tablet/desktop widths only.
            // Phones use the full canvas and the existing slide-out history drawer.
            if (wideLayout) {
                RiftSidebar(
                    compact = false,
                    conversations = conversations,
                    currentConversationId = currentConversationId,
                    accountName = account?.name ?: if (authState == FennAuthState.GUEST) "Guest account" else "Your account",
                    onNewChat = { viewModel.clearChat(); input = "" },
                    onOpenChats = {
                        if (authState == FennAuthState.GOOGLE) viewModel.loadConversations()
                        viewModel.loadRoomHistory()
                        scope.launch { drawerState.open() }
                    },
                    onOpenRooms = { showFennRoom = true },
                    onOpenSettings = { showSettings = true }
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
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

                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            scope.launch { drawerState.close() }
                            showSettings = true
                        }.padding(horizontal = 22.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("⚙", color = FennColors.Muted, fontSize = 17.sp)
                        Spacer(Modifier.width(12.dp))
                        Text("Settings", color = FennColors.Ink, fontSize = 13.sp)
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
                .padding(horizontal = if (wideLayout) 42.dp else 20.dp)
        ) {
            // Rift workspace header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 13.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    FennLogo(logoSize = 29.dp, fontSize = 18.sp)
                    Text("LUCID", color = FennColors.Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.1.sp)
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = {
                        if (authState == FennAuthState.GOOGLE) viewModel.loadConversations()
                        viewModel.loadRoomHistory()
                        scope.launch { drawerState.open() }
                    }
                ) {
                    Icon(
                        Icons.Default.Menu,
                        contentDescription = "Conversations",
                        tint = FennColors.Muted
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
                        contentDescription = "New conversation",
                        tint = FennColors.Ink
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(top = 0.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 105.dp, bottom = 12.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                "Good evening.",
                                color = FennColors.Ink,
                                fontSize = 35.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-1.5).sp,
                                textAlign = TextAlign.Start
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "What are we working on today?",
                                color = FennColors.Muted,
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                textAlign = TextAlign.Start
                            )
                        }
                    }
                }

                items(messages) { message ->
                    MessageBubble(message)
                }

                if (loading && (messages.isEmpty() || messages.last().isUser)) {
                    item(key = "lucid_thinking") {
                        FennAIThinking(
                            cubeSize = 26.dp,
                            name = "LUCID",
                            message = if (webSearch) " is searching the web..." else " is thinking..."
                        )
                    }
                }

                if (error != null) {
                    item(key = "lucid_error") {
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

            // Composer is the primary action, with tools in its lower row.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp)
            ) {
                val canSend = (input.isNotBlank() || selectedImageUri != null) && !loading

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FennColors.Surface, RoundedCornerShape(20.dp))
                        .border(1.dp, FennColors.Border, RoundedCornerShape(20.dp))
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                ) {
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 42.dp)
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        textStyle = TextStyle(
                            color = FennColors.Ink,
                            fontSize = 14.sp,
                            lineHeight = 21.sp
                        ),
                        cursorBrush = SolidColor(FennColors.Ember),
                        decorationBox = { innerTextField ->
                            Box {
                                if (input.isEmpty()) {
                                    Text(
                                        "Ask Lucid anything...",
                                        color = FennColors.Muted,
                                        fontSize = 14.sp
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )

                    if (selectedImageUri != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("▧", color = FennColors.Ember, fontSize = 17.sp)
                            Spacer(Modifier.width(7.dp))
                            Text(
                                "Photo attached",
                                color = FennColors.Ink,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { selectedImageUri = null },
                                enabled = !loading,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove photo",
                                    tint = FennColors.Muted,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            Row(
                                modifier = Modifier
                                    .background(
                                        FennColors.SurfaceHigh.copy(alpha = 0.72f),
                                        RoundedCornerShape(11.dp)
                                    )
                                    .clickable(enabled = !loading) {
                                        thinkingMenuExpanded = true
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    thinkingMode.symbol,
                                    color = FennColors.Ember,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    "${thinkingMode.label} thinking",
                                    color = FennColors.Ink,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(Modifier.width(5.dp))
                                Text("⌄", color = FennColors.Muted, fontSize = 12.sp)
                            }

                            DropdownMenu(
                                expanded = thinkingMenuExpanded,
                                onDismissRequest = { thinkingMenuExpanded = false },
                                containerColor = FennColors.SurfaceHigh
                            ) {
                                FennThinkingMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        mode.symbol,
                                                        color = FennColors.Ember,
                                                        fontSize = 16.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Spacer(Modifier.width(9.dp))
                                                    Text(
                                                        "${mode.label} thinking",
                                                        color = FennColors.Ink,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                Text(
                                                    mode.description,
                                                    color = FennColors.Muted,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        },
                                        onClick = {
                                            viewModel.setThinkingMode(mode)
                                            thinkingMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.weight(1f))
                        Text(
                            "REASONING",
                            color = FennColors.Muted.copy(alpha = 0.55f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 3.dp, end = 2.dp, top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                viewModel.clearChat()
                                input = ""
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "New conversation",
                                tint = FennColors.Muted,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        if (authState == FennAuthState.GOOGLE) {
                            IconButton(
                                onClick = {
                                    if (!loading) {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(
                                                ActivityResultContracts.PickVisualMedia.ImageOnly
                                            )
                                        )
                                    }
                                },
                                enabled = !loading,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Text("▧", color = FennColors.Muted, fontSize = 20.sp)
                            }
                        }

                        IconButton(
                            onClick = { viewModel.setWebSearch(!webSearch) },
                            enabled = !loading,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Text(
                                "◎",
                                color = if (webSearch) FennColors.Ember else FennColors.Muted,
                                fontSize = 23.sp
                            )
                        }

                        IconButton(
                            onClick = { showVoiceMode = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            MicIcon(color = FennColors.Muted, iconSize = 19.dp)
                        }

                        Spacer(Modifier.weight(1f))

                        if (webSearch) {
                            Text(
                                "WEB ON",
                                color = FennColors.Ember,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(end = 9.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                if (canSend) {
                                    viewModel.askAI(input.trim(), selectedImageUri)
                                    input = ""
                                    selectedImageUri = null
                                }
                            },
                            enabled = canSend,
                            modifier = Modifier
                                .size(39.dp)
                                .background(
                                    if (canSend) FennColors.Ember else FennColors.SurfaceHigh,
                                    CircleShape
                                )
                        ) {
                            Icon(
                                Icons.Default.Send,
                                contentDescription = "Send message",
                                tint = if (canSend) FennColors.OnAccent else FennColors.Muted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Text(
                    "LUCID can make mistakes. Check important information.",
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 5.dp),
                    color = FennColors.Muted.copy(alpha = 0.55f),
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 5.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LucidBottomItem("◉", "Chat", true) { }
                    LucidBottomItem("▦", "Projects", false) { workspaceNotice = "Projects:Project workspaces are not available in this build yet." }
                    LucidBottomItem("◇", "Saved", false) { workspaceNotice = "Saved:Saved items are not available in this build yet." }
                    LucidBottomItem("⚙", "Settings", false) { showSettings = true }
                }
            }


        }
                }
            }
        }
    }
}

@Composable
private fun LucidBottomItem(
    symbol: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 9.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(symbol, color = if (selected) FennColors.Highlight else FennColors.Muted, fontSize = 18.sp)
        Text(label, color = if (selected) FennColors.Ink else FennColors.Muted, fontSize = 10.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun RiftSidebar(
    compact: Boolean,
    conversations: List<SavedConversation>,
    currentConversationId: String?,
    accountName: String,
    onNewChat: () -> Unit,
    onOpenChats: () -> Unit,
    onOpenRooms: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier.width(if (compact) 68.dp else 252.dp).fillMaxHeight()
            .background(FennColors.Surface)
            .border(1.dp, FennColors.Border)
            .padding(horizontal = if (compact) 7.dp else 15.dp, vertical = 18.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(bottom = 25.dp)) {
            FennLogo(logoSize = 31.dp, fontSize = 20.sp)
            if (!compact) {
                Spacer(Modifier.height(8.dp))
                Text("LUCID", color = FennColors.Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.8).sp)
            }
        }
        Button(
            onClick = onNewChat,
            modifier = Modifier.fillMaxWidth().height(46.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = FennColors.Ember, contentColor = FennColors.OnAccent)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            if (!compact) {
                Spacer(Modifier.width(8.dp))
                Text("New chat", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(9.dp))
        SidebarAction("⌕", "Search", onOpenChats, compact = compact)
        Spacer(Modifier.height(if (compact) 13.dp else 25.dp))
        if (!compact) Text("YOUR SPACE", color = FennColors.Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp, modifier = Modifier.padding(start = 9.dp, bottom = 8.dp))
        SidebarAction("▤", "Chats", onOpenChats, selected = true, compact = compact)
        SidebarAction("▧", "Projects", {}, subdued = true, compact = compact)
        SidebarAction("◇", "Saved", {}, subdued = true, compact = compact)
        Spacer(Modifier.height(if (compact) 13.dp else 24.dp))
        if (!compact) Text("RECENT", color = FennColors.Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp, modifier = Modifier.padding(start = 9.dp, bottom = 8.dp))
        if (conversations.isEmpty()) {
            if (!compact) Text("Your recent chats will appear here.", color = FennColors.Muted, fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp))
        } else {
            conversations.take(8).forEach { conversation ->
                SidebarAction("·", conversation.title.ifBlank { "New conversation" }, onOpenChats, selected = currentConversationId == conversation.id, compact = compact)
            }
        }
        Spacer(Modifier.weight(1f))
        HorizontalDivider(color = FennColors.Border)
        Spacer(Modifier.height(13.dp))
        SidebarAction("⚙", "Settings", onOpenSettings, compact = compact)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = if (compact) Arrangement.Center else Arrangement.Start, modifier = Modifier.fillMaxWidth().padding(horizontal = if (compact) 0.dp else 8.dp, vertical = 9.dp)) {
            Box(Modifier.size(30.dp).background(FennColors.SurfaceHigh, CircleShape), contentAlignment = Alignment.Center) {
                Text(accountName.take(1).uppercase(), color = FennColors.Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            if (!compact) {
                Spacer(Modifier.width(9.dp))
                Text(accountName, color = FennColors.Ink, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SidebarAction(
    symbol: String,
    label: String,
    onClick: () -> Unit,
    selected: Boolean = false,
    subdued: Boolean = false,
    compact: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)
            .background(if (selected) FennColors.SurfaceHigh else Color.Transparent, RoundedCornerShape(9.dp))
            .clickable(enabled = !subdued, onClick = onClick)
            .padding(horizontal = if (compact) 0.dp else 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (compact) Arrangement.Center else Arrangement.Start
    ) {
        Text(symbol, color = if (selected) FennColors.Ember else FennColors.Muted, fontSize = 17.sp, modifier = if (compact) Modifier else Modifier.width(22.dp))
        if (!compact) Text(label, color = if (subdued) FennColors.Muted.copy(alpha = 0.62f) else FennColors.Ink, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    val isWeb = text == "LUCID Web"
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
private fun Modifier.fennDotGradientBackground(): Modifier = this
