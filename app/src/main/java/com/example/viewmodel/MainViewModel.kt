package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameRepository
import com.example.data.ProfileRepository
import com.example.data.unwrapFirestoreError
import com.example.model.CustomQuestion
import com.example.model.GameHistoryRecord
import com.example.model.GameRoom
import com.example.model.QuestionCategory
import com.example.model.QuestionDifficulty
import com.example.model.UiState
import com.example.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val profileRepository: ProfileRepository,
    private val gameRepository: GameRepository,
    val currentUserId: String,
    defaultDisplayName: String
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> = profileRepository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val customQuestionsState: StateFlow<UiState<List<CustomQuestion>>> =
        profileRepository.observeCustomQuestions(currentUserId)
            .map<List<CustomQuestion>, UiState<List<CustomQuestion>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing custom questions", root)
                emit(UiState.Error(root.message ?: "Failed to load custom questions"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val gameHistoryState: StateFlow<UiState<List<GameHistoryRecord>>> =
        profileRepository.observeGameHistory(currentUserId)
            .map<List<GameHistoryRecord>, UiState<List<GameHistoryRecord>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing game history", root)
                emit(UiState.Error(root.message ?: "Failed to load game history"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeRoomsState: StateFlow<UiState<List<GameRoom>>> =
        gameRepository.observeMyActiveRooms(currentUserId)
            .map<List<GameRoom>, UiState<List<GameRoom>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing active rooms", root)
                emit(UiState.Error(root.message ?: "Failed to load active rooms"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    init {
        viewModelScope.launch {
            profileRepository.ensureProfileExists(defaultDisplayName)
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showFeedback(msg: String) {
        _feedbackMessage.value = msg
    }

    fun createRoom(
        hostName: String,
        hostAvatarId: Int,
        categories: List<QuestionCategory>,
        totalRounds: Int,
        difficulty: QuestionDifficulty,
        startingPlayerRole: String,
        hostWantsIntimate: Boolean,
        onRoomCreated: (String) -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = gameRepository.createRoom(
                hostName = hostName,
                hostAvatarId = hostAvatarId,
                categories = categories,
                totalRounds = totalRounds,
                difficulty = difficulty,
                startingPlayerRole = startingPlayerRole,
                hostWantsIntimate = hostWantsIntimate
            )
            _isBusy.value = false
            result.onSuccess { code ->
                onRoomCreated(code)
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not create room."
            }
        }
    }

    fun joinRoom(
        roomCode: String,
        guestName: String,
        guestAvatarId: Int,
        onJoined: (String) -> Unit
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = gameRepository.joinRoom(
                rawRoomCode = roomCode,
                guestName = guestName,
                guestAvatarId = guestAvatarId
            )
            _isBusy.value = false
            result.onSuccess { code ->
                onJoined(code)
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not join room."
            }
        }
    }

    fun saveProfile(
        displayName: String,
        avatarId: Int,
        partnerName: String?,
        anniversaryDate: String?,
        relationshipStatus: String?,
        onSaved: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = profileRepository.updateProfile(
                displayName = displayName,
                avatarId = avatarId,
                partnerName = partnerName,
                anniversaryDate = anniversaryDate,
                relationshipStatus = relationshipStatus
            )
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Couple profile saved!"
                onSaved()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not update profile."
            }
        }
    }

    fun addCustomQuestion(
        promptText: String,
        answerType: String,
        options: List<String>,
        onAdded: () -> Unit = {}
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = profileRepository.addCustomQuestion(promptText, answerType, options)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Custom question added!"
                onAdded()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not save question."
            }
        }
    }

    fun deleteCustomQuestion(questionId: String) {
        viewModelScope.launch {
            profileRepository.deleteCustomQuestion(questionId).onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not delete question."
            }
        }
    }

    fun deleteHistoryRecord(historyId: String) {
        viewModelScope.launch {
            profileRepository.deleteGameHistory(historyId).onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not delete match history."
            }
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
    }
}
