
package com.lookupai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text

private val RoomBackground = LucidColors.Background
private val RoomSurface = LucidColors.Surface
private val RoomSurfaceHigh = LucidColors.SurfaceHigh
private val RoomBorder = LucidColors.Border
private val RoomInk = LucidColors.Ink
private val RoomMuted = LucidColors.Muted
private val RoomAmber = LucidColors.Highlight
private val RoomOnAccent = Color(0xFF07101A)

@Composable
fun LucidRoomScreen(
    isGoogleSignedIn: Boolean,
    onBack: () -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: (String) -> Unit,
    room: LucidRoomSnapshot? = null,
    loading: Boolean = false,
    error: String? = null,
    onSendMessage: (String) -> Unit = {},
    onLeaveRoom: () -> Unit = {}
) {
    if (room != null) {
        LucidRoomChatScreen(room, error, onBack, onSendMessage, onLeaveRoom)
        return
    }

    var roomCode by remember { mutableStateOf("") }

    val validCode = roomCode.length == 6

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RoomBackground)
            .padding(horizontal = 22.dp, vertical = 18.dp)
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "‹",
                color = RoomInk,
                fontSize = 34.sp,
                modifier = Modifier.clickable { onBack() }
            )

            Spacer(Modifier.width(14.dp))

            Column {
                Text(
                    text = "LUCID Room",
                    color = RoomInk,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Chat with LUCID together",
                    color = RoomMuted,
                    fontSize = 12.sp
                )
            }
        }

        if (error != null) {
            Text(error, color = Color(0xFFE57373), fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
        }

        Spacer(Modifier.height(38.dp))

        // Header
        Text(
            text = "Everyone.\nOne LUCID.",
            color = RoomInk,
            fontSize = 31.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(9.dp))

        Text(
            text = "Invite people into one shared AI conversation. Everyone can ask LUCID, and LUCID makes it clear who each answer is for.",
            color = RoomMuted,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )

        Spacer(Modifier.height(30.dp))

        // Join room card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(RoomSurface, RoundedCornerShape(18.dp))
                .border(1.dp, RoomBorder, RoundedCornerShape(18.dp))
                .padding(18.dp)
        ) {
            Text(
                text = "JOIN A ROOM",
                color = RoomAmber,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Got a room code?",
                color = RoomInk,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Enter the six-character code your friend shared.",
                color = RoomMuted,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(18.dp))

            BasicTextField(
                value = roomCode,
                onValueChange = { input ->
                    roomCode = input
                        .uppercase()
                        .filter { it in "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" }
                        .take(6)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RoomBackground, RoundedCornerShape(12.dp))
                    .border(1.dp, RoomBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 17.dp),
                singleLine = true,
                cursorBrush = SolidColor(RoomAmber),
                textStyle = TextStyle(
                    color = RoomInk,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 5.sp,
                    textAlign = TextAlign.Center
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii
                ),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (roomCode.isEmpty()) {
                            Text(
                                text = "ABC123",
                                color = RoomMuted.copy(alpha = 0.55f),
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 5.sp
                            )
                        }
                        innerTextField()
                    }
                }
            )

            Spacer(Modifier.height(15.dp))

            RoomButton(
                text = if (loading) "Joining..." else "Join room",
                enabled = validCode && !loading,
                onClick = { onJoinRoom(roomCode) }
            )
        }

        Spacer(Modifier.height(16.dp))

        // Create room card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(RoomSurface, RoundedCornerShape(18.dp))
                .border(1.dp, RoomBorder, RoundedCornerShape(18.dp))
                .padding(18.dp)
        ) {
            Text(
                text = "CREATE A ROOM",
                color = RoomAmber,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Start something together.",
                color = RoomInk,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Create a room and get a code to share with your friends.",
                color = RoomMuted,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )

            Spacer(Modifier.height(17.dp))

            RoomButton(
                text = if (!isGoogleSignedIn) "Google login required" else if (loading) "Creating..." else "Create room",
                enabled = isGoogleSignedIn && !loading,
                onClick = onCreateRoom
            )

            if (!isGoogleSignedIn) {
                Spacer(Modifier.height(10.dp))

                Text(
                    text = "You can join rooms as a guest, but creating a room requires a Google account.",
                    color = RoomMuted,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(Modifier.weight(1f))

        Text(
            text = "LUCID ROOM  •  PRIVATE SHARED CHATS",
            color = RoomMuted.copy(alpha = 0.65f),
            fontSize = 10.sp,
            letterSpacing = 1.2.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun RoomButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (enabled) RoomAmber else RoomSurfaceHigh,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) RoomOnAccent else RoomMuted,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}


@Composable
private fun LucidRoomChatScreen(
    room: LucidRoomSnapshot,
    error: String?,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit,
    onLeaveRoom: () -> Unit
) {
    var message by remember { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxSize().background(RoomBackground).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = RoomInk, fontSize = 32.sp, modifier = Modifier.clickable { onBack() })
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("LUCID Room", color = RoomInk, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(room.code, color = RoomAmber, fontSize = 12.sp, letterSpacing = 2.sp)
            }
            Text("LEAVE", color = RoomMuted, fontSize = 11.sp, modifier = Modifier.clickable { onLeaveRoom() }.padding(8.dp))
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().background(RoomSurface, RoundedCornerShape(14.dp)).padding(12.dp)) {
            Text("PEOPLE IN THIS ROOM", color = RoomMuted, fontSize = 10.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(6.dp))
            Text(room.participants.joinToString("  •  ") { (if (it.online) "● " else "○ ") + it.name }, color = RoomInk, fontSize = 12.sp)
            Text("Free rooms expire after 24 hours.", color = RoomMuted, fontSize = 10.sp)
        }
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = Color(0xFFE57373), fontSize = 12.sp)
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (room.messages.isEmpty()) {
                item { Text("No messages yet. Start the conversation.", color = RoomMuted, fontSize = 13.sp) }
            }
            items(room.messages, key = { it.id }) { item ->
                val isLucid = item.type == "assistant" || item.sender.equals("LUCID", ignoreCase = true)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (item.isMine && !isLucid) Arrangement.End else Arrangement.Start,
                    verticalAlignment = Alignment.Top
                ) {
                    if (isLucid) {
                        Box(
                            modifier = Modifier
                                .padding(end = 8.dp, top = 2.dp)
                                .size(30.dp)
                                .background(RoomSurfaceHigh, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✦", color = RoomAmber, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Column(
                        modifier = Modifier
                            .widthIn(max = 310.dp)
                            .background(
                                if (isLucid) RoomSurfaceHigh else if (item.isMine) Color(0xFF292522) else RoomSurface,
                                RoundedCornerShape(15.dp)
                            )
                            .border(
                                1.dp,
                                if (isLucid) RoomAmber.copy(alpha = 0.22f) else RoomBorder,
                                RoundedCornerShape(15.dp)
                            )
                            .padding(horizontal = 13.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (isLucid) "LUCID  ✦" else item.sender,
                                color = if (isLucid) RoomAmber else if (item.isMine) RoomInk else RoomAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (isLucid && !item.replyToName.isNullOrBlank()) {
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    "TO ${item.replyToName!!.uppercase()}",
                                    color = RoomMuted,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(item.content, color = RoomInk, fontSize = 14.sp, lineHeight = 20.sp)
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().background(RoomSurface, RoundedCornerShape(16.dp)).border(1.dp, RoomBorder, RoundedCornerShape(16.dp)).padding(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = message,
                onValueChange = { if (it.length <= 2000) message = it },
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 12.dp),
                textStyle = TextStyle(color = RoomInk, fontSize = 14.sp),
                decorationBox = { inner ->
                    Box {
                        if (message.isEmpty()) Text("Message the room...", color = RoomMuted, fontSize = 14.sp)
                        inner()
                    }
                }
            )
            Text(
                "SEND",
                color = if (message.isNotBlank()) RoomAmber else RoomMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(enabled = message.isNotBlank()) {
                    onSendMessage(message.trim())
                    message = ""
                }.padding(12.dp)
            )
        }
    }
}
