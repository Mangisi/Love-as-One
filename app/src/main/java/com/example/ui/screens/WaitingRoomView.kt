package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CustomQuestion
import com.example.model.GameRoom
import com.example.model.PartnerConnectionStatus
import com.example.model.QuestionCategory
import com.example.ui.components.AvatarBadge
import com.example.ui.components.ConnectionStatusBadge
import com.example.ui.components.PulsingHeartsIndicator
import com.example.ui.theme.SuccessEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaitingRoomView(
    room: GameRoom,
    currentUserId: String,
    partnerStatus: PartnerConnectionStatus,
    customQuestions: List<CustomQuestion>,
    isBusy: Boolean,
    onToggleReady: () -> Unit,
    onToggleIntimateConsent: (Boolean) -> Unit,
    onStartGame: (includeCustomQuestions: Boolean) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isHost = currentUserId == room.hostUid
    val myReady = if (isHost) room.hostReady else room.guestReady
    val myAgreedIntimate = if (isHost) room.hostAgreedIntimate else room.guestAgreedIntimate
    val partnerAgreedIntimate = if (isHost) room.guestAgreedIntimate else room.hostAgreedIntimate
    val hasGuest = !room.guestUid.isNullOrBlank()
    val bothReady = hasGuest && room.hostReady && room.guestReady

    var copiedLabel by remember { mutableStateOf(false) }
    var includeCustom by remember { mutableStateOf(true) }

    val inviteLink = "foreverasone://join?code=${room.roomCode}"
    val shareText = "Join me on 4ever as One ❤️\nRoom Code: ${room.roomCode}\nInvite Link: $inviteLink"

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Room Code & Invite Card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "PRIVATE ROOM CODE",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = room.roomCode,
                        style = MaterialTheme.typography.displayMedium.copy(
                            letterSpacing = 6.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("waiting_room_code")
                    )
                    ConnectionStatusBadge(status = partnerStatus)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(inviteLink))
                                copiedLabel = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_invite_button")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (copiedLabel) "Link Copied!" else "Copy Link")
                        }
                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Invite your partner"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_invite_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Invite")
                        }
                    }
                }
            }

            // Players Ready Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlayerLobbyCard(
                    name = room.hostName,
                    roleLabel = "Host · Player 1",
                    avatarId = room.hostAvatarId,
                    isJoined = true,
                    isReady = room.hostReady,
                    modifier = Modifier.weight(1f)
                )
                PlayerLobbyCard(
                    name = room.guestName ?: "Waiting...",
                    roleLabel = "Partner · Player 2",
                    avatarId = room.guestAvatarId ?: 1,
                    isJoined = hasGuest,
                    isReady = room.guestReady,
                    modifier = Modifier.weight(1f)
                )
            }

            if (!hasGuest) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PulsingHeartsIndicator(size = 44.dp)
                    Text(
                        text = "Share the code or link with your partner to connect.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Game Settings Summary
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${room.totalRounds} Rounds · Alternating Turns",
                        style = MaterialTheme.typography.titleMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        room.categories.mapNotNull { QuestionCategory.fromWire(it) }
                            .filter { !it.isAdultOnly || room.includeIntimate }
                            .forEach { cat ->
                                AssistChip(
                                    onClick = {},
                                    label = { Text("${cat.emoji} ${cat.title}") }
                                )
                            }
                    }

                    // Mutual 18+ Intimate Consent Gate
                    if (QuestionCategory.INTIMATE.name in room.categories || room.hostAgreedIntimate || room.guestAgreedIntimate) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Intimate Questions (18+)",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = when {
                                            room.includeIntimate -> "Both partners agreed — enabled!"
                                            myAgreedIntimate && !partnerAgreedIntimate -> "Waiting for partner to agree."
                                            !myAgreedIntimate && partnerAgreedIntimate -> "Your partner wants to include 18+ questions."
                                            else -> "Requires both partners to opt in."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = myAgreedIntimate,
                                    onCheckedChange = onToggleIntimateConsent
                                )
                            }
                        }
                    }

                    if (isHost && customQuestions.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Include my ${customQuestions.size} custom question(s)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Switch(
                                checked = includeCustom,
                                onCheckedChange = { includeCustom = it }
                            )
                        }
                    }
                }
            }

            // Ready & Start Buttons
            Button(
                onClick = onToggleReady,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("ready_toggle_button"),
                shape = MaterialTheme.shapes.large
            ) {
                Icon(
                    imageVector = if (myReady) Icons.Filled.CheckCircle else Icons.Filled.HourglassEmpty,
                    contentDescription = null
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (myReady) "Ready! (Tap to Unready)" else "Confirm I'm Ready",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (isHost) {
                Button(
                    onClick = { onStartGame(includeCustom) },
                    enabled = bothReady && !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("start_game_button"),
                    shape = MaterialTheme.shapes.large
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (bothReady) "Start Game Together" else "Waiting for Both Ready...",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            } else if (bothReady) {
                Text(
                    text = "Both ready! Waiting for ${room.hostName} to start the game...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun PlayerLobbyCard(
    name: String,
    roleLabel: String,
    avatarId: Int,
    isJoined: Boolean,
    isReady: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isReady) 1.5.dp else 1.dp,
            color = if (isReady) SuccessEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AvatarBadge(avatarId = avatarId, size = 48.dp)
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Text(
                text = roleLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (isReady) SuccessEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = when {
                        !isJoined -> "Not joined"
                        isReady -> "Ready ❤️"
                        else -> "Connecting..."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isReady) SuccessEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
