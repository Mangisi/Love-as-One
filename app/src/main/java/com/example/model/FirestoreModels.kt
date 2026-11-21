package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarId: Int = 0,
    val partnerName: String? = null,
    val anniversaryDate: String? = null,
    val relationshipStatus: String? = null,
    val gamesPlayed: Int = 0,
    val gamesWon: Int = 0,
    val totalCorrect: Int = 0,
    val totalGuessed: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomQuestion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val promptText: String = "",
    val answerType: String = "SHORT_TEXT",
    val options: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameHistoryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roomCode: String = "",
    val hostName: String = "",
    val guestName: String = "",
    val hostScore: Int = 0,
    val guestScore: Int = 0,
    val totalRounds: Int = 0,
    val hostCorrect: Int = 0,
    val guestCorrect: Int = 0,
    val winnerName: String = "",
    val tied: Boolean = false,
    val categories: List<String> = emptyList(),
    @ServerTimestamp val playedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val hostAvatarId: Int = 0,
    val guestUid: String? = null,
    val guestName: String? = null,
    val guestAvatarId: Int? = null,
    val memberUids: List<String> = emptyList(),
    val hostReady: Boolean = false,
    val guestReady: Boolean = false,
    val categories: List<String> = emptyList(),
    val includeIntimate: Boolean = false,
    val hostAgreedIntimate: Boolean = false,
    val guestAgreedIntimate: Boolean = false,
    val totalRounds: Int = 10,
    val difficulty: String = "ALL",
    val startingPlayerRole: String = "HOST",
    val status: String = "WAITING",
    val currentRoundIndex: Int = 0,
    val hostScore: Int = 0,
    val guestScore: Int = 0,
    val hostCorrectCount: Int = 0,
    val guestCorrectCount: Int = 0,
    val hostRoundsGuessed: Int = 0,
    val guestRoundsGuessed: Int = 0,
    @ServerTimestamp val hostLastSeenAt: Timestamp? = null,
    @ServerTimestamp val guestLastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRound(
    @DocumentId val id: String = "",
    val roundIndex: Int = 0,
    val memberUids: List<String> = emptyList(),
    val questionId: String = "",
    val category: String = "",
    val promptForGuesser: String = "",
    val promptForConfirmer: String = "",
    val answerType: String = "SHORT_TEXT",
    val options: List<String> = emptyList(),
    val acceptableAliases: List<String> = emptyList(),
    val numericTolerance: Double = 0.0,
    val guesserUid: String = "",
    val confirmerUid: String = "",
    val guesserSubmitted: Boolean = false,
    val confirmerSubmitted: Boolean = false,
    val status: String = "ANSWERING",
    val revealedGuess: String? = null,
    val revealedActual: String? = null,
    val answerMatched: Boolean? = null,
    val manualOverrideAccepted: Boolean? = null,
    val pointsAwarded: Int = 0,
    val guesserReaction: String? = null,
    val confirmerReaction: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoundSubmission(
    @DocumentId val id: String = "",
    val uid: String = "",
    val memberUids: List<String> = emptyList(),
    val role: String = "",
    val answer: String = "",
    @ServerTimestamp val submittedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RematchInvite(
    @DocumentId val id: String = "",
    val nextRoomCode: String = "",
    val hostUid: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class PartnerConnectionStatus(val label: String) {
    WAITING("Waiting for partner"),
    CONNECTED("Connected"),
    RECONNECTING("Reconnecting..."),
    DISCONNECTED("Partner disconnected"),
    RETURNED("Partner returned")
}

object AvatarPresets {
    val emojis = listOf("❤️", "🌹", "✨", "🦋", "🌙", "💍", "🍓", "🕊️")
    val labels = listOf("Heart", "Rose", "Spark", "Butterfly", "Moon", "Ring", "Berry", "Dove")
}
