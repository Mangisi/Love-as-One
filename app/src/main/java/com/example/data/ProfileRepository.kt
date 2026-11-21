package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CustomQuestion
import com.example.model.GameHistoryRecord
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(defaultDisplayName: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = defaultDisplayName.trim().ifBlank { "Partner" }.take(40)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "avatarId" to 0,
                    "gamesPlayed" to 0,
                    "gamesWon" to 0,
                    "totalCorrect" to 0,
                    "totalGuessed" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        avatarId: Int,
        partnerName: String?,
        anniversaryDate: String?,
        relationshipStatus: String?
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val trimmedName = displayName.trim().take(40)
            require(trimmedName.isNotEmpty()) { "Display name cannot be empty." }
            val safeAvatar = avatarId.coerceIn(0, 7)

            val docRef = db.collection("users").document(uid)
            val updates = mutableMapOf<String, Any>(
                "displayName" to trimmedName,
                "avatarId" to safeAvatar,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            partnerName?.trim()?.take(40)?.takeIf { it.isNotEmpty() }?.let {
                updates["partnerName"] = it
            }
            anniversaryDate?.trim()?.take(30)?.takeIf { it.isNotEmpty() }?.let {
                updates["anniversaryDate"] = it
            }
            relationshipStatus?.trim()?.take(40)?.takeIf { it.isNotEmpty() }?.let {
                updates["relationshipStatus"] = it
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementStats(won: Boolean, correctCount: Int, guessedCount: Int): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            docRef.update(
                mapOf(
                    "gamesPlayed" to FieldValue.increment(1L),
                    "gamesWon" to FieldValue.increment(if (won) 1L else 0L),
                    "totalCorrect" to FieldValue.increment(correctCount.coerceAtLeast(0).toLong()),
                    "totalGuessed" to FieldValue.increment(guessedCount.coerceAtLeast(0).toLong()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeCustomQuestions(userId: String): Flow<List<CustomQuestion>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/custom_questions"
        emitAll(
            db.collection("users").document(userId).collection("custom_questions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(CustomQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addCustomQuestion(
        promptText: String,
        answerType: String,
        options: List<String>
    ): Result<Unit> {
        var path = "users/unknown/custom_questions"
        return try {
            val uid = requireUserId()
            val cleanPrompt = promptText.trim().take(200)
            require(cleanPrompt.length >= 3) { "Question must be at least 3 characters." }
            val safeType = if (answerType in listOf("SHORT_TEXT", "MULTIPLE_CHOICE", "NUMBER", "DATE")) {
                answerType
            } else {
                "SHORT_TEXT"
            }
            val cleanOptions = if (safeType == "MULTIPLE_CHOICE") {
                options.map { it.trim().take(60) }.filter { it.isNotEmpty() }.take(8)
            } else {
                emptyList()
            }
            if (safeType == "MULTIPLE_CHOICE") {
                require(cleanOptions.size >= 2) { "Multiple choice needs at least 2 options." }
            }

            val docRef = db.collection("users").document(uid).collection("custom_questions").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "promptText" to cleanPrompt,
                    "answerType" to safeType,
                    "options" to cleanOptions,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomQuestion(questionId: String): Result<Unit> {
        var path = "users/unknown/custom_questions/$questionId"
        return try {
            val uid = requireUserId()
            require(questionId.isNotBlank())
            val docRef = db.collection("users").document(uid)
                .collection("custom_questions").document(questionId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeGameHistory(userId: String): Flow<List<GameHistoryRecord>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/game_history"
        emitAll(
            db.collection("users").document(userId).collection("game_history")
                .orderBy("playedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(GameHistoryRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveGameHistory(
        roomCode: String,
        hostName: String,
        guestName: String,
        hostScore: Int,
        guestScore: Int,
        totalRounds: Int,
        hostCorrect: Int,
        guestCorrect: Int,
        winnerName: String,
        tied: Boolean,
        categories: List<String>
    ): Result<Unit> {
        var path = "users/unknown/game_history"
        return try {
            val uid = requireUserId()
            val historyId = "match_${roomCode}"
            val docRef = db.collection("users").document(uid)
                .collection("game_history").document(historyId)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.success(Unit)
            }
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "roomCode" to roomCode.take(12),
                    "hostName" to hostName.trim().ifEmpty { "Player 1" }.take(40),
                    "guestName" to guestName.trim().ifEmpty { "Player 2" }.take(40),
                    "hostScore" to hostScore.coerceIn(0, 100),
                    "guestScore" to guestScore.coerceIn(0, 100),
                    "totalRounds" to totalRounds.coerceIn(1, 50),
                    "hostCorrect" to hostCorrect.coerceIn(0, 50),
                    "guestCorrect" to guestCorrect.coerceIn(0, 50),
                    "winnerName" to winnerName.trim().ifEmpty { "Tie" }.take(40),
                    "tied" to tied,
                    "categories" to categories.take(8).ifEmpty { listOf("KNOW_ME") },
                    "playedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGameHistory(historyId: String): Result<Unit> {
        var path = "users/unknown/game_history/$historyId"
        return try {
            val uid = requireUserId()
            require(historyId.isNotBlank())
            val docRef = db.collection("users").document(uid)
                .collection("game_history").document(historyId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
