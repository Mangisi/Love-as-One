package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AnswerType
import com.example.model.GameRoom
import com.example.model.GameRound
import com.example.model.PartnerConnectionStatus
import com.example.model.QuestionCategory
import com.example.model.RoundSubmission
import com.example.ui.components.ConnectionStatusBadge
import com.example.ui.components.PlayerScorePill
import com.example.ui.components.PulsingHeartsIndicator
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.SuccessEmerald

private val ReactionEmojis = listOf("❤️", "😂", "😮", "🥰", "😭")

@Composable
fun GameplayRoundView(
    room: GameRoom,
    round: GameRound?,
    mySubmission: RoundSubmission?,
    currentUserId: String,
    partnerStatus: PartnerConnectionStatus,
    isSubmitting: Boolean,
    onSubmitAnswer: (String) -> Unit,
    onAcceptSubjectiveAnswer: () -> Unit,
    onSendReaction: (String) -> Unit,
    onNextQuestion: () -> Unit
) {
    if (round == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PulsingHeartsIndicator(size = 56.dp)
                Text("Loading round...", style = MaterialTheme.typography.titleMedium)
            }
        }
        return
    }

    val isGuesser = currentUserId == round.guesserUid
    val guesserName = if (round.guesserUid == room.hostUid) room.hostName else (room.guestName ?: "Partner")
    val confirmerName = if (round.confirmerUid == room.hostUid) room.hostName else (room.guestName ?: "Partner")
    val mySubmitted = (isGuesser && round.guesserSubmitted) || (!isGuesser && round.confirmerSubmitted) || (mySubmission != null)
    val partnerSubmitted = if (isGuesser) round.confirmerSubmitted else round.guesserSubmitted

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Status & Mini Scoreboard
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ROUND ${round.roundIndex + 1} OF ${room.totalRounds}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                ConnectionStatusBadge(status = partnerStatus)
            }

            LinearProgressIndicator(
                progress = { (round.roundIndex + 1).toFloat() / room.totalRounds.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlayerScorePill(
                    name = room.hostName,
                    avatarId = room.hostAvatarId,
                    score = room.hostScore,
                    isBeingGuessed = round.confirmerUid == room.hostUid,
                    modifier = Modifier.weight(1f)
                )
                PlayerScorePill(
                    name = room.guestName ?: "Partner",
                    avatarId = room.guestAvatarId ?: 1,
                    score = room.guestScore,
                    isBeingGuessed = round.confirmerUid == room.guestUid,
                    modifier = Modifier.weight(1f)
                )
            }

            when {
                round.status == "REVEALED" -> {
                    RevealAndScoreboardSection(
                        room = room,
                        round = round,
                        isGuesser = isGuesser,
                        guesserName = guesserName,
                        confirmerName = confirmerName,
                        isSubmitting = isSubmitting,
                        onAcceptSubjectiveAnswer = onAcceptSubjectiveAnswer,
                        onSendReaction = onSendReaction,
                        onNextQuestion = onNextQuestion
                    )
                }
                mySubmitted -> {
                    WaitingForPartnerLockedSection(
                        partnerName = if (isGuesser) confirmerName else guesserName,
                        bothSubmitted = round.guesserSubmitted && round.confirmerSubmitted
                    )
                }
                else -> {
                    QuestionAnsweringSection(
                        round = round,
                        isGuesser = isGuesser,
                        confirmerName = confirmerName,
                        partnerSubmitted = partnerSubmitted,
                        isSubmitting = isSubmitting,
                        onSubmitAnswer = onSubmitAnswer
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestionAnsweringSection(
    round: GameRound,
    isGuesser: Boolean,
    confirmerName: String,
    partnerSubmitted: Boolean,
    isSubmitting: Boolean,
    onSubmitAnswer: (String) -> Unit
) {
    var answerInput by remember(round.roundIndex) { mutableStateOf("") }
    val category = QuestionCategory.fromWire(round.category)
    val answerType = AnswerType.fromWire(round.answerType)
    val prompt = if (isGuesser) round.promptForGuesser else round.promptForConfirmer

    val roleColor = if (isGuesser) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, roleColor.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = roleColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = if (isGuesser) "YOUR GUESS · ABOUT $confirmerName" else "CONFIRM YOUR REAL ANSWER",
                        style = MaterialTheme.typography.labelMedium,
                        color = roleColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                if (category != null) {
                    Text(text = category.emoji, fontSize = 20.sp)
                }
            }

            if (partnerSubmitted) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = SuccessEmerald.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "Your partner has already locked their answer 🔒",
                        style = MaterialTheme.typography.labelMedium,
                        color = SuccessEmerald,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Text(
                text = prompt,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = if (isGuesser) {
                    "Guess carefully—your partner cannot see your guess until both answers are locked."
                } else {
                    "Enter your actual answer to confirm. Your answer locks privately before your partner's guess is revealed."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (answerType == AnswerType.MULTIPLE_CHOICE && round.options.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    round.options.forEach { option ->
                        val selected = answerInput == option
                        Surface(
                            onClick = { answerInput = option },
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.background
                            },
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = answerInput,
                    onValueChange = { if (it.length <= 280) answerInput = it },
                    label = {
                        Text(if (isGuesser) "Your Guess" else "Your Actual Answer")
                    },
                    placeholder = {
                        Text(
                            when (answerType) {
                                AnswerType.NUMBER -> "Enter a number..."
                                AnswerType.DATE -> "e.g. 14 Feb or 2023-02-14"
                                else -> "Type your answer..."
                            }
                        )
                    },
                    keyboardOptions = if (answerType == AnswerType.NUMBER) {
                        KeyboardOptions(keyboardType = KeyboardType.Number)
                    } else {
                        KeyboardOptions.Default
                    },
                    singleLine = answerType == AnswerType.NUMBER || answerType == AnswerType.DATE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("round_answer_input"),
                    shape = MaterialTheme.shapes.medium
                )
            }

            Button(
                onClick = { onSubmitAnswer(answerInput) },
                enabled = answerInput.isNotBlank() && !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("lock_answer_button"),
                shape = MaterialTheme.shapes.large
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                } else {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (isGuesser) "Submit & Lock Guess" else "Submit & Lock Actual Answer",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun WaitingForPartnerLockedSection(
    partnerName: String,
    bothSubmitted: Boolean
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PulsingHeartsIndicator(size = 64.dp)

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (bothSubmitted) "Both answers locked!" else "You have submitted your answer.",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = if (bothSubmitted) "Revealing answers..." else "Your answer is locked 🔒",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )

            Text(
                text = if (bothSubmitted) {
                    "Unlocking both responses simultaneously..."
                } else {
                    "Waiting for $partnerName to lock their response. Neither answer can be viewed or changed."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RevealAndScoreboardSection(
    room: GameRoom,
    round: GameRound,
    isGuesser: Boolean,
    guesserName: String,
    confirmerName: String,
    isSubmitting: Boolean,
    onAcceptSubjectiveAnswer: () -> Unit,
    onSendReaction: (String) -> Unit,
    onNextQuestion: () -> Unit
) {
    val wonPoint = round.pointsAwarded > 0
    val isLastRound = round.roundIndex + 1 >= room.totalRounds
    val myReaction = if (isGuesser) round.guesserReaction else round.confirmerReaction
    val partnerReaction = if (isGuesser) round.confirmerReaction else round.guesserReaction

    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + scaleIn(
            initialScale = 0.92f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
        )
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    width = 2.dp,
                    color = if (wonPoint) SuccessEmerald else MaterialTheme.colorScheme.secondary
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "SIMULTANEOUS REVEAL",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = round.promptForGuesser,
                        style = MaterialTheme.typography.titleLarge
                    )

                    // Guess vs Actual Side-by-Side / Stacked
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "$guesserName's Guess",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = round.revealedGuess ?: "—",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "$confirmerName's Actual Answer",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = round.revealedActual ?: "—",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    // Result Banner
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (wonPoint) SuccessEmerald.copy(alpha = 0.14f) else ErrorCrimson.copy(alpha = 0.10f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    round.manualOverrideAccepted == true -> "❤️ Accepted by $confirmerName!"
                                    wonPoint -> "❤️ Correct!"
                                    else -> "❌ Not quite!"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (wonPoint) SuccessEmerald else ErrorCrimson
                            )
                            Text(
                                text = if (wonPoint) "+1 Point for $guesserName" else "0 Points",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (wonPoint) SuccessEmerald else ErrorCrimson
                            )
                        }
                    }

                    // Optional "Partner decides / Accept answer" for Confirmer on subjective wrong answers
                    if (!isGuesser && round.answerMatched == false && round.manualOverrideAccepted != true) {
                        OutlinedButton(
                            onClick = onAcceptSubjectiveAnswer,
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("accept_subjective_button"),
                            border = BorderStroke(1.dp, SuccessEmerald)
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = SuccessEmerald)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Close enough! Accept $guesserName's answer (+1 pt)",
                                color = SuccessEmerald
                            )
                        }
                    }

                    // Live Reactions
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "React together",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReactionEmojis.forEach { emoji ->
                                val selected = myReaction == emoji
                                Surface(
                                    onClick = { onSendReaction(emoji) },
                                    shape = MaterialTheme.shapes.small,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    border = if (selected) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    } else null,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = emoji, fontSize = 20.sp)
                                    }
                                }
                            }
                        }
                        if (!partnerReaction.isNullOrBlank()) {
                            Text(
                                text = "${if (isGuesser) confirmerName else guesserName} reacted: $partnerReaction",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            // Round Scoreboard Summary (Screen 6)
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Scoreboard · ${round.roundIndex + 1} / ${room.totalRounds} Completed", style = MaterialTheme.typography.titleSmall)
                    val hostAcc = if (room.hostRoundsGuessed > 0) (room.hostCorrectCount * 100) / room.hostRoundsGuessed else 0
                    val guestAcc = if (room.guestRoundsGuessed > 0) (room.guestCorrectCount * 100) / room.guestRoundsGuessed else 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${room.hostName}: ${room.hostScore} pts ($hostAcc% acc.)", style = MaterialTheme.typography.bodyMedium)
                        Text("${room.guestName ?: "Partner"}: ${room.guestScore} pts ($guestAcc% acc.)", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Button(
                onClick = onNextQuestion,
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("next_question_button"),
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = if (isLastRound) "VIEW FINAL RESULTS" else "NEXT QUESTION",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}
