package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.GameRepository
import com.example.data.ProfileRepository
import com.example.model.CustomQuestion
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.RomanticBackdrop
import com.example.viewmodel.GameViewModel
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomExperienceScreen(
    roomCode: String,
    currentUserId: String,
    profile: UserProfile?,
    customQuestions: List<CustomQuestion>,
    onSwitchRoom: (String) -> Unit,
    onExitToHome: () -> Unit
) {
    BackHandler(onBack = onExitToHome)

    val viewModel: GameViewModel = viewModel(
        key = "${currentUserId}_$roomCode",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                GameViewModel(
                    gameRepository = GameRepository(db),
                    profileRepository = ProfileRepository(db),
                    roomCode = roomCode,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val roomState by viewModel.roomState.collectAsStateWithLifecycle()
    val currentRound by viewModel.currentRoundState.collectAsStateWithLifecycle()
    val mySubmission by viewModel.mySubmissionState.collectAsStateWithLifecycle()
    val partnerStatus by viewModel.partnerStatus.collectAsStateWithLifecycle()
    val rematchInvite by viewModel.rematchInviteState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()

    RomanticBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "4ever as One · $roomCode",
                            style = MaterialTheme.typography.titleMedium
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onExitToHome, modifier = Modifier.testTag("room_exit_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Leave room view")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding()
            ) {
                if (errorBanner != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = errorBanner ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            TextButton(onClick = viewModel::clearError) {
                                Text("Dismiss")
                            }
                        }
                    }
                }

                when (val state = roomState) {
                    UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Button(onClick = onExitToHome) {
                                    Text("Back to Home")
                                }
                            }
                        }
                    }
                    is UiState.Success -> {
                        val room = state.data
                        if (room == null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("Room $roomCode is no longer available.", style = MaterialTheme.typography.titleMedium)
                                    Button(onClick = onExitToHome) { Text("Back to Home") }
                                }
                            }
                        } else {
                            when (room.status) {
                                "WAITING" -> WaitingRoomView(
                                    room = room,
                                    currentUserId = currentUserId,
                                    partnerStatus = partnerStatus,
                                    customQuestions = customQuestions,
                                    isBusy = isSubmitting,
                                    onToggleReady = { viewModel.toggleReady(room) },
                                    onToggleIntimateConsent = { agreed ->
                                        viewModel.toggleIntimateAgreement(room, agreed)
                                    },
                                    onStartGame = { includeCustom ->
                                        viewModel.startGame(room, customQuestions, includeCustom)
                                    }
                                )
                                "PLAYING" -> GameplayRoundView(
                                    room = room,
                                    round = currentRound,
                                    mySubmission = mySubmission,
                                    currentUserId = currentUserId,
                                    partnerStatus = partnerStatus,
                                    isSubmitting = isSubmitting,
                                    onSubmitAnswer = { answer ->
                                        currentRound?.let { viewModel.submitAnswer(room, it, answer) }
                                    },
                                    onAcceptSubjectiveAnswer = {
                                        currentRound?.let { viewModel.acceptSubjectiveAnswer(room, it) }
                                    },
                                    onSendReaction = { emoji ->
                                        currentRound?.let { viewModel.sendReaction(room, it, emoji) }
                                    },
                                    onNextQuestion = { viewModel.advanceRound(room) }
                                )
                                else -> FinalResultsView(
                                    room = room,
                                    rematchInvite = rematchInvite,
                                    isBusy = isSubmitting,
                                    onCreateRematch = { cats, rounds, diff, switchStarter, wantsIntimate ->
                                        viewModel.createRematch(
                                            previousRoom = room,
                                            categories = cats,
                                            totalRounds = rounds,
                                            difficulty = diff,
                                            switchStarter = switchStarter,
                                            hostWantsIntimate = wantsIntimate,
                                            onNewRoomReady = onSwitchRoom
                                        )
                                    },
                                    onJoinRematch = { nextCode ->
                                        val myName = profile?.displayName?.ifBlank { "Partner" } ?: "Partner"
                                        val myAvatar = profile?.avatarId ?: 1
                                        viewModel.joinRematch(nextCode, myName, myAvatar, onSwitchRoom)
                                    },
                                    onBackHome = onExitToHome
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
