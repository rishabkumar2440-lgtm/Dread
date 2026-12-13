package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.RoomCredentials
import com.example.data.model.Team
import com.example.data.model.Tournament
import com.example.data.model.TournamentRegistration
import com.example.data.model.TournamentResult
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import java.util.Date

sealed interface RoomFetchResult {
    data class Available(val credentials: RoomCredentials) : RoomFetchResult
    data object LockedOrNotPublished : RoomFetchResult
    data class Error(val message: String) : RoomFetchResult
}

class TournamentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    fun observeTournaments(): Flow<List<Tournament>> = flow {
        val path = "tournaments"
        emitAll(
            db.collection("tournaments").snapshots()
                .map { snap ->
                    snap.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.matchTimeMillis }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    fun observeMyRegistrations(userId: String): Flow<List<TournamentRegistration>> = flow {
        val path = "registrations"
        emitAll(
            db.collection("registrations")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentRegistration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeTournamentResults(tournamentId: String): Flow<List<TournamentResult>> = flow {
        val path = "tournaments/$tournamentId/results"
        emitAll(
            db.collection("tournaments").document(tournamentId).collection("results")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.rank }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    suspend fun getRoomCredentials(tournamentId: String): RoomFetchResult {
        val path = "tournaments/$tournamentId/room/credentials"
        return try {
            requireUserId()
            val snap = db.collection("tournaments").document(tournamentId)
                .collection("room").document("credentials")
                .get()
                .await()
            if (!snap.exists()) {
                RoomFetchResult.LockedOrNotPublished
            } else {
                val creds = snap.toObject(RoomCredentials::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (creds != null) RoomFetchResult.Available(creds)
                else RoomFetchResult.LockedOrNotPublished
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                RoomFetchResult.LockedOrNotPublished
            } else {
                handleFirestoreError(e, OperationType.GET, path)
                RoomFetchResult.Error(e.localizedMessage ?: "Unable to fetch room details.")
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            RoomFetchResult.Error(e.localizedMessage ?: "Unable to fetch room details.")
        }
    }

    suspend fun registerForTournament(
        tournament: Tournament,
        profile: UserProfile,
        team: Team?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required."))
        val regId = "${tournament.id}_$uid"
        val regPath = "registrations/$regId"

        return try {
            if (profile.accountStatus == "suspended") {
                return Result.failure(IllegalStateException("Your account is suspended. Contact Customer Support."))
            }
            if (tournament.status != "upcoming") {
                return Result.failure(IllegalStateException("Registration is closed for this tournament."))
            }
            if (tournament.entryFeeInr > 0L) {
                return Result.failure(
                    IllegalStateException(
                        "Paid tournament entry (₹${tournament.entryFeeInr}) requires a configured payment gateway. No payment was charged."
                    )
                )
            }
            if (tournament.filledSlots >= tournament.maxSlots) {
                return Result.failure(IllegalStateException("All ${tournament.maxSlots} slots are filled."))
            }
            val cleanIgn = profile.ign.trim()
            val cleanFfUid = profile.ffUid.trim()
            require(cleanIgn.length in 2..32) { "Update your Free Fire IGN in Profile before registering." }
            require(cleanFfUid.length in 4..20) { "Update your Free Fire UID in Profile before registering." }

            val regRef = db.collection("registrations").document(regId)
            val tourRef = db.collection("tournaments").document(tournament.id)
            val existingReg = regRef.get().await()

            val batch = db.batch()
            if (!existingReg.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "tournamentId" to tournament.id,
                    "tournamentTitle" to tournament.title.take(80),
                    "mode" to tournament.mode,
                    "ign" to cleanIgn,
                    "ffUid" to cleanFfUid,
                    "teamId" to team?.id?.takeIf { it.isNotBlank() },
                    "teamName" to team?.name?.takeIf { it.isNotBlank() },
                    "entryFeeInr" to 0L,
                    "paymentState" to "free",
                    "regStatus" to "confirmed",
                    "matchTimeMillis" to tournament.matchTimeMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(regRef, payload)
            } else {
                val prevStatus = existingReg.getString("regStatus")
                if (prevStatus == "confirmed") {
                    return Result.failure(IllegalStateException("You are already registered for this tournament."))
                }
                val updatePayload = mapOf(
                    "regStatus" to "confirmed",
                    "ign" to cleanIgn,
                    "ffUid" to cleanFfUid,
                    "teamId" to team?.id?.takeIf { it.isNotBlank() },
                    "teamName" to team?.name?.takeIf { it.isNotBlank() },
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.update(regRef, updatePayload)
            }

            batch.update(
                tourRef,
                mapOf(
                    "filledSlots" to (tournament.filledSlots + 1L).coerceAtMost(tournament.maxSlots),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val notifRef = db.collection("users").document(uid).collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "title" to "Slot Confirmed",
                    "message" to "You are registered for ${tournament.title} (${tournament.modeEnum.displayName}).",
                    "category" to "tournament",
                    "read" to false,
                    "targetId" to tournament.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, regPath)
            Result.failure(e)
        }
    }

    suspend fun cancelRegistration(tournament: Tournament): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google Sign-In required."))
        val regId = "${tournament.id}_$uid"
        val regPath = "registrations/$regId"
        return try {
            val regRef = db.collection("registrations").document(regId)
            val tourRef = db.collection("tournaments").document(tournament.id)
            val batch = db.batch()
            batch.update(
                regRef,
                mapOf(
                    "regStatus" to "cancelled",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                tourRef,
                mapOf(
                    "filledSlots" to (tournament.filledSlots - 1L).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, regPath)
            Result.failure(e)
        }
    }

    // --- Admin Tournament Management ---

    suspend fun saveTournament(
        existingId: String?,
        title: String,
        mode: String,
        gameTitle: String,
        mapName: String,
        entryFeeInr: Long,
        prizePoolInr: Long,
        perKillInr: Long,
        matchTimeMillis: Long,
        roomRevealAtMillis: Long,
        maxSlots: Long,
        status: String,
        rules: String,
        winnerSummary: String?,
        resultProofThumb: String?
    ): Result<String> {
        var docPath = "tournaments"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanMap = mapName.trim()
            val cleanRules = rules.trim()
            require(cleanTitle.length in 3..80) { "Title must be 3–80 characters." }
            require(cleanMap.length in 2..40) { "Map name must be 2–40 characters." }
            require(cleanRules.length in 5..2000) { "Rules must be 5–2000 characters." }
            require(entryFeeInr in 0..50_000) { "Entry fee must be ₹0–₹50,000." }
            require(prizePoolInr in 0..1_000_000) { "Prize pool must be ₹0–₹10,00,000." }
            require(maxSlots in 2..100) { "Max slots must be 2–100." }

            if (existingId.isNullOrBlank()) {
                val ref = db.collection("tournaments").document()
                docPath = ref.path
                val payload = mapOf(
                    "title" to cleanTitle,
                    "mode" to mode,
                    "gameTitle" to gameTitle,
                    "mapName" to cleanMap,
                    "entryFeeInr" to entryFeeInr,
                    "prizePoolInr" to prizePoolInr,
                    "perKillInr" to perKillInr,
                    "matchTimeMillis" to matchTimeMillis,
                    "roomRevealAtMillis" to roomRevealAtMillis,
                    "maxSlots" to maxSlots,
                    "filledSlots" to 0L,
                    "status" to status,
                    "rules" to cleanRules,
                    "winnerSummary" to winnerSummary?.trim()?.takeIf { it.isNotBlank() }?.take(300),
                    "resultProofThumb" to resultProofThumb?.takeIf { it.isNotBlank() },
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                ref.set(payload).await()
                Result.success(ref.id)
            } else {
                val ref = db.collection("tournaments").document(existingId)
                docPath = ref.path
                val payload = mapOf(
                    "title" to cleanTitle,
                    "mode" to mode,
                    "gameTitle" to gameTitle,
                    "mapName" to cleanMap,
                    "entryFeeInr" to entryFeeInr,
                    "prizePoolInr" to prizePoolInr,
                    "perKillInr" to perKillInr,
                    "matchTimeMillis" to matchTimeMillis,
                    "roomRevealAtMillis" to roomRevealAtMillis,
                    "maxSlots" to maxSlots,
                    "status" to status,
                    "rules" to cleanRules,
                    "winnerSummary" to winnerSummary?.trim()?.takeIf { it.isNotBlank() }?.take(300),
                    "resultProofThumb" to resultProofThumb?.takeIf { it.isNotBlank() },
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                ref.update(payload).await()
                Result.success(existingId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTournament(tournamentId: String): Result<Unit> {
        val docPath = "tournaments/$tournamentId"
        return try {
            requireUserId()
            db.document(docPath).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishRoomCredentials(
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        revealAtMillis: Long,
        notes: String?
    ): Result<Unit> {
        val docPath = "tournaments/$tournamentId/room/credentials"
        return try {
            val uid = requireUserId()
            require(roomId.trim().length in 1..40) { "Room ID must be 1–40 characters." }
            require(roomPassword.trim().length in 1..40) { "Password must be 1–40 characters." }

            val ref = db.document(docPath)
            val existing = ref.get().await()
            val revealTimestamp = Timestamp(Date(revealAtMillis))
            val payload = mapOf(
                "tournamentId" to tournamentId,
                "roomId" to roomId.trim(),
                "roomPassword" to roomPassword.trim(),
                "revealAt" to revealTimestamp,
                "notes" to notes?.trim()?.takeIf { it.isNotBlank() }?.take(300),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            if (existing.exists()) {
                ref.update(payload - "tournamentId").await()
            } else {
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishResultEntry(
        tournamentId: String,
        userId: String,
        playerOrTeamName: String,
        ffUid: String,
        rank: Long,
        kills: Long,
        placementPoints: Long,
        prizeInr: Long
    ): Result<Unit> {
        var docPath = "tournaments/$tournamentId/results"
        return try {
            requireUserId()
            require(playerOrTeamName.trim().length in 2..50) { "Name must be 2–50 characters." }
            require(ffUid.trim().length in 4..20) { "Free Fire UID must be 4–20 characters." }
            require(rank in 1..100) { "Rank must be 1–100." }
            val totalPoints = placementPoints + (kills * 2L)
            val ref = db.collection("tournaments").document(tournamentId)
                .collection("results").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "tournamentId" to tournamentId,
                    "userId" to userId.trim().ifBlank { "unlinked" },
                    "playerOrTeamName" to playerOrTeamName.trim(),
                    "ffUid" to ffUid.trim(),
                    "rank" to rank,
                    "kills" to kills,
                    "placementPoints" to placementPoints,
                    "totalPoints" to totalPoints,
                    "prizeInr" to prizeInr,
                    "verified" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedStarterTournaments(): Result<Unit> {
        val docPath = "tournaments"
        return try {
            val uid = requireUserId()
            val existing = db.collection("tournaments").limit(1).get().await()
            if (!existing.isEmpty) return Result.success(Unit)
            val now = System.currentTimeMillis()
            val starters = listOf(
                mapOf(
                    "title" to "Dread Empire Bermuda Solo Cup",
                    "mode" to "solo",
                    "gameTitle" to "Free Fire MAX",
                    "mapName" to "Bermuda",
                    "entryFeeInr" to 0L,
                    "prizePoolInr" to 1500L,
                    "perKillInr" to 15L,
                    "matchTimeMillis" to now + 3_600_000L * 3,
                    "roomRevealAtMillis" to now + 3_600_000L * 2 + 2_700_000L,
                    "maxSlots" to 48L,
                    "filledSlots" to 0L,
                    "status" to "upcoming",
                    "rules" to "Mobile devices only. No emulators, teaming, or third-party scripts. Room ID & Password unlock 15 minutes before match start.",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "title" to "Electric Clash Squad 4v4 Showdown",
                    "mode" to "clash_squad",
                    "gameTitle" to "Free Fire MAX",
                    "mapName" to "Bermuda CS",
                    "entryFeeInr" to 0L,
                    "prizePoolInr" to 3000L,
                    "perKillInr" to 0L,
                    "matchTimeMillis" to now + 3_600_000L * 6,
                    "roomRevealAtMillis" to now + 3_600_000L * 5 + 2_700_000L,
                    "maxSlots" to 16L,
                    "filledSlots" to 0L,
                    "status" to "upcoming",
                    "rules" to "Best of 7 rounds, Limited Ammo: Yes, Character Skill: Yes. All 4 squad members must hold valid UIDs.",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "title" to "Imperial Squad Championship",
                    "mode" to "squad",
                    "gameTitle" to "Free Fire",
                    "mapName" to "Purgatory",
                    "entryFeeInr" to 50L,
                    "prizePoolInr" to 10000L,
                    "perKillInr" to 25L,
                    "matchTimeMillis" to now + 3_600_000L * 24,
                    "roomRevealAtMillis" to now + 3_600_000L * 23 + 2_700_000L,
                    "maxSlots" to 24L,
                    "filledSlots" to 0L,
                    "status" to "upcoming",
                    "rules" to "Paid entry requires active payment gateway configuration before slots open for real-money deduction. Booyah = 12 placement pts + 2 pts per elimination.",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val batch = db.batch()
            starters.forEach { data ->
                batch.set(db.collection("tournaments").document(), data)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private fun rethrowOrLog(error: Throwable, op: OperationType, path: String, expectedUid: String?) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
