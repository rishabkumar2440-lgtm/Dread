package com.example.data.model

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

enum class TournamentMode(val wireValue: String, val displayName: String, val teamSizeLabel: String) {
    SOLO("solo", "Solo", "1 Player"),
    DUO("duo", "Duo", "2 Players"),
    SQUAD("squad", "Squad", "4 Players"),
    CLASH_SQUAD("clash_squad", "Clash Squad", "4v4 Tactical");

    companion object {
        fun fromWire(value: String): TournamentMode =
            entries.firstOrNull { it.wireValue == value } ?: SOLO
    }
}

enum class TournamentStatus(val wireValue: String, val displayName: String) {
    UPCOMING("upcoming", "Upcoming"),
    LIVE("live", "Live Now"),
    COMPLETED("completed", "Completed"),
    CANCELLED("cancelled", "Cancelled");

    companion object {
        fun fromWire(value: String): TournamentStatus =
            entries.firstOrNull { it.wireValue == value } ?: UPCOMING
    }
}

enum class TicketCategory(
    val wireValue: String,
    val displayName: String,
    val defaultPriority: String
) {
    TOURNAMENT_REGISTRATION("tournament_registration", "Tournament Registration", "normal"),
    PAYMENT_REFUND("payment_refund", "Payment & Refund Issue", "urgent"),
    MISSING_PRIZE("missing_prize", "Missing Prizes or Winnings", "urgent"),
    LEADERBOARD_RESULTS("leaderboard_results", "Incorrect Results / Points", "normal"),
    ROOM_ACCESS("room_access", "Room ID & Password Problem", "urgent"),
    ACCOUNT_LOGIN("account_login", "Account Login Issue", "normal"),
    CHEATING_COMPLAINT("cheating_complaint", "Cheating Report / Complaint", "normal"),
    TECHNICAL("technical", "Other Technical Issue", "normal");

    companion object {
        fun fromWire(value: String): TicketCategory =
            entries.firstOrNull { it.wireValue == value } ?: TECHNICAL
    }
}

enum class TicketStatus(val wireValue: String, val displayName: String) {
    OPEN("open", "Open"),
    IN_PROGRESS("in_progress", "In Progress"),
    RESOLVED("resolved", "Resolved"),
    REJECTED("rejected", "Rejected");

    companion object {
        fun fromWire(value: String): TicketStatus =
            entries.firstOrNull { it.wireValue == value } ?: OPEN
    }
}

enum class FaqCategory(val wireValue: String, val displayName: String) {
    REGISTRATION("registration", "Registration"),
    FEES("fees", "Entry Fees"),
    RULES("rules", "Tournament Rules"),
    REFUNDS("refunds", "Refunds"),
    RESULTS("results", "Results & Points"),
    ROOM_ACCESS("room_access", "Room Access"),
    PRIZES("prizes", "Prize Distribution");

    companion object {
        fun fromWire(value: String): FaqCategory =
            entries.firstOrNull { it.wireValue == value } ?: REGISTRATION
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val ign: String = "",
    val ffUid: String = "",
    val gameVersion: String = "Free Fire MAX",
    val teamId: String? = null,
    val teamName: String? = null,
    val accountStatus: String = "active",
    val matchesPlayed: Long = 0L,
    val totalWins: Long = 0L,
    val totalKills: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivateInfo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val alertsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "system",
    val read: Boolean = false,
    val targetId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminRole(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "support_agent",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val title: String = "",
    val mode: String = "solo",
    val gameTitle: String = "Free Fire MAX",
    val mapName: String = "Bermuda",
    val entryFeeInr: Long = 0L,
    val prizePoolInr: Long = 0L,
    val perKillInr: Long = 0L,
    val matchTimeMillis: Long = 0L,
    val roomRevealAtMillis: Long = 0L,
    val maxSlots: Long = 48L,
    val filledSlots: Long = 0L,
    val status: String = "upcoming",
    val rules: String = "",
    val winnerSummary: String? = null,
    val resultProofThumb: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val modeEnum: TournamentMode get() = TournamentMode.fromWire(mode)
    val statusEnum: TournamentStatus get() = TournamentStatus.fromWire(status)
    val availableSlots: Long get() = (maxSlots - filledSlots).coerceAtLeast(0L)
    val isFree: Boolean get() = entryFeeInr <= 0L
}

@Keep
@IgnoreExtraProperties
data class RoomCredentials(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val revealAt: Timestamp? = null,
    val notes: String? = null,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TournamentRegistration(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val mode: String = "solo",
    val ign: String = "",
    val ffUid: String = "",
    val teamId: String? = null,
    val teamName: String? = null,
    val entryFeeInr: Long = 0L,
    val paymentState: String = "free",
    val regStatus: String = "confirmed",
    val matchTimeMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TournamentResult(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val userId: String = "",
    val playerOrTeamName: String = "",
    val ffUid: String = "",
    val rank: Long = 1L,
    val kills: Long = 0L,
    val placementPoints: Long = 0L,
    val totalPoints: Long = 0L,
    val prizeInr: Long = 0L,
    val verified: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Team(
    @DocumentId val id: String = "",
    val name: String = "",
    val tag: String = "",
    val joinCode: String = "",
    val captainUid: String = "",
    val captainIgn: String = "",
    val memberUids: List<String> = emptyList(),
    val memberIgns: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Wallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val balanceInr: Long = 0L,
    val totalWinningsInr: Long = 0L,
    val totalDepositedInr: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txType: String = "prize",
    val amountInr: Long = 0L,
    val direction: String = "credit",
    val title: String = "",
    val referenceId: String? = null,
    val status: String = "completed",
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "tournament",
    val pinned: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AntiCheatReport(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val reporterIgn: String = "",
    val accusedFfUid: String = "",
    val tournamentId: String? = null,
    val reason: String = "",
    val description: String = "",
    val evidenceThumb: String? = null,
    val status: String = "open",
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val ticketCode: String = "",
    val userId: String = "",
    val playerIgn: String = "",
    val category: String = "technical",
    val priority: String = "normal",
    val status: String = "open",
    val subject: String = "",
    val description: String = "",
    val screenshotThumb: String? = null,
    val assignedAgentUid: String? = null,
    val assignedAgentName: String? = null,
    val lastMessagePreview: String = "",
    val unreadForPlayer: Long = 0L,
    val unreadForStaff: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: TicketCategory get() = TicketCategory.fromWire(category)
    val statusEnum: TicketStatus get() = TicketStatus.fromWire(status)
    val isUrgent: Boolean get() = priority == "urgent"
}

@Keep
@IgnoreExtraProperties
data class SupportMessage(
    @DocumentId val id: String = "",
    val ticketId: String = "",
    val ticketOwnerUid: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = "player",
    val body: String = "",
    val attachmentThumb: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FaqItem(
    @DocumentId val id: String = "",
    val question: String = "",
    val answer: String = "",
    val category: String = "registration",
    val sortOrder: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: FaqCategory get() = FaqCategory.fromWire(category)
}

@Keep
@IgnoreExtraProperties
data class SupportConfig(
    @DocumentId val id: String = "",
    val whatsappUrl: String = "",
    val telegramUrl: String = "",
    val supportEmail: String = "",
    val availabilityHours: String = "10:00 AM – 11:00 PM IST (Daily)",
    val expectedResponseTime: String = "Urgent tickets: under 30 mins • Standard: 2–6 hours",
    val privacyPolicyText: String = DEFAULT_PRIVACY_POLICY,
    val termsOfServiceText: String = DEFAULT_TERMS_OF_SERVICE,
    val fairPlayPolicyText: String = DEFAULT_FAIR_PLAY_POLICY,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val DEFAULT_PRIVACY_POLICY =
            "DREAD EMPIRE collects only your Google account identifier, verified email (stored in an isolated private record), Free Fire IGN, Free Fire UID, and match/support logs required to operate tournaments, prevent cheating, and distribute verified prizes. Support tickets and attachments are strictly private to you and authorized support staff."
        const val DEFAULT_TERMS_OF_SERVICE =
            "All tournaments disclose entry fees, prize pools, slot caps, and scoring rules prior to registration. Paid entries require a verified payment gateway configuration and are never simulated. DREAD EMPIRE is an independent community esports platform for Free Fire and Free Fire MAX players and is not affiliated with Garena."
        const val DEFAULT_FAIR_PLAY_POLICY =
            "Zero tolerance for hacks, scripts, teaming in solo matches, emulator bypass in mobile lobbies, or multi-account smurfing. Violations result in match disqualification, forfeiture of prizes, and permanent account suspension."
    }
}
