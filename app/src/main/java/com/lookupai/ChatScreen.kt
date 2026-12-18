
package com.lookupai

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Calendar

private data class FennQuickAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

private enum class FennTab(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    Chat("Chat", FennIcons.Chat, FennIcons.ChatFilled),
    Projects("Projects", FennIcons.Folder, FennIcons.FolderFilled),
    Saved("Saved", FennIcons.Bookmark, FennIcons.BookmarkFilled),
    Settings("Settings", androidx.compose.material.icons.Icons.Default.Settings, androidx.compose.material.icons.Icons.Default.Settings)
}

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
    val webUsage by viewModel.webUsage.collectAsState()
    val aiUsage by viewModel.aiUsage.collectAsState()
    val guestMessagesRemaining by viewModel.guestMessagesRemaining.collectAsState()
    val thinkingMode by viewModel.thinkingMode.collectAsState()

    val context = LocalContext.current
    var appearance by remember { mutableStateOf(FennAppearanceStore.load(context)) }
    var input by remember { mutableStateOf("") }
    var showOwnerMode by remember { mutableStateOf(false) }
    var showVoiceMode by remember { mutableStateOf(false) }
    var showFennRoom by remember { mutableStateOf(false) }
    var showAppearance by remember { mutableStateOf(false) }
    var signingIn by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf<String?>(null) }
    var tab by rememberSaveable { mutableStateOf(FennTab.Chat) }

    val listState = rememberLazyListState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

            FennTheme(
            darkTheme = when (appearance.theme) {
                "Light" -> false
                "System" -> isSystemInDarkTheme()
                else -> true
            },
            accent = appearance.accentColor
        ) {
            val palette = LocalFennPalette.current

            // Follow a new message only when the reader is already at the end.
            // If the reader scrolled up to read, the list stays where it is.
            LaunchedEffect(messages.size, loading) {
                if (messages.isEmpty()) return@LaunchedEffect

                val info = listState.layoutInfo
                val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                val atBottom = lastVisible >= info.totalItemsCount - 2

                if (atBottom) {
                    listState.animateScrollToItem(
                        if (loading) messages.size else messages.lastIndex
                    )
                }
            }

        if (showOwnerMode) {
            OwnerMode(onClose = { showOwnerMode = false })
            return@FennTheme
        }

        if (showVoiceMode) {
            FennVoiceMode(
                viewModel = viewModel,
                onClose = { showVoiceMode = false }
            )
            return@FennTheme
        }

        if (showFennRoom) {
            FennRoomScreen(onBack = { showFennRoom = false })
            return@FennTheme
        }

        if (showAppearance) {
            FennAppearanceSettingsScreen(
                onBack = {
                    showAppearance = false
                    appearance = FennAppearanceStore.load(context)
                }
            )
            return@FennTheme
        }

        if (authState == FennAuthState.SIGNED_OUT) {
            SignInScreen(
                signingIn = signingIn,
                loginError = loginError,
                onGoogleSignIn = {
                    if (!signingIn) {
                        signingIn = true
                        loginError = null
                        scope.launch {
                            try {
                                onGoogleSignIn()
                            } catch (e: Exception) {
                                loginError = e.message ?: "Google sign-in failed."
                            } finally {
                                signingIn = false
                            }
                        }
                    }
                },
                onContinueAsGuest = { viewModel.continueAsGuest() },
                onOwnerLogin = { showOwnerMode = true }
            )
            return@FennTheme
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            scrimColor = Color.Black.copy(alpha = 0.6f),
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = 340.dp),
                    drawerContainerColor = palette.background,
                    drawerContentColor = palette.ink,
                    drawerShape = RoundedCornerShape(
                        topEnd = FennRadius.Xl,
                        bottomEnd = FennRadius.Xl
                    )
                ) {
                    FennDrawerContent(
                        authState = authState,
                        account = account,
                        conversations = conversations,
                        currentConversationId = currentConversationId,
                        onClose = { scope.launch { drawerState.close() } },
                        onNewChat = {
                            viewModel.clearChat()
                            input = ""
                            tab = FennTab.Chat
                            scope.launch { drawerState.close() }
                        },
                        onOpenConversation = { id ->
                            viewModel.openConversation(id)
                            input = ""
                            tab = FennTab.Chat
                            scope.launch { drawerState.close() }
                        },
                        onDeleteConversation = { id -> viewModel.deleteConversation(id) },
                        onSignOut = onSignOut,
                        onOwnerLogin = {
                            scope.launch { drawerState.close() }
                            showOwnerMode = true
                        }
                    )
                }
            }
        ) {
            Scaffold(
                containerColor = palette.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    FennBottomBar(
                        tab = tab,
                        onSelect = { selected ->
                            tab = selected
                            if (selected == FennTab.Chat) {
                                input = ""
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(palette.background)
                ) {
                    when (tab) {
                        FennTab.Chat -> ChatTabContent(
                            messages = messages,
                            loading = loading,
                            error = error,
                            webSearch = webSearch,
                            webUsage = webUsage,
                            aiUsage = aiUsage,
                            guestMessagesRemaining = guestMessagesRemaining,
                            authState = authState,
                            input = input,
                            onInputChange = { input = it },
                            listState = listState,
                            onOpenDrawer = {
                                if (authState == FennAuthState.GOOGLE) {
                                    viewModel.loadConversations()
                                }
                                scope.launch { drawerState.open() }
                            },
                            onVoiceMode = { showVoiceMode = true },
                            onFennRoom = { showFennRoom = true },
                            onNewChat = {
                                viewModel.clearChat()
                                input = ""
                            },
                            onSend = { text, imageUri ->
                                viewModel.askAI(text, imageUri)
                                input = ""
                            },
                            thinkingMode = thinkingMode,
                            onThinkingModeChange = { viewModel.setThinkingMode(it) },
                            onSetWebSearch = { viewModel.setWebSearch(it) },
                            appearance = appearance
                        )

                        FennTab.Projects -> PlaceholderTab(
                            title = "Projects",
                            eyebrow = "YOUR WORKSPACE",
                            icon = FennIcons.Folder,
                            headline = "Projects are on the way",
                            body = "Soon you can keep related chats, notes and files together in one calm place.",
                            hint = "For now, start a new chat and Fenn will keep it in your history."
                        )

                        FennTab.Saved -> PlaceholderTab(
                            title = "Saved",
                            eyebrow = "KEPT FOR LATER",
                            icon = FennIcons.Bookmark,
                            headline = "Nothing saved yet",
                            body = "When a reply is worth keeping, save it and it will wait for you here.",
                            hint = "Saved items stay private to your account."
                        )

                        FennTab.Settings -> FennSettingsTab(
                            authState = authState,
                            accountEmail = account?.email,
                            accountName = account?.name,
                            onAppearance = { showAppearance = true },
                            onVoiceMode = { showVoiceMode = true },
                            onFennRoom = { showFennRoom = true },
                            onOwnerLogin = { showOwnerMode = true },
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------
// SIGN IN
// ------------------------------------------------------------

@Composable
private fun SignInScreen(
    signingIn: Boolean,
    loginError: String?,
    onGoogleSignIn: () -> Unit,
    onContinueAsGuest: () -> Unit,
    onOwnerLogin: () -> Unit
) {
    val palette = LocalFennPalette.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .fennGlow(centerX = 0.7f, centerY = 0.15f)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = FennSpace.Xl, vertical = FennSpace.Xl)
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FennLogo(logoSize = 64.dp)

            Spacer(Modifier.height(FennSpace.Xl))

            Text(
                "A little space to think.",
                color = palette.muted,
                style = FennType.Body,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(FennSpace.Xxl))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(18.dp, RoundedCornerShape(FennRadius.Xl), clip = false)
                    .background(palette.surface, RoundedCornerShape(FennRadius.Xl))
                    .border(1.dp, palette.border, RoundedCornerShape(FennRadius.Xl))
                    .padding(FennSpace.Lg),
                verticalArrangement = Arrangement.spacedBy(FennSpace.Md)
            ) {
                Button(
                    onClick = onGoogleSignIn,
                    enabled = !signingIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(FennRadius.Md),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.ink,
                        contentColor = palette.background,
                        disabledContainerColor = palette.surfaceHigh,
                        disabledContentColor = palette.muted
                    )
                ) {
                    if (signingIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = palette.accent,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Continue with Google", style = FennType.BodyStrong)
                    }
                }

                OutlinedButton(
                    onClick = onContinueAsGuest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(FennRadius.Md),
                    border = BorderStroke(1.dp, palette.border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = palette.ink
                    )
                ) {
                    Text("Continue as Guest", style = FennType.BodyStrong)
                }

                if (loginError != null) {
                    Text(
                        loginError,
                        color = palette.danger,
                        style = FennType.Caption
                    )
                }
            }

            Spacer(Modifier.height(FennSpace.Lg))

            Text(
                "Google accounts save your conversations and memories. " +
                    "Guest chats are temporary and are not saved to your account.",
                color = palette.muted,
                style = FennType.Caption,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(FennSpace.Xl))

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.border)
            )

            Spacer(Modifier.height(FennSpace.Lg))

            TextButton(onClick = onOwnerLogin) {
                Text(
                    "Owner login",
                    color = palette.muted,
                    style = FennType.Label
                )
            }
        }
    }
}

// ------------------------------------------------------------
// DRAWER
// ------------------------------------------------------------

@Composable
private fun FennDrawerContent(
    authState: FennAuthState,
    account: FennAccount?,
    conversations: List<SavedConversation>,
    currentConversationId: String,
    onClose: () -> Unit,
    onNewChat: () -> Unit,
    onOpenConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onSignOut: () -> Unit,
    onOwnerLogin: () -> Unit
) {
    val palette = LocalFennPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = FennSpace.Xl,
                    end = FennSpace.Sm,
                    top = FennSpace.Xl,
                    bottom = FennSpace.Lg
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (authState == FennAuthState.GUEST) "GUEST MODE" else "YOUR SPACE",
                    color = palette.muted,
                    style = FennType.Eyebrow
                )
                Spacer(Modifier.height(FennSpace.Xs))
                Text(
                    if (authState == FennAuthState.GUEST) "Temporary chat" else "Conversations",
                    color = palette.ink,
                    style = FennType.TitleLarge
                )
            }

            IconButton(onClick = onClose) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close menu",
                    tint = palette.muted
                )
            }
        }

        Button(
            onClick = onNewChat,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FennSpace.Lg)
                .height(50.dp),
            shape = RoundedCornerShape(FennRadius.Md),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.ink,
                contentColor = palette.background
            )
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(FennSpace.Sm))
            Text("New conversation", style = FennType.BodyStrong)
        }

        Spacer(Modifier.height(FennSpace.Xl))

        if (authState == FennAuthState.GUEST) {
            Text(
                "Guest conversations are temporary and won't appear in saved history.",
                modifier = Modifier.padding(horizontal = FennSpace.Xl, vertical = FennSpace.Sm),
                color = palette.muted,
                style = FennType.Callout
            )
            Spacer(Modifier.weight(1f))
        } else {
            Text(
                "RECENT",
                modifier = Modifier.padding(horizontal = FennSpace.Xl),
                color = palette.muted,
                style = FennType.Eyebrow
            )

            Spacer(Modifier.height(FennSpace.Sm))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = FennSpace.Sm,
                    end = FennSpace.Sm,
                    bottom = FennSpace.Md
                ),
                verticalArrangement = Arrangement.spacedBy(FennSpace.Xs)
            ) {
                if (conversations.isEmpty()) {
                    item {
                        Text(
                            "Your conversations will appear here.",
                            modifier = Modifier.padding(FennSpace.Md),
                            color = palette.muted,
                            style = FennType.Callout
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
                                    style = FennType.Callout
                                )
                            },
                            selected = currentConversationId == conversation.id,
                            onClick = { onOpenConversation(conversation.id) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(FennRadius.Sm),
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = palette.surfaceHigh,
                                selectedTextColor = palette.ink,
                                unselectedTextColor = palette.muted,
                                selectedIconColor = palette.accent
                            )
                        )

                        IconButton(onClick = { onDeleteConversation(conversation.id) }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete conversation",
                                tint = palette.muted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = palette.border, modifier = Modifier.padding(horizontal = FennSpace.Lg))

        if (authState == FennAuthState.GOOGLE) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FennSpace.Lg, vertical = FennSpace.Lg)
            ) {
                Text(
                    account?.name?.ifBlank { "Google account" } ?: "Google account",
                    color = palette.ink,
                    style = FennType.BodyStrong
                )
                Text(
                    account?.email ?: "",
                    color = palette.muted,
                    style = FennType.Caption
                )

                Spacer(Modifier.height(FennSpace.Md))

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(FennRadius.Md),
                    border = BorderStroke(1.dp, palette.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.ink)
                ) {
                    Text("Sign out", style = FennType.Label)
                }
            }
        } else {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = FennSpace.Lg, vertical = FennSpace.Md),
                shape = RoundedCornerShape(FennRadius.Md),
                border = BorderStroke(1.dp, palette.border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.ink)
            ) {
                Text("Exit guest mode", style = FennType.Label)
            }
        }

        TextButton(
            onClick = onOwnerLogin,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FennSpace.Lg)
        ) {
            Text("Log in as owner", color = palette.muted, style = FennType.Label)
        }

        Spacer(Modifier.height(FennSpace.Sm))
    }
}

// ------------------------------------------------------------
// CHAT TAB
// ------------------------------------------------------------

@Composable
private fun ChatTabContent(
    messages: List<ChatMessage>,
    loading: Boolean,
    error: String?,
    webSearch: Boolean,
    webUsage: FennWebUsage?,
    aiUsage: FennAiUsage?,
    guestMessagesRemaining: Int,
    authState: FennAuthState,
    input: String,
    onInputChange: (String) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onOpenDrawer: () -> Unit,
    onVoiceMode: () -> Unit,
    onFennRoom: () -> Unit,
    onNewChat: () -> Unit,
    onSend: (String, Uri?) -> Unit,
    thinkingMode: FennThinkingMode,
    onThinkingModeChange: (FennThinkingMode) -> Unit,
    onSetWebSearch: (Boolean) -> Unit,
    appearance: FennAppearance
) {
    val palette = LocalFennPalette.current
    val bodyStyle = remember(appearance.font, appearance.fontSize) {
        bodyStyleFor(appearance)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        ChatTopBar(
            onOpenDrawer = onOpenDrawer,
            onFennRoom = onFennRoom
        )

        if (messages.isEmpty() && !loading) {
            EmptyChatState(
                loading = loading,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                onVoiceMode = onVoiceMode,
                onFennRoom = onFennRoom,
                onNewChat = onNewChat,
                onHistory = onOpenDrawer
            )
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(
                        when (appearance.background) {
                            "Gradient" -> Modifier.fennGlow(0.5f, 0.25f)
                            "Dots" -> Modifier.fennDots()
                            else -> Modifier
                        }
                    )
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = FennSpace.Lg,
                        end = FennSpace.Lg,
                        top = FennSpace.Lg,
                        bottom = FennSpace.Xl
                    ),
                    verticalArrangement = Arrangement.spacedBy(
                        appearance.messageSpacing.dp.coerceIn(4.dp, 40.dp)
                    )
                ) {
                    items(messages) { message ->
                        MessageBubble(
                            message = message,
                            bodyStyle = bodyStyle,
                            bubbleStyle = appearance.bubbleStyle,
                            showTimestamp = appearance.showTimestamps
                        )
                    }

                    if (loading) {
                        item(key = "fenn_thinking") {
                            FennAIThinking(
                                cubeSize = 29.dp,
                                message = if (webSearch) {
                                    "Searching the web…"
                                } else {
                                    "Thinking…"
                                }
                            )
                        }
                    }

                    if (error != null) {
                        item(key = "fenn_error") {
                            Text(
                                error,
                                color = palette.danger,
                                style = FennType.Caption,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        palette.danger.copy(alpha = 0.08f),
                                        RoundedCornerShape(FennRadius.Md)
                                    )
                                    .border(
                                        1.dp,
                                        palette.danger.copy(alpha = 0.22f),
                                        RoundedCornerShape(FennRadius.Md)
                                    )
                                    .padding(FennSpace.Md)
                            )
                        }
                    }
                }
            }
        }

        Composer(
            input = input,
            onInputChange = onInputChange,
            loading = loading,
            webSearch = webSearch,
            webUsage = webUsage,
            aiUsage = aiUsage,
            guestMessagesRemaining = guestMessagesRemaining,
            authState = authState,
            onSetWebSearch = onSetWebSearch,
            onSend = onSend,
            thinkingMode = thinkingMode,
            onThinkingModeChange = onThinkingModeChange,
            onVoiceMode = onVoiceMode,
            enterToSend = appearance.enterToSend
        )
    }
}

/** Builds the message text style from the appearance settings. */
private fun bodyStyleFor(appearance: FennAppearance): TextStyle {
    val family = when (appearance.font) {
        "Serif" -> FontFamily.Serif
        "Mono" -> FontFamily.Monospace
        else -> FontFamily.SansSerif
    }

    val size = appearance.fontSize.coerceIn(13f, 23f)
    val scale = size / FennType.Body.fontSize.value

    return FennType.Body.copy(
        fontFamily = family,
        fontSize = size.sp,
        lineHeight = (FennType.Body.lineHeight.value * scale).sp
    )
}

@Composable
private fun ChatTopBar(
    onOpenDrawer: () -> Unit,
    onFennRoom: () -> Unit
) {
    val palette = LocalFennPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = FennSpace.Sm, end = FennSpace.Sm, top = FennSpace.Sm, bottom = FennSpace.Sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onOpenDrawer) {
            Icon(
                Icons.Default.Menu,
                contentDescription = "Chat menu",
                tint = palette.ink,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(Modifier.width(FennSpace.Xs))
        FennLogo(logoSize = 32.dp)
        Spacer(Modifier.weight(1f))

        IconButton(onClick = onFennRoom) {
            Icon(
                FennIcons.Sparkle,
                contentDescription = "Fenn Room",
                tint = palette.muted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun EmptyChatState(
    loading: Boolean,
    onVoiceMode: () -> Unit,
    onFennRoom: () -> Unit,
    onNewChat: () -> Unit,
    onHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFennPalette.current
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { visible = true }

    val actions = listOf(
        FennQuickAction("Voice chat", Icons.Default.Call, onVoiceMode),
        FennQuickAction("Fenn Room", FennIcons.Sparkle, onFennRoom),
        FennQuickAction("New chat", Icons.Default.Add, onNewChat),
        FennQuickAction("History", FennIcons.Chat, onHistory)
    )

    Box(
        modifier = modifier.fennGlow(centerX = 0.5f, centerY = 0.32f),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = FennSpace.Xl, vertical = FennSpace.Lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(FennMotion.EnterMillis)) +
                    slideInVertically(tween(FennMotion.EnterMillis)) { it / 8 }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        greeting(),
                        color = palette.ink,
                        style = FennType.Display,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(FennSpace.Md))

                    Text(
                        "What are we working on today?",
                        color = palette.muted,
                        style = FennType.Body,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(FennSpace.Xxl))

            actions.chunked(2).forEachIndexed { index, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(FennSpace.Md)
                ) {
                    row.forEach { action ->
                        QuickActionCard(
                            action = action,
                            enabled = !loading,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (index == 0) {
                    Spacer(Modifier.height(FennSpace.Md))
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    action: FennQuickAction,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalFennPalette.current
    val shape = RoundedCornerShape(FennRadius.Lg)

    Column(
        modifier = modifier
            .shadow(6.dp, shape, clip = false)
            .clip(shape)
            .background(palette.surface, shape)
            .border(1.dp, palette.border.copy(alpha = 0.9f), shape)
            .clickable(enabled = enabled, onClick = action.onClick)
            .padding(FennSpace.Lg),
        verticalArrangement = Arrangement.spacedBy(FennSpace.Md)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(
                    Brush.linearGradient(
                        listOf(
                            palette.accent.copy(alpha = 0.16f),
                            palette.accentAlt.copy(alpha = 0.16f)
                        )
                    ),
                    RoundedCornerShape(FennRadius.Sm)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                action.icon,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(18.dp)
            )
        }

        Text(
            action.label,
            color = palette.ink,
            style = FennType.Callout,
            fontWeight = FontWeight.Medium
        )
    }
}

// ------------------------------------------------------------
// COMPOSER
// ------------------------------------------------------------

@Composable
private fun Composer(
    input: String,
    onInputChange: (String) -> Unit,
    loading: Boolean,
    webSearch: Boolean,
    webUsage: FennWebUsage?,
    aiUsage: FennAiUsage?,
    guestMessagesRemaining: Int,
    authState: FennAuthState,
    onSetWebSearch: (Boolean) -> Unit,
    onSend: (String, Uri?) -> Unit,
    thinkingMode: FennThinkingMode,
    onThinkingModeChange: (FennThinkingMode) -> Unit,
    onVoiceMode: () -> Unit,
    enterToSend: Boolean
) {
    val palette = LocalFennPalette.current
    var selectedImage by remember { mutableStateOf<Uri?>(null) }
    val canSend = (input.isNotBlank() || selectedImage != null) && !loading

    val submit: () -> Unit = {
        if (canSend) {
            onSend(input.trim(), selectedImage)
            selectedImage = null
        }
    }
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) selectedImage = uri }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = FennSpace.Lg)
            .padding(top = FennSpace.Sm, bottom = FennSpace.Sm)
    ) {
        if (authState == FennAuthState.GUEST) {
            Text(
                "$guestMessagesRemaining guest messages remaining",
                color = if (guestMessagesRemaining <= 2) palette.danger else palette.muted,
                style = FennType.Caption,
                modifier = Modifier.padding(bottom = FennSpace.Xs)
            )
        }

        ModeSelector(
            webSearch = webSearch,
            enabled = !loading,
            onSetWebSearch = onSetWebSearch
        )

        Spacer(Modifier.height(FennSpace.Sm))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(FennRadius.Xl), clip = false, ambientColor = palette.accent.copy(alpha = 0.10f), spotColor = palette.accent.copy(alpha = 0.10f))
                .background(palette.surfaceElevated, RoundedCornerShape(FennRadius.Xl))
                .border(
                    1.dp,
                    if (input.isNotBlank()) {
                        palette.accent.copy(alpha = 0.4f)
                    } else {
                        palette.border
                    },
                    RoundedCornerShape(FennRadius.Xl)
                )
                .padding(
                    start = FennSpace.Lg,
                    end = FennSpace.Xs,
                    top = FennSpace.Lg,
                    bottom = FennSpace.Sm
                )
        ) {
            if (selectedImage != null) {
                Row(
                    modifier = Modifier
                        .padding(end = FennSpace.Md, bottom = FennSpace.Sm)
                        .background(palette.surfaceHigh, RoundedCornerShape(FennRadius.Pill))
                        .padding(start = FennSpace.Md, end = FennSpace.Xs, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(FennSpace.Sm))
                    Text("Photo attached", color = palette.ink, style = FennType.Caption)
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .clickable { selectedImage = null },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remove photo",
                            tint = palette.muted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            BasicTextField(
                value = input,
                onValueChange = onInputChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = FennSpace.Md),
                textStyle = TextStyle(
                    color = palette.ink,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                ),
                cursorBrush = SolidColor(palette.accent),
                maxLines = 5,
                keyboardOptions = KeyboardOptions(
                    imeAction = if (enterToSend) ImeAction.Send else ImeAction.Default
                ),
                keyboardActions = KeyboardActions(onSend = { submit() }),
                decorationBox = { innerTextField ->
                    Box {
                        if (input.isEmpty()) {
                            Text(
                                "Ask Fenn anything…",
                                color = palette.muted,
                                style = FennType.Body
                            )
                        }
                        innerTextField()
                    }
                }
            )

            Spacer(Modifier.height(FennSpace.Sm))

            Row(verticalAlignment = Alignment.CenterVertically) {
                QuietIconButton(
                    icon = Icons.Default.Add,
                    description = "Attach photo",
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    }
                )

                QuietIconButton(
                    icon = null,
                    description = "Voice mode",
                    onClick = onVoiceMode
                ) {
                    MicIcon(color = palette.muted, iconSize = 20.dp)
                }

                Spacer(Modifier.weight(1f))

                if (aiUsage != null && aiUsage.dailyTokenLimit > 0) {
                    AiUsageRing(usage = aiUsage)
                    Spacer(Modifier.width(FennSpace.Sm))
                }

                if (webUsage != null && webUsage.dailyLimit > 0) {
                    UsageRing(usage = webUsage)
                    Spacer(Modifier.width(FennSpace.Sm))
                }

                ThinkingPill(
                    mode = thinkingMode,
                    enabled = !loading,
                    onSelect = onThinkingModeChange
                )

                Spacer(Modifier.width(FennSpace.Sm))

                SendButton(
                    enabled = canSend,
                    onClick = submit
                )
            }
        }

        Text(
            "Fenn can make mistakes. Check important information.",
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = FennSpace.Sm, bottom = FennSpace.Xs),
            color = palette.muted.copy(alpha = 0.7f),
            style = FennType.Caption,
            textAlign = TextAlign.Center
        )
    }
}

// Small ring showing the remaining daily AI token allowance.
@Composable
private fun AiUsageRing(
    usage: FennAiUsage,
    size: Dp = 30.dp
) {
    val palette = LocalFennPalette.current
    val fraction = (usage.remainingToday.toFloat() /
        usage.dailyTokenLimit.toFloat()).coerceIn(0f, 1f)
    val low = fraction <= 0.1f
    val ringColor = if (usage.remainingToday == 0) palette.danger else palette.accent
    val remainingLabel = when {
        usage.remainingToday >= 1_000_000 -> "${usage.remainingToday / 1_000_000}M"
        usage.remainingToday >= 10_000 -> "${usage.remainingToday / 1_000}k"
        else -> usage.remainingToday.toString()
    }

    Box(
        modifier = Modifier
            .size(size)
            .semantics {
                contentDescription = "${usage.remainingToday} AI tokens remaining today"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val strokeWidth = 2.7.dp.toPx()
            val arcSize = Size(
                this.size.width - strokeWidth,
                this.size.height - strokeWidth
            )
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

            drawArc(
                color = palette.border,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            if (fraction > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        Text(
            text = remainingLabel,
            color = when {
                usage.remainingToday == 0 -> palette.danger
                low -> palette.accent
                else -> palette.ink
            },
            fontSize = 8.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

// Small ring that shows the part of today's usage that is left.
// The number in the middle is the searches left today.
@Composable
private fun UsageRing(
    usage: FennWebUsage,
    size: Dp = 28.dp
) {
    val palette = LocalFennPalette.current
    val fraction = (usage.remainingToday.toFloat() / usage.dailyLimit.toFloat())
        .coerceIn(0f, 1f)
    val low = usage.remainingToday <= 2
    val ringColor = if (usage.remainingToday == 0) palette.danger else palette.accent
    val label = if (usage.remainingToday == 1) {
        "1 web search left today"
    } else {
        "${usage.remainingToday} web searches left today"
    }

    Box(
        modifier = Modifier
            .size(size)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val strokeWidth = 2.5.dp.toPx()
            val arcSize = Size(
                this.size.width - strokeWidth,
                this.size.height - strokeWidth
            )
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

            drawArc(
                color = palette.border,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            if (fraction > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        Text(
            text = usage.remainingToday.toString(),
            color = when {
                usage.remainingToday == 0 -> palette.danger
                low -> palette.accent
                else -> palette.ink
            },
            style = FennType.Caption,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ModeSelector(
    webSearch: Boolean,
    enabled: Boolean,
    onSetWebSearch: (Boolean) -> Unit
) {
    val palette = LocalFennPalette.current

    Row(
        modifier = Modifier
            .background(palette.surface, RoundedCornerShape(FennRadius.Pill))
            .border(1.dp, palette.border, RoundedCornerShape(FennRadius.Pill))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ModeChip(
            label = "Chat",
            selected = !webSearch,
            enabled = enabled,
            onClick = { onSetWebSearch(false) }
        )
        ModeChip(
            label = "Fenn Web",
            selected = webSearch,
            enabled = enabled,
            onClick = { onSetWebSearch(true) }
        )
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalFennPalette.current
    val container by animateColorAsState(
        targetValue = if (selected) palette.surfaceHigh else Color.Transparent,
        animationSpec = tween(FennMotion.QuickMillis),
        label = "mode_container"
    )

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(FennRadius.Pill))
            .background(container)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = FennSpace.Md, vertical = FennSpace.Xs + 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = when {
                !enabled -> palette.muted.copy(alpha = 0.5f)
                selected -> palette.ink
                else -> palette.muted
            },
            style = FennType.Caption,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun QuietIconButton(
    icon: ImageVector?,
    description: String,
    onClick: () -> Unit,
    content: (@Composable () -> Unit)? = null
) {
    val palette = LocalFennPalette.current
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (content != null) {
            content()
        } else if (icon != null) {
            Icon(
                icon,
                contentDescription = description,
                tint = palette.muted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ThinkingPill(
    mode: FennThinkingMode,
    enabled: Boolean,
    onSelect: (FennThinkingMode) -> Unit
) {
    val palette = LocalFennPalette.current
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(FennRadius.Pill)

    Box {
        Row(
            modifier = Modifier
                .clip(shape)
                .background(palette.surfaceHigh.copy(alpha = 0.7f), shape)
                .border(1.dp, palette.border.copy(alpha = 0.8f), shape)
                .clickable(enabled = enabled) { expanded = true }
                .padding(horizontal = FennSpace.Md, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                Modifier
                    .size(5.dp)
                    .background(palette.accentAlt, CircleShape)
            )
            Text(
                mode.label,
                color = palette.muted,
                style = FennType.Caption,
                fontWeight = FontWeight.Medium
            )
            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = "Change thinking mode",
                tint = palette.muted,
                modifier = Modifier.size(14.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = palette.surfaceHigh,
            shape = RoundedCornerShape(FennRadius.Md)
        ) {
            FennThinkingMode.entries.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                option.label,
                                color = palette.ink,
                                style = FennType.Callout,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                option.description,
                                color = palette.muted,
                                style = FennType.Caption
                            )
                        }
                    },
                    trailingIcon = {
                        if (option == mode) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun SendButton(
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalFennPalette.current
    val scale by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.94f,
        animationSpec = tween(FennMotion.QuickMillis),
        label = "send_scale"
    )
    val iconTint by animateColorAsState(
        targetValue = if (enabled) palette.onAccent else palette.muted,
        animationSpec = tween(FennMotion.QuickMillis),
        label = "send_tint"
    )

    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(
                brush = if (enabled) {
                    Brush.linearGradient(listOf(palette.accent, palette.accentAlt))
                } else {
                    SolidColor(palette.surfaceHigh)
                },
                shape = CircleShape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Default.Send,
            contentDescription = "Send message",
            tint = iconTint,
            modifier = Modifier
                .size((17 * scale).dp)
        )
    }
}

// ------------------------------------------------------------
// PLACEHOLDER TABS AND SETTINGS
// ------------------------------------------------------------

@Composable
private fun PlaceholderTab(
    title: String,
    eyebrow: String,
    icon: ImageVector,
    headline: String,
    body: String,
    hint: String
) {
    val palette = LocalFennPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = FennSpace.Xl)
    ) {
        Spacer(Modifier.height(FennSpace.Xl))
        Text(eyebrow, color = palette.muted, style = FennType.Eyebrow)
        Spacer(Modifier.height(FennSpace.Sm))
        Text(title, color = palette.ink, style = FennType.DisplaySmall)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(FennRadius.Xl), clip = false)
                    .background(palette.surface, RoundedCornerShape(FennRadius.Xl))
                    .border(1.dp, palette.border, RoundedCornerShape(FennRadius.Xl))
                    .padding(FennSpace.Xl),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    palette.accent.copy(alpha = 0.15f),
                                    palette.accentAlt.copy(alpha = 0.15f)
                                )
                            ),
                            RoundedCornerShape(FennRadius.Lg)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(Modifier.height(FennSpace.Xl))

                Text(
                    headline,
                    color = palette.ink,
                    style = FennType.Title,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(FennSpace.Sm))

                Text(
                    body,
                    color = palette.muted,
                    style = FennType.Callout,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(FennSpace.Lg))

                Text(
                    hint,
                    color = palette.muted.copy(alpha = 0.75f),
                    style = FennType.Caption,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(FennSpace.Xl))
    }
}

@Composable
private fun FennSettingsTab(
    authState: FennAuthState,
    accountName: String?,
    accountEmail: String?,
    onAppearance: () -> Unit,
    onVoiceMode: () -> Unit,
    onFennRoom: () -> Unit,
    onOwnerLogin: () -> Unit,
    onSignOut: () -> Unit
) {
    val palette = LocalFennPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FennSpace.Xl)
    ) {
        Spacer(Modifier.height(FennSpace.Xl))
        Text("PREFERENCES", color = palette.muted, style = FennType.Eyebrow)
        Spacer(Modifier.height(FennSpace.Sm))
        Text("Settings", color = palette.ink, style = FennType.DisplaySmall)

        Spacer(Modifier.height(FennSpace.Xl))

        SettingsGroup {
            SettingsRow(
                icon = FennIcons.Sparkle,
                title = "Appearance",
                subtitle = "Theme, accent and text size",
                onClick = onAppearance
            )
            SettingsDivider()
            SettingsRow(
                icon = FennIcons.Chat,
                title = "Voice mode",
                subtitle = "Talk to Fenn out loud",
                onClick = onVoiceMode
            )
            SettingsDivider()
            SettingsRow(
                icon = FennIcons.Folder,
                title = "Fenn Room",
                subtitle = "Shared spaces for groups",
                onClick = onFennRoom
            )
        }

        Spacer(Modifier.height(FennSpace.Xl))

        Text("ACCOUNT", color = palette.muted, style = FennType.Eyebrow)
        Spacer(Modifier.height(FennSpace.Sm))

        SettingsGroup {
            Column(modifier = Modifier.padding(FennSpace.Lg)) {
                Text(
                    if (authState == FennAuthState.GOOGLE) {
                        accountName?.ifBlank { "Google account" } ?: "Google account"
                    } else {
                        "Guest mode"
                    },
                    color = palette.ink,
                    style = FennType.BodyStrong
                )
                Text(
                    if (authState == FennAuthState.GOOGLE) {
                        accountEmail ?: ""
                    } else {
                        "Chats are temporary on this device."
                    },
                    color = palette.muted,
                    style = FennType.Caption
                )
            }

            if (authState == FennAuthState.GOOGLE) {
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Default.Close,
                    title = "Sign out",
                    subtitle = "End this session",
                    onClick = onSignOut
                )
            }
        }

        Spacer(Modifier.height(FennSpace.Xl))

        TextButton(
            onClick = onOwnerLogin,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Log in as owner", color = palette.muted, style = FennType.Label)
        }

        Spacer(Modifier.height(FennSpace.Xl))
    }
}

@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    val palette = LocalFennPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface, RoundedCornerShape(FennRadius.Lg))
            .border(1.dp, palette.border, RoundedCornerShape(FennRadius.Lg)),
        content = content
    )
}

@Composable
private fun SettingsDivider() {
    val palette = LocalFennPalette.current
    HorizontalDivider(
        color = palette.border.copy(alpha = 0.8f),
        modifier = Modifier.padding(start = 56.dp)
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val palette = LocalFennPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = FennSpace.Lg, vertical = FennSpace.Md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(palette.surfaceHigh, RoundedCornerShape(FennRadius.Sm)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = palette.muted,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(Modifier.width(FennSpace.Md))

        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = palette.ink, style = FennType.Callout)
            Text(subtitle, color = palette.muted, style = FennType.Caption)
        }
    }
}

// ------------------------------------------------------------
// BOTTOM NAVIGATION
// ------------------------------------------------------------

@Composable
private fun FennBottomBar(
    tab: FennTab,
    onSelect: (FennTab) -> Unit
) {
    val palette = LocalFennPalette.current

    NavigationBar(
        containerColor = palette.surface,
        tonalElevation = 0.dp,
        windowInsets = NavigationBarDefaults.windowInsets
    ) {
        FennTab.entries.forEach { destination ->
            val selected = tab == destination

            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(destination) },
                icon = {
                    Icon(
                        imageVector = if (selected) destination.selectedIcon else destination.icon,
                        contentDescription = destination.label,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = {
                    Text(
                        destination.label,
                        style = FennType.Caption,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = palette.accent,
                    selectedTextColor = palette.ink,
                    unselectedIconColor = palette.muted,
                    unselectedTextColor = palette.muted,
                    indicatorColor = palette.accent.copy(alpha = 0.14f)
                )
            )
        }
    }
}

// ------------------------------------------------------------
// SHARED DRAWING HELPERS
// ------------------------------------------------------------

private fun greeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..11 -> "Good morning."
        in 12..17 -> "Good afternoon."
        else -> "Good evening."
    }
}

/** A soft warm-to-cool glow, used behind the greeting and the sign-in card. */
@Composable
private fun Modifier.fennGlow(centerX: Float, centerY: Float): Modifier {
    val palette = LocalFennPalette.current
    return drawBehind {
        val center = Offset(size.width * centerX, size.height * centerY)
        val radius = size.maxDimension * 0.62f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.accent.copy(alpha = if (palette.isDark) 0.12f else 0.09f),
                    Color.Transparent
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.accentAlt.copy(alpha = if (palette.isDark) 0.09f else 0.06f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.18f, size.height * 0.62f),
                radius = radius * 0.85f
            ),
            radius = radius * 0.85f,
            center = Offset(size.width * 0.18f, size.height * 0.62f)
        )
    }
}

/** A quiet dot grid, used for the "Dots" chat background. */
@Composable
private fun Modifier.fennDots(): Modifier {
    val palette = LocalFennPalette.current
    return drawBehind {
        val step = 24.dp.toPx()
        val radius = 0.9.dp.toPx()
        val dot = palette.muted.copy(alpha = if (palette.isDark) 0.16f else 0.18f)
        var y = step / 2f
        while (y < size.height) {
            var x = step / 2f
            while (x < size.width) {
                drawCircle(dot, radius, Offset(x, y))
                x += step
            }
            y += step
        }
    }
}
