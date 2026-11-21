package com.example.ui.screens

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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.GameRoom
import com.example.model.QuestionCategory
import com.example.model.QuestionDifficulty
import com.example.model.RematchInvite
import com.example.ui.components.AvatarBadge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinalResultsView(
    room: GameRoom,
    rematchInvite: RematchInvite?,
    isBusy: Boolean,
    onCreateRematch: (
        categories: List<QuestionCategory>,
        totalRounds: Int,
        difficulty: QuestionDifficulty,
        switchStarter: Boolean,
        hostWantsIntimate: Boolean
    ) -> Unit,
    onJoinRematch: (String) -> Unit,
    onBackHome: () -> Unit
) {
    val guestName = room.guestName ?: "Partner"
    val isTie = room.hostScore == room.guestScore
    val winnerName = if (room.hostScore > room.guestScore) room.hostName else guestName
    val hostAccuracy = if (room.hostRoundsGuessed > 0) (room.hostCorrectCount * 100) / room.hostRoundsGuessed else 0
    val guestAccuracy = if (room.guestRoundsGuessed > 0) (room.guestCorrectCount * 100) / room.guestRoundsGuessed else 0

    var showRematchDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Celebration Card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isTie) Icons.Filled.Favorite else Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = if (isTie) {
                            "It's a tie! ❤️ You are 4ever as One."
                        } else {
                            "Tonight's winner is $winnerName!"
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${room.totalRounds} Rounds Completed · Connected as One",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Partner Rematch Banner (if partner already created a rematch room!)
            if (rematchInvite != null) {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Rematch Ready!", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Room ${rematchInvite.nextRoomCode} is waiting for you.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Button(
                            onClick = { onJoinRematch(rematchInvite.nextRoomCode) },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("join_rematch_button")
                        ) {
                            Text("Join Rematch")
                        }
                    }
                }
            }

            // Side-by-Side Final Breakdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FinalPlayerStatCard(
                    name = room.hostName,
                    avatarId = room.hostAvatarId,
                    score = room.hostScore,
                    correct = room.hostCorrectCount,
                    totalGuessed = room.hostRoundsGuessed,
                    accuracy = hostAccuracy,
                    isWinner = !isTie && room.hostScore > room.guestScore,
                    modifier = Modifier.weight(1f)
                )
                FinalPlayerStatCard(
                    name = guestName,
                    avatarId = room.guestAvatarId ?: 1,
                    score = room.guestScore,
                    correct = room.guestCorrectCount,
                    totalGuessed = room.guestRoundsGuessed,
                    accuracy = guestAccuracy,
                    isWinner = !isTie && room.guestScore > room.hostScore,
                    modifier = Modifier.weight(1f)
                )
            }

            // Actions
            Button(
                onClick = { showRematchDialog = true },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("rematch_button"),
                shape = MaterialTheme.shapes.large
            ) {
                Icon(Icons.Filled.Replay, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Play Rematch", style = MaterialTheme.typography.titleMedium)
            }

            OutlinedButton(
                onClick = onBackHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("results_home_button"),
                shape = MaterialTheme.shapes.large
            ) {
                Icon(Icons.Filled.Home, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Back to Home", style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (showRematchDialog) {
        val initialCats = room.categories.mapNotNull { QuestionCategory.fromWire(it) }
            .filter { !it.isAdultOnly }
            .ifEmpty { listOf(QuestionCategory.KNOW_ME) }
            .toSet()

        var selectedCategories by remember { mutableStateOf(initialCats) }
        var roundCount by remember { mutableIntStateOf(room.totalRounds) }
        var switchStarter by remember { mutableStateOf(true) }
        var wantsIntimate by remember { mutableStateOf(room.includeIntimate) }

        AlertDialog(
            onDismissRequest = { showRematchDialog = false },
            title = { Text("Rematch Setup", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Categories", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuestionCategory.standardCategories.forEach { cat ->
                            val selected = cat in selectedCategories
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedCategories = if (selected && selectedCategories.size > 1) {
                                        selectedCategories - cat
                                    } else {
                                        selectedCategories + cat
                                    }
                                },
                                label = { Text("${cat.emoji} ${cat.title}") }
                            )
                        }
                    }

                    Text("Rounds", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 10, 20, 30).forEach { count ->
                            FilterChip(
                                selected = roundCount == count,
                                onClick = { roundCount = count },
                                label = { Text("$count") }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Switch who guesses first", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = switchStarter, onCheckedChange = { switchStarter = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Include 18+ Intimate (requires consent)", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = wantsIntimate, onCheckedChange = { wantsIntimate = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRematchDialog = false
                        val finalCats = if (wantsIntimate) {
                            (selectedCategories + QuestionCategory.INTIMATE).toList()
                        } else {
                            selectedCategories.toList()
                        }
                        onCreateRematch(
                            finalCats,
                            roundCount,
                            QuestionDifficulty.fromWire(room.difficulty),
                            switchStarter,
                            wantsIntimate
                        )
                    }
                ) {
                    Text("Create Rematch Room")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRematchDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun FinalPlayerStatCard(
    name: String,
    avatarId: Int,
    score: Int,
    correct: Int,
    totalGuessed: Int,
    accuracy: Int,
    isWinner: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isWinner) 2.dp else 1.dp,
            color = if (isWinner) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AvatarBadge(avatarId = avatarId, size = 48.dp)
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Text(
                text = "$score pts",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "$correct / $totalGuessed correct",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$accuracy% accuracy",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
