package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameRepository
import com.example.data.ProfileRepository
import com.example.data.unwrapFirestoreError
import com.example.model.CustomQuestion
import com.example.model.GameRoom
import com.example.model.GameRound
import com.example.model.PartnerConnectionStatus
import com.example.model.QuestionCategory
import com.example.model.QuestionDifficulty
import com.example.model.RematchInvite
import com.example.model.RoundSubmission
import com.example.model.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModel(
    private val gameRepository: GameRepository,
    private val profileRepository: ProfileRepository,
    val roomCode: String,
    val currentUserId: String
) : ViewModel() {

    val roomState: StateFlow<UiState<GameRoom?>> = gameRepository.observeRoom(roomCode)
        .map<GameRoom?, UiState<GameRoom?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing room", root)
            emit(UiState.Error(root.message ?: "Lost connection to room"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val currentRoundState: StateFlow<GameRound?> = roomState
        .map { state ->
            val room = (state as? UiState.Success)?.data
            if (room != null && (room.status == "PLAYING" || room.status == "FINISHED")) {
                room.currentRoundIndex
            } else {
                -1
            }
        }
        .distinctUntilChanged()
        .flatMapLatest { roundIndex ->
            if (roundIndex >= 0) {
                gameRepository.observeRound(roomCode, roundIndex)
            } else {
                flowOf(null)
            }
        }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing round", root)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val mySubmissionState: StateFlow<RoundSubmission?> = currentRoundState
        .map { it?.roundIndex ?: -1 }
        .distinctUntilChanged()
        .flatMapLatest { roundIndex ->
            if (roundIndex >= 0) {
                gameRepository.observeMySubmission(roomCode, roundIndex, currentUserId)
            } else {
                flowOf(null)
            }
        }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing own submission", root)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val rematchInviteState: StateFlow<RematchInvite?> = roomState
        .map { state -> (state as? UiState.Success)?.data?.status == "FINISHED" }
        .distinctUntilChanged()
        .flatMapLatest { isFinished ->
            if (isFinished) gameRepository.observeRematchInvite(roomCode) else flowOf(null)
        }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing rematch invite", root)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _partnerStatus = MutableStateFlow(PartnerConnectionStatus.WAITING)
    val partnerStatus: StateFlow<PartnerConnectionStatus> = _partnerStatus.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private var wasPartnerDisconnected = false
    private var returnedUntilMs = 0L
    private var historySavedForRoom = false

    init {
        // Automatic simultaneous reveal watcher: runs as soon as BOTH players have submitted
        viewModelScope.launch {
            currentRoundState.collectLatest { round ->
                val room = (roomState.value as? UiState.Success)?.data
                if (room != null && round != null &&
                    round.guesserSubmitted && round.confirmerSubmitted &&
                    round.status == "ANSWERING"
                ) {
                    gameRepository.revealRoundIfReady(room, round).onFailure { err ->
                        Log.w(TAG, "Reveal attempt deferred or failed: ${err.message}")
                    }
                }
            }
        }

        // Real-time presence heartbeat & partner connection status monitor
        viewModelScope.launch {
            while (isActive) {
                val room = (roomState.value as? UiState.Success)?.data
                if (room != null && room.status != "FINISHED") {
                    gameRepository.sendHeartbeat(room)
                }
                delay(10_000L)
            }
        }

        // Evaluate partner connection freshness every 3 seconds + record finished game history
        viewModelScope.launch {
            while (isActive) {
                val room = (roomState.value as? UiState.Success)?.data
                if (room != null) {
                    updatePartnerStatus(room)
                    if (room.status == "FINISHED" && !historySavedForRoom) {
                        historySavedForRoom = true
                        persistMatchSummary(room)
                    }
                }
                delay(3_000L)
            }
        }
    }

    private fun updatePartnerStatus(room: GameRoom) {
        val isHost = currentUserId == room.hostUid
        val partnerUid = if (isHost) room.guestUid else room.hostUid
        if (partnerUid.isNullOrBlank()) {
            _partnerStatus.value = PartnerConnectionStatus.WAITING
            return
        }
        val partnerSeen = if (isHost) room.guestLastSeenAt else room.hostLastSeenAt
        val nowMs = System.currentTimeMillis()
        val seenMs = partnerSeen?.toDate()?.time ?: nowMs
        val ageMs = (nowMs - seenMs).coerceAtLeast(0L)

        when {
            ageMs > 35_000L -> {
                wasPartnerDisconnected = true
                _partnerStatus.value = PartnerConnectionStatus.DISCONNECTED
            }
            ageMs > 20_000L -> {
                wasPartnerDisconnected = true
                _partnerStatus.value = PartnerConnectionStatus.RECONNECTING
            }
            else -> {
                if (wasPartnerDisconnected) {
                    wasPartnerDisconnected = false
                    returnedUntilMs = nowMs + 6_000L
                }
                _partnerStatus.value = if (nowMs < returnedUntilMs) {
                    PartnerConnectionStatus.RETURNED
                } else {
                    PartnerConnectionStatus.CONNECTED
                }
            }
        }
    }

    private suspend fun persistMatchSummary(room: GameRoom) {
        val guestName = room.guestName ?: "Partner"
        val tied = room.hostScore == room.guestScore
        val winnerName = when {
            tied -> "Tie"
            room.hostScore > room.guestScore -> room.hostName
            else -> guestName
        }
        val isHost = currentUserId == room.hostUid
        val myWon = !tied && ((isHost && room.hostScore > room.guestScore) || (!isHost && room.guestScore > room.hostScore))
        val myCorrect = if (isHost) room.hostCorrectCount else room.guestCorrectCount
        val myGuessed = if (isHost) room.hostRoundsGuessed else room.guestRoundsGuessed

        profileRepository.saveGameHistory(
            roomCode = room.roomCode,
            hostName = room.hostName,
            guestName = guestName,
            hostScore = room.hostScore,
            guestScore = room.guestScore,
            totalRounds = room.totalRounds,
            hostCorrect = room.hostCorrectCount,
            guestCorrect = room.guestCorrectCount,
            winnerName = winnerName,
            tied = tied,
            categories = room.categories
        )
        profileRepository.incrementStats(
            won = myWon,
            correctCount = myCorrect,
            guessedCount = myGuessed
        )
    }

    fun clearError() {
        _errorBanner.value = null
    }

    fun toggleReady(room: GameRoom) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            gameRepository.toggleReady(room).onFailure {
                _errorBanner.value = it.localizedMessage ?: "Failed to update ready status."
            }
            _isSubmitting.value = false
        }
    }

    fun toggleIntimateAgreement(room: GameRoom, agreed: Boolean) {
        viewModelScope.launch {
            gameRepository.toggleIntimateAgreement(room, agreed).onFailure {
                _errorBanner.value = it.localizedMessage ?: "Could not update intimate mode consent."
            }
        }
    }

    fun startGame(
        room: GameRoom,
        customQuestions: List<CustomQuestion>,
        includeCustomQuestions: Boolean
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            gameRepository.startGame(room, customQuestions, includeCustomQuestions).onFailure {
                _errorBanner.value = it.localizedMessage ?: "Could not start the game."
            }
            _isSubmitting.value = false
        }
    }

    fun submitAnswer(room: GameRoom, round: GameRound, answer: String) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            gameRepository.submitLockedAnswer(room, round, answer).onFailure {
                _errorBanner.value = it.localizedMessage ?: "Failed to lock your answer."
            }
            _isSubmitting.value = false
        }
    }

    fun acceptSubjectiveAnswer(room: GameRoom, round: GameRound) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            gameRepository.acceptSubjectiveAnswer(room, round).onFailure {
                _errorBanner.value = it.localizedMessage ?: "Could not accept answer."
            }
            _isSubmitting.value = false
        }
    }

    fun sendReaction(room: GameRoom, round: GameRound, emoji: String) {
        viewModelScope.launch {
            gameRepository.sendReaction(room, round, emoji).onFailure {
                _errorBanner.value = it.localizedMessage ?: "Failed to send reaction."
            }
        }
    }

    fun advanceRound(room: GameRoom) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            gameRepository.advanceToNextRoundOrFinish(room).onFailure {
                _errorBanner.value = it.localizedMessage ?: "Could not advance to next round."
            }
            _isSubmitting.value = false
        }
    }

    fun createRematch(
        previousRoom: GameRoom,
        categories: List<QuestionCategory>,
        totalRounds: Int,
        difficulty: QuestionDifficulty,
        switchStarter: Boolean,
        hostWantsIntimate: Boolean,
        onNewRoomReady: (String) -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            gameRepository.createRematchInvite(
                previousRoom = previousRoom,
                categories = categories,
                totalRounds = totalRounds,
                difficulty = difficulty,
                switchStarter = switchStarter,
                hostWantsIntimate = hostWantsIntimate
            ).onSuccess { nextCode ->
                onNewRoomReady(nextCode)
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Could not start rematch."
            }
            _isSubmitting.value = false
        }
    }

    fun joinRematch(nextRoomCode: String, myName: String, myAvatarId: Int, onJoined: (String) -> Unit) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            gameRepository.joinRoom(nextRoomCode, myName, myAvatarId).onSuccess { code ->
                onJoined(code)
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Could not join rematch room."
            }
            _isSubmitting.value = false
        }
    }

    private companion object {
        const val TAG = "GameViewModel"
    }
}
