package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.friendlyFirestoreMessage
import com.example.data.model.AdminRole
import com.example.data.model.AntiCheatReport
import com.example.data.model.UserProfile
import com.example.data.repository.PlayerRepository
import com.example.data.repository.TournamentRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(
    private val playerRepository: PlayerRepository,
    private val tournamentRepository: TournamentRepository,
    val currentUserId: String
) : ViewModel() {

    val isSuperAdmin: Boolean = playerRepository.isSuperAdminCurrent()
    private val isAdminFlag = MutableStateFlow(isSuperAdmin)

    init {
        viewModelScope.launch {
            playerRepository.observeAdminRole(currentUserId)
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { role ->
                    isAdminFlag.value = isSuperAdmin || (role?.role in listOf("super_admin", "admin"))
                }
        }
    }

    val allUsers: StateFlow<List<UserProfile>> = isAdminFlag
        .flatMapLatest { allowed ->
            if (!allowed || !isSuperAdmin) flowOf(emptyList())
            else playerRepository.observeAllUsersForAdmin()
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allReports: StateFlow<List<AntiCheatReport>> = isAdminFlag
        .flatMapLatest { allowed ->
            if (!allowed || !isSuperAdmin) flowOf(emptyList())
            else playerRepository.observeAllReportsForAdmin()
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allAdminRoles: StateFlow<List<AdminRole>> = isAdminFlag
        .flatMapLatest { allowed ->
            if (!allowed || !isSuperAdmin) flowOf(emptyList())
            else playerRepository.observeAllAdminRoles()
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _adminMessage = MutableStateFlow<String?>(null)
    val adminMessage: StateFlow<String?> = _adminMessage.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun clearMessage() {
        _adminMessage.value = null
    }

    fun saveTournament(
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
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = tournamentRepository.saveTournament(
                existingId, title, mode, gameTitle, mapName, entryFeeInr,
                prizePoolInr, perKillInr, matchTimeMillis, roomRevealAtMillis,
                maxSlots, status, rules, winnerSummary, resultProofThumb
            )
            _busy.value = false
            _adminMessage.value = res.fold(
                onSuccess = { "Tournament saved." },
                onFailure = { friendlyFirestoreMessage(it, "Could not save tournament.") }
            )
        }
    }

    fun deleteTournament(tournamentId: String) {
        viewModelScope.launch {
            val res = tournamentRepository.deleteTournament(tournamentId)
            _adminMessage.value = res.fold(
                onSuccess = { "Tournament deleted." },
                onFailure = { friendlyFirestoreMessage(it, "Could not delete tournament.") }
            )
        }
    }

    fun seedStarterTournaments() {
        viewModelScope.launch {
            _busy.value = true
            val res = tournamentRepository.seedStarterTournaments()
            _busy.value = false
            _adminMessage.value = res.fold(
                onSuccess = { "Starter tournaments published." },
                onFailure = { friendlyFirestoreMessage(it, "Could not publish starter tournaments.") }
            )
        }
    }

    fun publishRoomCredentials(
        tournamentId: String,
        roomId: String,
        roomPassword: String,
        revealAtMillis: Long,
        notes: String?
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = tournamentRepository.publishRoomCredentials(
                tournamentId, roomId, roomPassword, revealAtMillis, notes
            )
            _busy.value = false
            _adminMessage.value = res.fold(
                onSuccess = { "Room ID & Password published." },
                onFailure = { friendlyFirestoreMessage(it, "Could not publish room details.") }
            )
        }
    }

    fun publishResultEntry(
        tournamentId: String,
        userId: String,
        playerOrTeamName: String,
        ffUid: String,
        rank: Long,
        kills: Long,
        placementPoints: Long,
        prizeInr: Long
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = tournamentRepository.publishResultEntry(
                tournamentId, userId, playerOrTeamName, ffUid, rank, kills, placementPoints, prizeInr
            )
            _busy.value = false
            _adminMessage.value = res.fold(
                onSuccess = { "Result row published." },
                onFailure = { friendlyFirestoreMessage(it, "Could not publish result row.") }
            )
        }
    }

    fun setAccountStatus(targetUid: String, suspended: Boolean) {
        viewModelScope.launch {
            val res = playerRepository.setAccountStatus(targetUid, suspended)
            _adminMessage.value = res.fold(
                onSuccess = { if (suspended) "Account suspended." else "Account reactivated." },
                onFailure = { friendlyFirestoreMessage(it, "Could not update account status.") }
            )
        }
    }

    fun creditPrize(targetUid: String, amountInr: Long, title: String, note: String?) {
        viewModelScope.launch {
            _busy.value = true
            val res = playerRepository.creditPrizeToPlayer(targetUid, amountInr, title, note)
            _busy.value = false
            _adminMessage.value = res.fold(
                onSuccess = { "Credited ₹$amountInr prize to player wallet." },
                onFailure = { friendlyFirestoreMessage(it, "Could not credit prize.") }
            )
        }
    }

    fun postAnnouncement(title: String, body: String, category: String, pinned: Boolean) {
        viewModelScope.launch {
            _busy.value = true
            val res = playerRepository.postAnnouncement(title, body, category, pinned)
            _busy.value = false
            _adminMessage.value = res.fold(
                onSuccess = { "Announcement posted." },
                onFailure = { friendlyFirestoreMessage(it, "Could not post announcement.") }
            )
        }
    }

    fun deleteAnnouncement(id: String) {
        viewModelScope.launch {
            val res = playerRepository.deleteAnnouncement(id)
            _adminMessage.value = res.fold(
                onSuccess = { "Announcement deleted." },
                onFailure = { friendlyFirestoreMessage(it, "Could not delete announcement.") }
            )
        }
    }

    fun updateReportStatus(reportId: String, status: String, note: String?) {
        viewModelScope.launch {
            val res = playerRepository.updateReportStatus(reportId, status, note)
            _adminMessage.value = res.fold(
                onSuccess = { "Report status updated." },
                onFailure = { friendlyFirestoreMessage(it, "Could not update report.") }
            )
        }
    }

    fun assignRole(targetUid: String, email: String, displayName: String, role: String) {
        viewModelScope.launch {
            val res = playerRepository.assignAdminRole(targetUid, email, displayName, role)
            _adminMessage.value = res.fold(
                onSuccess = { "Staff role assigned." },
                onFailure = { friendlyFirestoreMessage(it, "Could not assign role.") }
            )
        }
    }

    fun removeRole(targetUid: String) {
        viewModelScope.launch {
            val res = playerRepository.removeAdminRole(targetUid)
            _adminMessage.value = res.fold(
                onSuccess = { "Staff role removed." },
                onFailure = { friendlyFirestoreMessage(it, "Could not remove role.") }
            )
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
