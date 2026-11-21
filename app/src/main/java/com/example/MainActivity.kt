package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GameRepository
import com.example.data.ProfileRepository
import com.example.data.authStateFlow
import com.example.model.UiState
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateGameScreen
import com.example.ui.screens.CustomQuestionsScreen
import com.example.ui.screens.GameHistoryScreen
import com.example.ui.screens.HowToPlayScreen
import com.example.ui.screens.JoinGameScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RoomExperienceScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.ForeverAsOneTheme
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

sealed interface AppDestination {
    data object Welcome : AppDestination
    data object CreateGame : AppDestination
    data class JoinGame(val prefilledCode: String = "") : AppDestination
    data class Room(val roomCode: String) : AppDestination
    data object Profile : AppDestination
    data object CustomQuestions : AppDestination
    data object GameHistory : AppDestination
    data object HowToPlay : AppDestination
    data object About : AppDestination
}

class MainActivity : ComponentActivity() {
    private var deepLinkCodeState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkCodeState = extractRoomCode(intent)

        setContent {
            ForeverAsOneTheme {
                AppRoot(
                    deepLinkCode = deepLinkCodeState,
                    onConsumeDeepLink = { deepLinkCodeState = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractRoomCode(intent)?.let { deepLinkCodeState = it }
    }

    private fun extractRoomCode(intent: Intent?): String? {
        val data = intent?.data ?: return null
        val codeParam = data.getQueryParameter("code")
        val candidate = codeParam ?: data.lastPathSegment
        return candidate?.trim()?.uppercase()?.filter { it.isLetterOrDigit() }?.takeIf { it.length in 4..12 }
    }
}

@Composable
fun AppRoot(
    deepLinkCode: String?,
    onConsumeDeepLink: () -> Unit
) {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedAppContent(
                currentUserId = user.uid,
                defaultDisplayName = user.displayName ?: "Partner",
                deepLinkCode = deepLinkCode,
                onConsumeDeepLink = onConsumeDeepLink
            )
        }
    }
}

@Composable
private fun AuthenticatedAppContent(
    currentUserId: String,
    defaultDisplayName: String,
    deepLinkCode: String?,
    onConsumeDeepLink: () -> Unit
) {
    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                MainViewModel(
                    profileRepository = ProfileRepository(db),
                    gameRepository = GameRepository(db),
                    currentUserId = currentUserId,
                    defaultDisplayName = defaultDisplayName
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val customQuestionsState by viewModel.customQuestionsState.collectAsStateWithLifecycle()
    val gameHistoryState by viewModel.gameHistoryState.collectAsStateWithLifecycle()
    val activeRoomsState by viewModel.activeRoomsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    var destination by remember { mutableStateOf<AppDestination>(AppDestination.Welcome) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(deepLinkCode) {
        if (!deepLinkCode.isNullOrBlank()) {
            destination = AppDestination.JoinGame(prefilledCode = deepLinkCode)
            onConsumeDeepLink()
        }
    }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    val profile = (profileState as? UiState.Success)?.data
    val customQuestions = (customQuestionsState as? UiState.Success)?.data.orEmpty()
    val effectiveName = profile?.displayName?.ifBlank { defaultDisplayName } ?: defaultDisplayName
    val effectiveAvatar = profile?.avatarId ?: 0

    Box(modifier = Modifier.fillMaxSize()) {
        when (val screen = destination) {
            AppDestination.Welcome -> WelcomeScreen(
                profileState = profileState,
                activeRoomsState = activeRoomsState,
                onStartNewGame = { destination = AppDestination.CreateGame },
                onJoinGame = { destination = AppDestination.JoinGame() },
                onResumeRoom = { code -> destination = AppDestination.Room(code) },
                onOpenHowToPlay = { destination = AppDestination.HowToPlay },
                onOpenProfile = { destination = AppDestination.Profile },
                onOpenCustomQuestions = { destination = AppDestination.CustomQuestions },
                onOpenHistory = { destination = AppDestination.GameHistory },
                onOpenAbout = { destination = AppDestination.About }
            )

            AppDestination.CreateGame -> CreateGameScreen(
                defaultName = effectiveName,
                defaultAvatarId = effectiveAvatar,
                isBusy = isBusy,
                onBack = { destination = AppDestination.Welcome },
                onCreateRoom = { hostName, avatarId, cats, rounds, diff, starter, wantsIntimate ->
                    viewModel.createRoom(
                        hostName = hostName,
                        hostAvatarId = avatarId,
                        categories = cats,
                        totalRounds = rounds,
                        difficulty = diff,
                        startingPlayerRole = starter,
                        hostWantsIntimate = wantsIntimate,
                        onRoomCreated = { code -> destination = AppDestination.Room(code) }
                    )
                }
            )

            is AppDestination.JoinGame -> JoinGameScreen(
                prefilledCode = screen.prefilledCode,
                defaultName = effectiveName,
                defaultAvatarId = effectiveAvatar,
                isBusy = isBusy,
                onBack = { destination = AppDestination.Welcome },
                onJoinRoom = { code, guestName, avatarId ->
                    viewModel.joinRoom(
                        roomCode = code,
                        guestName = guestName,
                        guestAvatarId = avatarId,
                        onJoined = { joinedCode -> destination = AppDestination.Room(joinedCode) }
                    )
                }
            )

            is AppDestination.Room -> RoomExperienceScreen(
                roomCode = screen.roomCode,
                currentUserId = currentUserId,
                profile = profile,
                customQuestions = customQuestions,
                onSwitchRoom = { nextCode -> destination = AppDestination.Room(nextCode) },
                onExitToHome = { destination = AppDestination.Welcome }
            )

            AppDestination.Profile -> ProfileScreen(
                profileState = profileState,
                isBusy = isBusy,
                onSaveProfile = { name, avatarId, partnerName, anniversary, status ->
                    viewModel.saveProfile(name, avatarId, partnerName, anniversary, status)
                },
                onBack = { destination = AppDestination.Welcome }
            )

            AppDestination.CustomQuestions -> CustomQuestionsScreen(
                questionsState = customQuestionsState,
                isBusy = isBusy,
                onAddQuestion = { prompt, type, options ->
                    viewModel.addCustomQuestion(prompt, type, options)
                },
                onDeleteQuestion = { id -> viewModel.deleteCustomQuestion(id) },
                onBack = { destination = AppDestination.Welcome }
            )

            AppDestination.GameHistory -> GameHistoryScreen(
                historyState = gameHistoryState,
                onDeleteHistory = { id -> viewModel.deleteHistoryRecord(id) },
                onBack = { destination = AppDestination.Welcome }
            )

            AppDestination.HowToPlay -> HowToPlayScreen(
                onBack = { destination = AppDestination.Welcome }
            )

            AppDestination.About -> AboutScreen(
                onBack = { destination = AppDestination.Welcome }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
        )
    }
}
