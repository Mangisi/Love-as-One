package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AnswerMatcher
import com.example.model.AnswerType
import com.example.model.CustomQuestion
import com.example.model.GameRoom
import com.example.model.GameRound
import com.example.model.QuestionBank
import com.example.model.QuestionCategory
import com.example.model.QuestionDifficulty
import com.example.model.RematchInvite
import com.example.model.RoundSubmission
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class GameRepository(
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
            ?: throw IllegalStateException("User must be signed in with Google before accessing rooms.")

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) {
                append(chars[Random.nextInt(chars.length)])
            }
        }
    }

    suspend fun createRoom(
        hostName: String,
        hostAvatarId: Int,
        categories: List<QuestionCategory>,
        totalRounds: Int,
        difficulty: QuestionDifficulty,
        startingPlayerRole: String,
        hostWantsIntimate: Boolean
    ): Result<String> {
        var path = "rooms"
        return try {
            val uid = requireUserId()
            val cleanName = hostName.trim().take(40)
            require(cleanName.isNotEmpty()) { "Please enter your name." }
            val safeRounds = totalRounds.coerceIn(2, 50)
            val categoryNames = categories.map { it.name }.distinct().take(7)
                .ifEmpty { listOf(QuestionCategory.KNOW_ME.name) }
            val safeStarter = if (startingPlayerRole == "GUEST") "GUEST" else "HOST"

            var code = generateRoomCode()
            var attempts = 0
            while (attempts < 5) {
                val snap = db.collection("rooms").document(code).get().await()
                if (!snap.exists()) break
                code = generateRoomCode()
                attempts++
            }

            val roomRef = db.collection("rooms").document(code)
            path = roomRef.path
            val payload = mapOf(
                "roomCode" to code,
                "hostUid" to uid,
                "hostName" to cleanName,
                "hostAvatarId" to hostAvatarId.coerceIn(0, 7),
                "memberUids" to listOf(uid),
                "hostReady" to false,
                "guestReady" to false,
                "categories" to categoryNames,
                "includeIntimate" to false,
                "hostAgreedIntimate" to hostWantsIntimate,
                "guestAgreedIntimate" to false,
                "totalRounds" to safeRounds,
                "difficulty" to difficulty.name,
                "startingPlayerRole" to safeStarter,
                "status" to "WAITING",
                "currentRoundIndex" to 0,
                "hostScore" to 0,
                "guestScore" to 0,
                "hostCorrectCount" to 0,
                "guestCorrectCount" to 0,
                "hostRoundsGuessed" to 0,
                "guestRoundsGuessed" to 0,
                "hostLastSeenAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomRef.set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(
        rawRoomCode: String,
        guestName: String,
        guestAvatarId: Int
    ): Result<String> {
        val code = rawRoomCode.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        val path = "rooms/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 4..12) { "Please enter a valid room code." }
            val cleanName = guestName.trim().take(40)
            require(cleanName.isNotEmpty()) { "Please enter your name." }

            val roomRef = db.collection("rooms").document(code)
            val snap = roomRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("No room found with code $code."))
            }
            val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Could not read room details."))

            if (uid in room.memberUids) {
                return Result.success(code)
            }
            if (room.hostUid == uid) {
                return Result.success(code)
            }
            if (room.status != "WAITING" || room.guestUid != null) {
                return Result.failure(IllegalStateException("This room already has two players."))
            }

            roomRef.update(
                mapOf(
                    "guestUid" to uid,
                    "guestName" to cleanName,
                    "guestAvatarId" to guestAvatarId.coerceIn(0, 7),
                    "memberUids" to listOf(room.hostUid, uid),
                    "guestReady" to false,
                    "guestLastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMyActiveRooms(userId: String): Flow<List<GameRoom>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "WAITING" || it.status == "PLAYING" }
                        .sortedByDescending { it.updatedAt ?: it.createdAt }
                }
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

    fun observeRoom(roomCode: String): Flow<GameRoom?> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || roomCode.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "rooms/$roomCode"
        emitAll(
            db.collection("rooms").document(roomCode)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeRound(roomCode: String, roundIndex: Int): Flow<GameRound?> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || roomCode.isBlank() || roundIndex < 0) {
            emit(null)
            return@flow
        }
        val roundId = "round_$roundIndex"
        val path = "rooms/$roomCode/rounds/$roundId"
        emitAll(
            db.collection("rooms").document(roomCode)
                .collection("rounds").document(roundId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(GameRound::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMySubmission(roomCode: String, roundIndex: Int, userId: String): Flow<RoundSubmission?> = flow {
        if (userId.isBlank() || roomCode.isBlank() || roundIndex < 0) {
            emit(null)
            return@flow
        }
        val path = "rooms/$roomCode/rounds/round_$roundIndex/submissions/$userId"
        emitAll(
            db.collection("rooms").document(roomCode)
                .collection("rounds").document("round_$roundIndex")
                .collection("submissions").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(RoundSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeRematchInvite(roomCode: String): Flow<RematchInvite?> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || roomCode.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "rooms/$roomCode/rematch/invite"
        emitAll(
            db.collection("rooms").document(roomCode)
                .collection("rematch").document("invite")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(RematchInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun toggleReady(room: GameRoom): Result<Unit> {
        val path = "rooms/${room.roomCode}"
        return try {
            val uid = requireUserId()
            val isHost = uid == room.hostUid
            val updates = if (isHost) {
                mapOf(
                    "hostReady" to !room.hostReady,
                    "hostLastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "guestReady" to !room.guestReady,
                    "guestLastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection("rooms").document(room.roomCode).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleIntimateAgreement(room: GameRoom, agreed: Boolean): Result<Unit> {
        val path = "rooms/${room.roomCode}"
        return try {
            val uid = requireUserId()
            val isHost = uid == room.hostUid
            val otherAgreed = if (isHost) room.guestAgreedIntimate else room.hostAgreedIntimate
            val includeIntimate = agreed && otherAgreed
            val updates = if (isHost) {
                mapOf(
                    "hostAgreedIntimate" to agreed,
                    "includeIntimate" to includeIntimate,
                    "hostLastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "guestAgreedIntimate" to agreed,
                    "includeIntimate" to includeIntimate,
                    "guestLastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection("rooms").document(room.roomCode).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendHeartbeat(room: GameRoom): Result<Unit> {
        if (room.status == "FINISHED") return Result.success(Unit)
        val path = "rooms/${room.roomCode}"
        return try {
            val uid = requireUserId()
            val isHost = uid == room.hostUid
            val updates = if (isHost) {
                mapOf(
                    "hostLastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else if (uid == room.guestUid) {
                mapOf(
                    "guestLastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                return Result.success(Unit)
            }
            db.collection("rooms").document(room.roomCode).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startGame(
        room: GameRoom,
        customQuestions: List<CustomQuestion>,
        includeCustomQuestions: Boolean
    ): Result<Unit> {
        val path = "rooms/${room.roomCode}"
        return try {
            val uid = requireUserId()
            require(uid == room.hostUid) { "Only the room host can start the game." }
            val guestUid = room.guestUid
                ?: return Result.failure(IllegalStateException("Waiting for your partner to join."))
            require(room.hostReady && room.guestReady) { "Both partners must be ready first." }

            val categories = room.categories.mapNotNull { QuestionCategory.fromWire(it) }
                .ifEmpty { listOf(QuestionCategory.KNOW_ME) }
            val difficulty = QuestionDifficulty.fromWire(room.difficulty)
            val allowIntimate = room.includeIntimate && room.hostAgreedIntimate && room.guestAgreedIntimate

            val chosen = QuestionBank.selectQuestions(
                categories = categories,
                difficulty = difficulty,
                includeIntimate = allowIntimate,
                customQuestions = if (includeCustomQuestions) customQuestions else emptyList(),
                count = room.totalRounds
            )
            require(chosen.size == room.totalRounds) { "Not enough questions selected." }

            val hostStartsGuessing = room.startingPlayerRole == "HOST"
            val guestName = room.guestName ?: "Partner"
            val hostName = room.hostName
            val batch = db.batch()
            val roomRef = db.collection("rooms").document(room.roomCode)

            chosen.forEachIndexed { idx, q ->
                val hostIsGuesser = if (hostStartsGuessing) (idx % 2 == 0) else (idx % 2 != 0)
                val guesserUid = if (hostIsGuesser) room.hostUid else guestUid
                val confirmerUid = if (hostIsGuesser) guestUid else room.hostUid
                val confirmerName = if (hostIsGuesser) guestName else hostName

                val roundRef = roomRef.collection("rounds").document("round_$idx")
                batch.set(
                    roundRef,
                    mapOf(
                        "roundIndex" to idx,
                        "memberUids" to room.memberUids,
                        "questionId" to q.id,
                        "category" to q.category.name,
                        "promptForGuesser" to q.promptForGuesser.replace("{partner}", confirmerName).take(250),
                        "promptForConfirmer" to q.promptForConfirmer.take(250),
                        "answerType" to q.answerType.name,
                        "options" to q.options.take(10),
                        "acceptableAliases" to q.acceptableAliases.take(10),
                        "numericTolerance" to q.numericTolerance,
                        "guesserUid" to guesserUid,
                        "confirmerUid" to confirmerUid,
                        "guesserSubmitted" to false,
                        "confirmerSubmitted" to false,
                        "status" to "ANSWERING",
                        "pointsAwarded" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.update(
                roomRef,
                mapOf(
                    "status" to "PLAYING",
                    "currentRoundIndex" to 0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitLockedAnswer(
        room: GameRoom,
        round: GameRound,
        answer: String
    ): Result<Unit> {
        val roundId = "round_${round.roundIndex}"
        val path = "rooms/${room.roomCode}/rounds/$roundId/submissions"
        return try {
            val uid = requireUserId()
            val cleanAnswer = answer.trim().take(300)
            require(cleanAnswer.isNotEmpty()) { "Please enter or select an answer." }

            val isGuesser = uid == round.guesserUid
            val isConfirmer = uid == round.confirmerUid
            require(isGuesser || isConfirmer) { "You are not a participant in this round." }

            val roundRef = db.collection("rooms").document(room.roomCode)
                .collection("rounds").document(roundId)
            val submissionRef = roundRef.collection("submissions").document(uid)

            val batch = db.batch()
            batch.set(
                submissionRef,
                mapOf(
                    "uid" to uid,
                    "memberUids" to round.memberUids,
                    "role" to if (isGuesser) "GUESSER" else "CONFIRMER",
                    "answer" to cleanAnswer,
                    "submittedAt" to FieldValue.serverTimestamp()
                )
            )
            val roundFlag = if (isGuesser) "guesserSubmitted" else "confirmerSubmitted"
            batch.update(
                roundRef,
                mapOf(
                    roundFlag to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun revealRoundIfReady(room: GameRoom, round: GameRound): Result<Unit> {
        if (!round.guesserSubmitted || !round.confirmerSubmitted || round.status != "ANSWERING") {
            return Result.success(Unit)
        }
        val roundId = "round_${round.roundIndex}"
        val roundPath = "rooms/${room.roomCode}/rounds/$roundId"
        return try {
            requireUserId()
            val roomRef = db.collection("rooms").document(room.roomCode)
            val roundRef = roomRef.collection("rounds").document(roundId)

            val guessSnap = roundRef.collection("submissions").document(round.guesserUid).get().await()
            val confirmSnap = roundRef.collection("submissions").document(round.confirmerUid).get().await()
            val guessText = guessSnap.getString("answer")?.trim()?.take(300)
                ?: return Result.failure(IllegalStateException("Waiting for guess submission."))
            val actualText = confirmSnap.getString("answer")?.trim()?.take(300)
                ?: return Result.failure(IllegalStateException("Waiting for partner confirmation."))

            val matched = AnswerMatcher.evaluate(
                guess = guessText,
                actual = actualText,
                answerType = AnswerType.fromWire(round.answerType),
                acceptableAliases = round.acceptableAliases,
                numericTolerance = round.numericTolerance
            )
            val points = if (matched) 1 else 0

            db.runTransaction { tx ->
                val freshRound = tx.get(roundRef)
                val freshRoom = tx.get(roomRef)
                if (freshRound.getString("status") != "ANSWERING") return@runTransaction null
                val hostUid = freshRoom.getString("hostUid") ?: ""
                val guesserIsHost = round.guesserUid == hostUid

                val hostScore = (freshRoom.getLong("hostScore") ?: 0L).toInt() + if (guesserIsHost) points else 0
                val guestScore = (freshRoom.getLong("guestScore") ?: 0L).toInt() + if (!guesserIsHost) points else 0
                val hostCorrect = (freshRoom.getLong("hostCorrectCount") ?: 0L).toInt() + if (guesserIsHost && matched) 1 else 0
                val guestCorrect = (freshRoom.getLong("guestCorrectCount") ?: 0L).toInt() + if (!guesserIsHost && matched) 1 else 0
                val hostGuessed = (freshRoom.getLong("hostRoundsGuessed") ?: 0L).toInt() + if (guesserIsHost) 1 else 0
                val guestGuessed = (freshRoom.getLong("guestRoundsGuessed") ?: 0L).toInt() + if (!guesserIsHost) 1 else 0

                tx.update(
                    roundRef,
                    mapOf(
                        "status" to "REVEALED",
                        "revealedGuess" to guessText,
                        "revealedActual" to actualText,
                        "answerMatched" to matched,
                        "pointsAwarded" to points,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    roomRef,
                    mapOf(
                        "hostScore" to hostScore,
                        "guestScore" to guestScore,
                        "hostCorrectCount" to hostCorrect,
                        "guestCorrectCount" to guestCorrect,
                        "hostRoundsGuessed" to hostGuessed,
                        "guestRoundsGuessed" to guestGuessed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, roundPath)
            Result.failure(e)
        }
    }

    suspend fun acceptSubjectiveAnswer(room: GameRoom, round: GameRound): Result<Unit> {
        val roundId = "round_${round.roundIndex}"
        val path = "rooms/${room.roomCode}/rounds/$roundId"
        return try {
            val uid = requireUserId()
            require(uid == round.confirmerUid) { "Only the confirming partner can accept this answer." }
            require(round.status == "REVEALED" && round.answerMatched == false && round.manualOverrideAccepted != true)

            val roomRef = db.collection("rooms").document(room.roomCode)
            val roundRef = roomRef.collection("rounds").document(roundId)

            db.runTransaction { tx ->
                val freshRound = tx.get(roundRef)
                val freshRoom = tx.get(roomRef)
                if (freshRound.getBoolean("manualOverrideAccepted") == true ||
                    freshRound.getBoolean("answerMatched") == true
                ) {
                    return@runTransaction null
                }
                val guesserIsHost = round.guesserUid == (freshRoom.getString("hostUid") ?: "")
                val hostScore = (freshRoom.getLong("hostScore") ?: 0L).toInt() + if (guesserIsHost) 1 else 0
                val guestScore = (freshRoom.getLong("guestScore") ?: 0L).toInt() + if (!guesserIsHost) 1 else 0
                val hostCorrect = (freshRoom.getLong("hostCorrectCount") ?: 0L).toInt() + if (guesserIsHost) 1 else 0
                val guestCorrect = (freshRoom.getLong("guestCorrectCount") ?: 0L).toInt() + if (!guesserIsHost) 1 else 0

                tx.update(
                    roundRef,
                    mapOf(
                        "manualOverrideAccepted" to true,
                        "pointsAwarded" to 1,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    roomRef,
                    mapOf(
                        "hostScore" to hostScore,
                        "guestScore" to guestScore,
                        "hostCorrectCount" to hostCorrect,
                        "guestCorrectCount" to guestCorrect,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendReaction(room: GameRoom, round: GameRound, emoji: String): Result<Unit> {
        val roundId = "round_${round.roundIndex}"
        val path = "rooms/${room.roomCode}/rounds/$roundId"
        return try {
            val uid = requireUserId()
            val field = if (uid == round.guesserUid) "guesserReaction" else "confirmerReaction"
            db.collection("rooms").document(room.roomCode)
                .collection("rounds").document(roundId)
                .update(
                    mapOf(
                        field to emoji.take(16),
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

    suspend fun advanceToNextRoundOrFinish(room: GameRoom): Result<Unit> {
        val path = "rooms/${room.roomCode}"
        return try {
            requireUserId()
            val roomRef = db.collection("rooms").document(room.roomCode)
            db.runTransaction { tx ->
                val fresh = tx.get(roomRef)
                if (fresh.getString("status") != "PLAYING") return@runTransaction null
                val currentIdx = (fresh.getLong("currentRoundIndex") ?: 0L).toInt()
                val total = (fresh.getLong("totalRounds") ?: 10L).toInt()
                if (currentIdx + 1 >= total) {
                    tx.update(
                        roomRef,
                        mapOf(
                            "status" to "FINISHED",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        roomRef,
                        mapOf(
                            "currentRoundIndex" to currentIdx + 1,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createRematchInvite(
        previousRoom: GameRoom,
        categories: List<QuestionCategory>,
        totalRounds: Int,
        difficulty: QuestionDifficulty,
        switchStarter: Boolean,
        hostWantsIntimate: Boolean
    ): Result<String> {
        val path = "rooms/${previousRoom.roomCode}/rematch/invite"
        return try {
            val uid = requireUserId()
            val currentUserName = if (uid == previousRoom.hostUid) previousRoom.hostName else (previousRoom.guestName ?: "Partner")
            val currentAvatar = if (uid == previousRoom.hostUid) previousRoom.hostAvatarId else (previousRoom.guestAvatarId ?: 0)
            val nextStarter = if (switchStarter) {
                if (previousRoom.startingPlayerRole == "HOST") "GUEST" else "HOST"
            } else {
                previousRoom.startingPlayerRole
            }

            val created = createRoom(
                hostName = currentUserName,
                hostAvatarId = currentAvatar,
                categories = categories,
                totalRounds = totalRounds,
                difficulty = difficulty,
                startingPlayerRole = nextStarter,
                hostWantsIntimate = hostWantsIntimate
            )
            val nextCode = created.getOrElse { return Result.failure(it) }

            db.collection("rooms").document(previousRoom.roomCode)
                .collection("rematch").document("invite")
                .set(
                    mapOf(
                        "nextRoomCode" to nextCode,
                        "hostUid" to uid,
                        "memberUids" to previousRoom.memberUids,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            Result.success(nextCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
