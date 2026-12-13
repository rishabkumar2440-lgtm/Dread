package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.SUPER_ADMIN_EMAIL
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AdminRole
import com.example.data.model.Announcement
import com.example.data.model.AntiCheatReport
import com.example.data.model.Team
import com.example.data.model.UserNotification
import com.example.data.model.UserPrivateInfo
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import com.example.data.model.WalletTransaction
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
import kotlin.random.Random

class PlayerRepository(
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

    fun isSuperAdminCurrent(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == SUPER_ADMIN_EMAIL
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId).snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    rethrowOrLog(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observePrivateInfo(userId: String): Flow<UserPrivateInfo?> = flow {
        val path = "users/$userId/private/info"
        emitAll(
            db.collection("users").document(userId).collection("private").document("info")
                .snapshots()
                .map { it.toObject(UserPrivateInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    rethrowOrLog(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeAdminRole(userId: String): Flow<AdminRole?> = flow {
        val path = "admins/$userId"
        emitAll(
            db.collection("admins").document(userId).snapshots()
                .map { it.toObject(AdminRole::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    rethrowOrLog(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeNotifications(userId: String): Flow<List<UserNotification>> = flow {
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMyTeam(userId: String): Flow<Team?> = flow {
        val path = "teams"
        emitAll(
            db.collection("teams")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Team::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .firstOrNull()
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeWallet(userId: String): Flow<Wallet?> = flow {
        val path = "wallets/$userId"
        emitAll(
            db.collection("wallets").document(userId).snapshots()
                .map { it.toObject(Wallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    rethrowOrLog(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeWalletTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val path = "wallets/$userId/transactions"
        emitAll(
            db.collection("wallets").document(userId).collection("transactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeAnnouncements(): Flow<List<Announcement>> = flow {
        val path = "announcements"
        emitAll(
            db.collection("announcements").snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<Announcement> { it.pinned }.thenByDescending { it.createdAt ?: Timestamp(0, 0) })
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    fun observeMyReports(userId: String): Flow<List<AntiCheatReport>> = flow {
        val path = "reports"
        emitAll(
            db.collection("reports")
                .whereEqualTo("reporterUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AntiCheatReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    // Admin streams (Super Admin or authorized admin)
    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users").snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    fun observeAllReportsForAdmin(): Flow<List<AntiCheatReport>> = flow {
        val path = "reports"
        emitAll(
            db.collection("reports").snapshots()
                .map { snap ->
                    snap.toObjects(AntiCheatReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    fun observeAllAdminRoles(): Flow<List<AdminRole>> = flow {
        val path = "admins"
        emitAll(
            db.collection("admins").snapshots()
                .map { snap ->
                    snap.toObjects(AdminRole::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.role }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    suspend fun ensurePlayerInitialized(
        ign: String,
        ffUid: String,
        gameVersion: String
    ): Result<Unit> {
        var docPath = "users"
        return try {
            val user = auth.currentUser ?: error("User must be signed in.")
            val uid = user.uid
            val cleanIgn = ign.trim()
            val cleanFfUid = ffUid.trim()
            require(cleanIgn.length in 2..32) { "Free Fire IGN must be 2–32 characters." }
            require(cleanFfUid.length in 4..20) { "Free Fire UID must be 4–20 characters." }
            val safeVersion = if (gameVersion == "Free Fire") "Free Fire" else "Free Fire MAX"
            val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: cleanIgn).take(60)

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val existingUser = userRef.get().await()
            if (!existingUser.exists()) {
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName,
                        "ign" to cleanIgn,
                        "ffUid" to cleanFfUid,
                        "gameVersion" to safeVersion,
                        "accountStatus" to "active",
                        "matchesPlayed" to 0L,
                        "totalWins" to 0L,
                        "totalKills" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userRef.update(
                    mapOf(
                        "displayName" to displayName,
                        "ign" to cleanIgn,
                        "ffUid" to cleanFfUid,
                        "gameVersion" to safeVersion,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val privateRef = userRef.collection("private").document("info")
            docPath = privateRef.path
            val existingPrivate = privateRef.get().await()
            if (!existingPrivate.exists()) {
                privateRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to (user.email ?: "").take(120),
                        "alertsEnabled" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val walletRef = db.collection("wallets").document(uid)
            docPath = walletRef.path
            val existingWallet = walletRef.get().await()
            if (!existingWallet.exists()) {
                walletRef.set(
                    mapOf(
                        "userId" to uid,
                        "balanceInr" to 0L,
                        "totalWinningsInr" to 0L,
                        "totalDepositedInr" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAlertsPreference(enabled: Boolean): Result<Unit> {
        var docPath = "users/private"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("private").document("info")
            docPath = ref.path
            ref.update(
                mapOf(
                    "alertsEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createTeam(name: String, tag: String, captainIgn: String): Result<String> {
        var docPath = "teams"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanTag = tag.trim().uppercase()
            val cleanIgn = captainIgn.trim()
            require(cleanName.length in 2..30) { "Team name must be 2–30 characters." }
            require(cleanTag.length in 2..6) { "Team tag must be 2–6 characters." }
            require(cleanIgn.length in 2..32) { "Set your Free Fire IGN first." }

            val code = "DE${Random.nextInt(1000, 9999)}"
            val teamRef = db.collection("teams").document(code)
            docPath = teamRef.path

            val batch = db.batch()
            batch.set(
                teamRef,
                mapOf(
                    "name" to cleanName,
                    "tag" to cleanTag,
                    "joinCode" to code,
                    "captainUid" to uid,
                    "captainIgn" to cleanIgn,
                    "memberUids" to listOf(uid),
                    "memberIgns" to listOf(cleanIgn),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "teamId" to code,
                    "teamName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinTeamByCode(joinCode: String, playerIgn: String): Result<String> {
        var docPath = "teams"
        return try {
            val uid = requireUserId()
            val cleanCode = joinCode.trim().uppercase()
            val cleanIgn = playerIgn.trim()
            require(cleanCode.matches(Regex("^[a-zA-Z0-9_\\-]{4,12}$"))) { "Enter a valid team invite code." }
            require(cleanIgn.length in 2..32) { "Set your Free Fire IGN first." }

            val teamRef = db.collection("teams").document(cleanCode)
            docPath = teamRef.path
            val snapshot = teamRef.get().await()
            if (!snapshot.exists()) {
                return Result.failure(IllegalArgumentException("No squad found with code $cleanCode."))
            }
            val team = snapshot.toObject(Team::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Invalid team record."))
            if (uid in team.memberUids) {
                return Result.success(team.name)
            }
            if (team.memberUids.size >= 6) {
                return Result.failure(IllegalStateException("Squad is already full (6/6 members)."))
            }

            val updatedUids = team.memberUids + uid
            val updatedIgns = team.memberIgns + cleanIgn
            val batch = db.batch()
            batch.update(
                teamRef,
                mapOf(
                    "memberUids" to updatedUids,
                    "memberIgns" to updatedIgns,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "teamId" to team.id,
                    "teamName" to team.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(team.name)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun leaveTeam(team: Team): Result<Unit> {
        var docPath = "teams/${team.id}"
        return try {
            val uid = requireUserId()
            val teamRef = db.collection("teams").document(team.id)
            val userRef = db.collection("users").document(uid)
            val batch = db.batch()
            if (team.captainUid == uid) {
                batch.delete(teamRef)
            } else {
                val idx = team.memberUids.indexOf(uid)
                val newUids = team.memberUids.filterIndexed { i, _ -> i != idx }
                val newIgns = team.memberIgns.filterIndexed { i, _ -> i != idx }
                batch.update(
                    teamRef,
                    mapOf(
                        "memberUids" to newUids,
                        "memberIgns" to newIgns,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                userRef,
                mapOf(
                    "teamId" to FieldValue.delete(),
                    "teamName" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitAntiCheatReport(
        reporterIgn: String,
        accusedFfUid: String,
        tournamentId: String?,
        reason: String,
        description: String,
        evidenceThumb: String?
    ): Result<Unit> {
        var docPath = "reports"
        return try {
            val uid = requireUserId()
            val cleanAccused = accusedFfUid.trim()
            val cleanReason = reason.trim()
            val cleanDesc = description.trim()
            require(cleanAccused.length in 4..20) { "Accused Free Fire UID must be 4–20 characters." }
            require(cleanReason.length in 3..80) { "Select or enter a valid reason." }
            require(cleanDesc.length in 10..1000) { "Description must be 10–1000 characters." }

            val ref = db.collection("reports").document()
            docPath = ref.path
            val payload = mapOf(
                "reporterUid" to uid,
                "reporterIgn" to reporterIgn.trim().ifBlank { "Player" }.take(32),
                "accusedFfUid" to cleanAccused,
                "tournamentId" to tournamentId?.takeIf { it.isNotBlank() }?.take(128),
                "reason" to cleanReason,
                "description" to cleanDesc,
                "evidenceThumb" to evidenceThumb?.takeIf { it.isNotBlank() },
                "status" to "open",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        var docPath = "notifications/$notifId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notifications").document(notifId)
            docPath = ref.path
            ref.update("read", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Admin Actions ---

    suspend fun setAccountStatus(targetUid: String, suspended: Boolean): Result<Unit> {
        var docPath = "users/$targetUid"
        return try {
            requireUserId()
            val newStatus = if (suspended) "suspended" else "active"
            db.collection("users").document(targetUid).update(
                mapOf(
                    "accountStatus" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun creditPrizeToPlayer(
        targetUid: String,
        amountInr: Long,
        title: String,
        adminNote: String?
    ): Result<Unit> {
        var docPath = "wallets/$targetUid"
        return try {
            requireUserId()
            require(amountInr in 1..1_000_000) { "Amount must be between ₹1 and ₹10,00,000." }
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..100) { "Title must be 2–100 characters." }

            val walletRef = db.collection("wallets").document(targetUid)
            val snap = walletRef.get().await()
            val currentBal = snap.getLong("balanceInr") ?: 0L
            val currentWin = snap.getLong("totalWinningsInr") ?: 0L
            val currentDep = snap.getLong("totalDepositedInr") ?: 0L

            val batch = db.batch()
            if (!snap.exists()) {
                batch.set(
                    walletRef,
                    mapOf(
                        "userId" to targetUid,
                        "balanceInr" to amountInr,
                        "totalWinningsInr" to amountInr,
                        "totalDepositedInr" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    walletRef,
                    mapOf(
                        "balanceInr" to currentBal + amountInr,
                        "totalWinningsInr" to currentWin + amountInr,
                        "totalDepositedInr" to currentDep,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val txRef = walletRef.collection("transactions").document()
            batch.set(
                txRef,
                mapOf(
                    "userId" to targetUid,
                    "txType" to "prize",
                    "amountInr" to amountInr,
                    "direction" to "credit",
                    "title" to cleanTitle,
                    "status" to "completed",
                    "adminNote" to adminNote?.trim()?.takeIf { it.isNotBlank() }?.take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
            )
            val notifRef = db.collection("users").document(targetUid).collection("notifications").document()
            batch.set(
                notifRef,
                mapOf(
                    "userId" to targetUid,
                    "title" to "Prize Credited: ₹$amountInr",
                    "message" to "$cleanTitle has been added to your DREAD EMPIRE wallet.",
                    "category" to "wallet",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun postAnnouncement(
        title: String,
        body: String,
        category: String,
        pinned: Boolean
    ): Result<Unit> {
        var docPath = "announcements"
        return try {
            val uid = requireUserId()
            require(title.trim().length in 3..100) { "Announcement title must be 3–100 characters." }
            require(body.trim().length in 5..600) { "Announcement body must be 5–600 characters." }
            val ref = db.collection("announcements").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "title" to title.trim(),
                    "body" to body.trim(),
                    "category" to category,
                    "pinned" to pinned,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun deleteAnnouncement(announcementId: String): Result<Unit> {
        val docPath = "announcements/$announcementId"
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

    suspend fun updateReportStatus(reportId: String, status: String, adminNote: String?): Result<Unit> {
        val docPath = "reports/$reportId"
        return try {
            requireUserId()
            val payload = mapOf(
                "status" to status,
                "adminNote" to adminNote?.trim()?.takeIf { it.isNotBlank() }?.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.document(docPath).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun assignAdminRole(
        targetUid: String,
        email: String,
        displayName: String,
        role: String
    ): Result<Unit> {
        val docPath = "admins/$targetUid"
        return try {
            requireUserId()
            val cleanUid = targetUid.trim()
            val cleanEmail = email.trim()
            val cleanName = displayName.trim()
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid Firebase UID." }
            require(cleanEmail.length in 3..120) { "Email must be 3–120 characters." }
            require(cleanName.length in 1..60) { "Name must be 1–60 characters." }
            require(role in listOf("admin", "support_agent", "super_admin")) { "Invalid role." }

            val ref = db.document(docPath)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "email" to cleanEmail,
                        "displayName" to cleanName,
                        "role" to role,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to cleanUid,
                        "email" to cleanEmail,
                        "displayName" to cleanName,
                        "role" to role,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeAdminRole(targetUid: String): Result<Unit> {
        val docPath = "admins/$targetUid"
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
