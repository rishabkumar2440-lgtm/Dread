package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.FaqItem
import com.example.data.model.SupportConfig
import com.example.data.model.SupportMessage
import com.example.data.model.SupportTicket
import com.example.data.model.TicketCategory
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

class SupportRepository(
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

    fun observeSupportConfig(): Flow<SupportConfig> = flow {
        val path = "app_config/support"
        emitAll(
            db.collection("app_config").document("support").snapshots()
                .map { snap ->
                    snap.toObject(SupportConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: SupportConfig()
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.GET, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    fun observeFaqs(): Flow<List<FaqItem>> = flow {
        val path = "faqs"
        emitAll(
            db.collection("faqs").snapshots()
                .map { snap ->
                    val list = snap.toObjects(FaqItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                    list.ifEmpty { defaultFaqsFallback() }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    fun observeMyTickets(userId: String): Flow<List<SupportTicket>> = flow {
        val path = "tickets"
        emitAll(
            db.collection("tickets")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeStaffTickets(agentUid: String, isSuperAdmin: Boolean): Flow<List<SupportTicket>> = flow {
        val path = "tickets"
        val query = if (isSuperAdmin) {
            db.collection("tickets")
        } else {
            db.collection("tickets").whereEqualTo("assignedAgentUid", agentUid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<SupportTicket> { it.isUrgent && it.status != "resolved" && it.status != "rejected" }
                                .thenByDescending { it.updatedAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, agentUid)
                    throw error
                }
        )
    }

    fun observeTicketMessages(
        ticketId: String,
        ticketOwnerUid: String,
        isSuperAdmin: Boolean
    ): Flow<List<SupportMessage>> = flow {
        val path = "tickets/$ticketId/messages"
        val base = db.collection("tickets").document(ticketId).collection("messages")
        val query = if (isSuperAdmin) base else base.whereEqualTo("ticketOwnerUid", ticketOwnerUid)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(SupportMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    suspend fun createTicket(
        playerIgn: String,
        category: TicketCategory,
        subject: String,
        description: String,
        screenshotThumb: String?
    ): Result<String> {
        var docPath = "tickets"
        return try {
            val uid = requireUserId()
            val cleanSubject = subject.trim()
            val cleanDesc = description.trim()
            val cleanIgn = playerIgn.trim().ifBlank { "Player" }.take(32)
            require(cleanSubject.length in 3..100) { "Subject must be 3–100 characters." }
            require(cleanDesc.length in 10..1500) { "Description must be 10–1500 characters." }

            val ticketRef = db.collection("tickets").document()
            docPath = ticketRef.path
            val code = "DE-SUP-${Random.nextInt(1000, 9999)}"
            val preview = cleanDesc.take(140)

            val batch = db.batch()
            val ticketPayload = mapOf(
                "ticketCode" to code,
                "userId" to uid,
                "playerIgn" to cleanIgn,
                "category" to category.wireValue,
                "priority" to category.defaultPriority,
                "status" to "open",
                "subject" to cleanSubject,
                "description" to cleanDesc,
                "screenshotThumb" to screenshotThumb?.takeIf { it.isNotBlank() },
                "lastMessagePreview" to preview,
                "unreadForPlayer" to 0L,
                "unreadForStaff" to 1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.set(ticketRef, ticketPayload)

            val initialMsgRef = ticketRef.collection("messages").document()
            val msgPayload = mapOf(
                "ticketId" to ticketRef.id,
                "ticketOwnerUid" to uid,
                "senderUid" to uid,
                "senderName" to cleanIgn,
                "senderRole" to "player",
                "body" to cleanDesc,
                "attachmentThumb" to screenshotThumb?.takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.set(initialMsgRef, msgPayload)

            batch.commit().await()
            Result.success(ticketRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendTicketMessage(
        ticket: SupportTicket,
        senderName: String,
        asSupportStaff: Boolean,
        body: String,
        attachmentThumb: String?
    ): Result<Unit> {
        val docPath = "tickets/${ticket.id}/messages"
        return try {
            val uid = requireUserId()
            val cleanBody = body.trim()
            require(cleanBody.length in 1..1500) { "Message must be 1–1500 characters." }

            val ticketRef = db.collection("tickets").document(ticket.id)
            val msgRef = ticketRef.collection("messages").document()
            val batch = db.batch()

            val msgPayload = mapOf(
                "ticketId" to ticket.id,
                "ticketOwnerUid" to ticket.userId,
                "senderUid" to uid,
                "senderName" to senderName.trim().ifBlank { if (asSupportStaff) "DREAD Support" else "Player" }.take(60),
                "senderRole" to if (asSupportStaff) "support" else "player",
                "body" to cleanBody,
                "attachmentThumb" to attachmentThumb?.takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.set(msgRef, msgPayload)

            val ticketUpdates = if (asSupportStaff) {
                mapOf(
                    "lastMessagePreview" to cleanBody.take(140),
                    "unreadForPlayer" to ticket.unreadForPlayer + 1L,
                    "unreadForStaff" to 0L,
                    "status" to if (ticket.status == "open") "in_progress" else ticket.status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "lastMessagePreview" to cleanBody.take(140),
                    "unreadForStaff" to ticket.unreadForStaff + 1L,
                    "unreadForPlayer" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            batch.update(ticketRef, ticketUpdates)

            if (asSupportStaff) {
                val notifRef = db.collection("users").document(ticket.userId)
                    .collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to ticket.userId,
                        "title" to "Support Reply (${ticket.ticketCode})",
                        "message" to cleanBody.take(200),
                        "category" to "support",
                        "read" to false,
                        "targetId" to ticket.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markTicketRead(ticketId: String, asStaff: Boolean): Result<Unit> {
        val docPath = "tickets/$ticketId"
        return try {
            requireUserId()
            val field = if (asStaff) "unreadForStaff" else "unreadForPlayer"
            db.document(docPath).update(
                mapOf(
                    field to 0L,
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

    suspend fun updateTicketStaffControls(
        ticket: SupportTicket,
        newStatus: String,
        newPriority: String,
        assignedAgentUid: String?,
        assignedAgentName: String?
    ): Result<Unit> {
        val docPath = "tickets/${ticket.id}"
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any>(
                "status" to newStatus,
                "priority" to newPriority,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!assignedAgentUid.isNullOrBlank() && !assignedAgentName.isNullOrBlank()) {
                payload["assignedAgentUid"] = assignedAgentUid.trim()
                payload["assignedAgentName"] = assignedAgentName.trim().take(60)
            }
            val batch = db.batch()
            batch.update(db.document(docPath), payload)
            if (newStatus != ticket.status) {
                val notifRef = db.collection("users").document(ticket.userId)
                    .collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to ticket.userId,
                        "title" to "Ticket ${ticket.ticketCode} Updated",
                        "message" to "Status changed to ${newStatus.replace('_', ' ').uppercase()}.",
                        "category" to "support",
                        "read" to false,
                        "targetId" to ticket.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSupportConfig(config: SupportConfig): Result<Unit> {
        val docPath = "app_config/support"
        return try {
            requireUserId()
            db.document(docPath).set(
                mapOf(
                    "whatsappUrl" to config.whatsappUrl.trim().take(300),
                    "telegramUrl" to config.telegramUrl.trim().take(300),
                    "supportEmail" to config.supportEmail.trim().take(120),
                    "availabilityHours" to config.availabilityHours.trim().ifBlank { "10:00 AM – 11:00 PM IST" }.take(120),
                    "expectedResponseTime" to config.expectedResponseTime.trim().ifBlank { "Under 2 hours" }.take(120),
                    "privacyPolicyText" to config.privacyPolicyText.trim().ifBlank { SupportConfig.DEFAULT_PRIVACY_POLICY }.take(4000),
                    "termsOfServiceText" to config.termsOfServiceText.trim().ifBlank { SupportConfig.DEFAULT_TERMS_OF_SERVICE }.take(4000),
                    "fairPlayPolicyText" to config.fairPlayPolicyText.trim().ifBlank { SupportConfig.DEFAULT_FAIR_PLAY_POLICY }.take(4000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertFaq(
        faqId: String?,
        question: String,
        answer: String,
        category: String,
        sortOrder: Long
    ): Result<Unit> {
        var docPath = "faqs"
        return try {
            requireUserId()
            require(question.trim().length in 5..200) { "Question must be 5–200 characters." }
            require(answer.trim().length in 10..1500) { "Answer must be 10–1500 characters." }
            val ref = if (faqId.isNullOrBlank()) db.collection("faqs").document() else db.collection("faqs").document(faqId)
            docPath = ref.path
            ref.set(
                mapOf(
                    "question" to question.trim(),
                    "answer" to answer.trim(),
                    "category" to category,
                    "sortOrder" to sortOrder.coerceIn(0L, 1000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFaq(faqId: String): Result<Unit> {
        val docPath = "faqs/$faqId"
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

    private fun defaultFaqsFallback(): List<FaqItem> = listOf(
        FaqItem(
            id = "faq_reg",
            question = "How do I register for a Free Fire tournament?",
            answer = "Complete your Free Fire IGN and UID in your Profile first. Open any Upcoming tournament, select Solo or your joined Squad, review the rules, and tap Register Now.",
            category = "registration",
            sortOrder = 1
        ),
        FaqItem(
            id = "faq_fees",
            question = "How do paid entry fees and deposits work?",
            answer = "Free tournaments open for instant one-tap registration. Paid entry tournaments are transparently marked in ₹ and remain gated until a verified Indian payment gateway is configured by the organizer—we never fake deposits.",
            category = "fees",
            sortOrder = 2
        ),
        FaqItem(
            id = "faq_room",
            question = "When and where do I get the Custom Room ID & Password?",
            answer = "Room credentials appear inside My Tournaments and the Tournament Detail Room Card only at or after the scheduled reveal time (typically 15 minutes before match start) for confirmed participants.",
            category = "room_access",
            sortOrder = 3
        ),
        FaqItem(
            id = "faq_rules",
            question = "What rules apply to Solo, Duo, Squad, and Clash Squad?",
            answer = "Emulators, hacks, third-party scripts, and cross-team collusion are strictly banned. Screenshots of match results or suspected cheaters can be submitted directly via the Anti-Cheat Report or Support Ticket forms.",
            category = "rules",
            sortOrder = 4
        ),
        FaqItem(
            id = "faq_results",
            question = "How are Kills, Placement Points, and Leaderboard Rankings calculated?",
            answer = "Placement points plus kill points (2 points per kill by default, or per tournament rulebook) are verified by Admins from official match screenshots before rankings are published.",
            category = "results",
            sortOrder = 5
        ),
        FaqItem(
            id = "faq_prizes",
            question = "How are ₹ prize winnings distributed?",
            answer = "Once match results are verified by an administrator, winnings are credited directly to your DREAD EMPIRE ₹ Wallet ledger with a verifiable transaction record and notification.",
            category = "prizes",
            sortOrder = 6
        ),
        FaqItem(
            id = "faq_refunds",
            question = "What if a match is cancelled or I face a payment issue?",
            answer = "Create an Urgent Support Ticket under Payment & Refund Issue with your Ticket/Match details and screenshot evidence. Support staff prioritize payment and live-room disputes.",
            category = "refunds",
            sortOrder = 7
        )
    )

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
