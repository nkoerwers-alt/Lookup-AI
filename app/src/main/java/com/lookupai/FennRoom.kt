package com.lookupai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val RoomBackground = Color(0xFF0B0A09)
private val RoomSurface = Color(0xFF151311)
private val RoomBorder = Color(0xFF2C2723)
private val RoomInk = Color(0xFFF6F1EA)
private val RoomMuted = Color(0xFFA69C93)
private val RoomAmber = Color(0xFFFFBF7A)

/**
 * Fenn Room screen.
 *
 * The backend has no room endpoints yet, so this screen does not show
 * create or join controls that cannot work. It says what is true.
 */
@Composable
fun FennRoomScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RoomBackground)
            .padding(horizontal = 22.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "‹",
                color = RoomInk,
                fontSize = 34.sp,
                modifier = Modifier
                    .clickable { onBack() }
                    .padding(horizontal = 4.dp)
            )

            Spacer(Modifier.width(14.dp))

            Column {
                Text(
                    text = "Fenn Room",
                    color = RoomInk,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Chat together",
                    color = RoomMuted,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(38.dp))

        Text(
            text = "Your people.\nOne room.",
            color = RoomInk,
            fontSize = 31.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(9.dp))

        Text(
            text = "A shared chat for friends, teams and small groups.",
            color = RoomMuted,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )

        Spacer(Modifier.height(30.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(RoomSurface, RoundedCornerShape(18.dp))
                .border(1.dp, RoomBorder, RoundedCornerShape(18.dp))
                .padding(18.dp)
        ) {
            Text(
                text = "IN DEVELOPMENT",
                color = RoomAmber,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Rooms are not open yet.",
                color = RoomInk,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Rooms need a shared backend that Fenn does not have yet. " +
                    "When it is ready, you can create a room, share a code and " +
                    "chat together in the same conversation.",
                color = RoomMuted,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }

        Spacer(Modifier.weight(1f))

        Text(
            text = "FENN ROOM  •  PRIVATE SHARED CHATS",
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
