package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.friendlyFirestoreMessage
import com.example.data.model.AdminRole
import com.example.data.model.Announcement
import com.example.data.model.AntiCheatReport
import com.example.data.model.SupportConfig
import com.example.data.model.Team
import com.example.data.model.Tournament
import com.example.data.model.TournamentRegistration
import com.example.data.model.TournamentResult
import com.example.data.model.UiState
import com.example.data.model.UserNotification
import com.example.data.model.UserPrivateInfo
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import com.example.data.model.WalletTransaction
import com.example.data.repository.PlayerRepository
import com.example.data.repository.RoomFetchResult
import com.example.data.repository.SupportRepository
import com.example.data.repository.TournamentRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainArenaViewModel(
    private val playerRepository: PlayerRepository,
    private val tournamentRepository: TournamentRepository,
    private val supportRepository: SupportRepository,
    val currentUserId: String
) : ViewModel() {

    val isSuperAdmin: Boolean = playerRepository.isSuperAdminCurrent()

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        playerRepository.observeUserProfile(currentUserId)
            .toUiStateFlow("observeUserProfile", null)

    val privateInfoState: StateFlow<UserPrivateInfo?> =
        playerRepository.observePrivateInfo(currentUserId)
            .safeCatch("observePrivateInfo", null)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

    val adminRoleState: StateFlow<AdminRole?> =
        playerRepository.observeAdminRole(currentUserId)
            .safeCatch("observeAdminRole", null)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

    val isAdmin: StateFlow<Boolean> = adminRoleState
        .map { role -> isSuperAdmin || (role?.role in listOf("super_admin", "admin")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), isSuperAdmin)

    val isSupportStaff: StateFlow<Boolean> = adminRoleState
        .map { role -> isSuperAdmin || (role?.role in listOf("super_admin", "admin", "support_agent")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), isSuperAdmin)

    val tournamentsState: StateFlow<UiState<List<Tournament>>> =
        tournamentRepository.observeTournaments()
            .toUiStateFlow("observeTournaments", UiState.Loading)

    val myRegistrationsState: StateFlow<List<TournamentRegistration>> =
        tournamentRepository.observeMyRegistrations(currentUserId)
            .safeCatch("observeMyRegistrations", emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val myTeamState: StateFlow<Team?> =
        playerRepository.observeMyTeam(currentUserId)
            .safeCatch("observeMyTeam", null)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

    val walletState: StateFlow<Wallet?> =
        playerRepository.observeWallet(currentUserId)
            .safeCatch("observeWallet", null)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

    val transactionsState: StateFlow<List<WalletTransaction>> =
        playerRepository.observeWalletTransactions(currentUserId)
            .safeCatch("observeWalletTransactions", emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val announcementsState: StateFlow<List<Announcement>> =
        playerRepository.observeAnnouncements()
            .safeCatch("observeAnnouncements", emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val notificationsState: StateFlow<List<UserNotification>> =
        playerRepository.observeNotifications(currentUserId)
            .safeCatch("observeNotifications", emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val myReportsState: StateFlow<List<AntiCheatReport>> =
        playerRepository.observeMyReports(currentUserId)
            .safeCatch("observeMyReports", emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val supportConfigState: StateFlow<SupportConfig> =
        supportRepository.observeSupportConfig()
            .safeCatch("observeSupportConfig", SupportConfig())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), SupportConfig())

    private val _selectedResultsTournamentId = MutableStateFlow<String?>(null)
    val selectedResultsState: StateFlow<UiState<List<TournamentResult>>> =
        _selectedResultsTournamentId.flatMapLatest { tid ->
            if (tid.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else tournamentRepository.observeTournamentResults(tid)
                .map<List<TournamentResult>, UiState<List<TournamentResult>>> { UiState.Success(it) }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    emit(UiState.Error(friendlyFirestoreMessage(error, "Unable to load match leaderboard.")))
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), UiState.Success(emptyList()))

    private val _roomResultMap = MutableStateFlow<Map<String, RoomFetchResult>>(emptyMap())
    val roomResultMap: StateFlow<Map<String, RoomFetchResult>> = _roomResultMap.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    val unreadAlertsCount: StateFlow<Int> = combine(notificationsState) { arr ->
        arr[0].count { !it.read }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), 0)

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun selectTournamentForResults(tournamentId: String?) {
        _selectedResultsTournamentId.value = tournamentId
    }

    fun savePlayerProfile(ign: String, ffUid: String, gameVersion: String) {
        viewModelScope.launch {
            _busy.value = true
            val res = playerRepository.ensurePlayerInitialized(ign, ffUid, gameVersion)
            _busy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Player profile saved." },
                onFailure = { friendlyFirestoreMessage(it, "Could not save profile.") }
            )
        }
    }

    fun updateAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            playerRepository.updateAlertsPreference(enabled)
        }
    }

    fun createTeam(name: String, tag: String, captainIgn: String) {
        viewModelScope.launch {
            _busy.value = true
            val res = playerRepository.createTeam(name, tag, captainIgn)
            _busy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { code -> "Squad created! Invite Code: $code" },
                onFailure = { friendlyFirestoreMessage(it, "Could not create squad.") }
            )
        }
    }

    fun joinTeam(code: String, playerIgn: String) {
        viewModelScope.launch {
            _busy.value = true
            val res = playerRepository.joinTeamByCode(code, playerIgn)
            _busy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { teamName -> "Joined squad $teamName." },
                onFailure = { friendlyFirestoreMessage(it, "Could not join squad.") }
            )
        }
    }

    fun leaveTeam(team: Team) {
        viewModelScope.launch {
            _busy.value = true
            val res = playerRepository.leaveTeam(team)
            _busy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Updated squad membership." },
                onFailure = { friendlyFirestoreMessage(it, "Unable to leave squad.") }
            )
        }
    }

    fun registerForTournament(tournament: Tournament, profile: UserProfile, team: Team?) {
        viewModelScope.launch {
            _busy.value = true
            val res = tournamentRepository.registerForTournament(tournament, profile, team)
            _busy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Registered for ${tournament.title}." },
                onFailure = { friendlyFirestoreMessage(it, "Registration failed.") }
            )
        }
    }

    fun cancelRegistration(tournament: Tournament) {
        viewModelScope.launch {
            _busy.value = true
            val res = tournamentRepository.cancelRegistration(tournament)
            _busy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Registration cancelled." },
                onFailure = { friendlyFirestoreMessage(it, "Could not cancel registration.") }
            )
        }
    }

    fun fetchRoomDetails(tournamentId: String) {
        viewModelScope.launch {
            val result = tournamentRepository.getRoomCredentials(tournamentId)
            _roomResultMap.value = _roomResultMap.value + (tournamentId to result)
        }
    }

    fun submitAntiCheatReport(
        reporterIgn: String,
        accusedFfUid: String,
        tournamentId: String?,
        reason: String,
        description: String,
        evidenceThumb: String?
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = playerRepository.submitAntiCheatReport(
                reporterIgn, accusedFfUid, tournamentId, reason, description, evidenceThumb
            )
            _busy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Anti-cheat report submitted for review." },
                onFailure = { friendlyFirestoreMessage(it, "Could not submit report.") }
            )
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            playerRepository.markNotificationRead(notifId)
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(tagName: String, initialData: T?): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                Log.w(TAG, "$tagName failed", fsErr ?: error)
                emit(UiState.Error(friendlyFirestoreMessage(error, "Unable to sync data.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT),
                initialValue = if (initialData != null) UiState.Loading else UiState.Loading
            )

    private fun <T> Flow<T>.toUiStateFlow(tagName: String, initialState: UiState<T>): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                Log.w(TAG, "$tagName failed", fsErr ?: error)
                emit(UiState.Error(friendlyFirestoreMessage(error, "Unable to sync data.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT),
                initialValue = initialState
            )

    private fun <T> Flow<T>.safeCatch(tagName: String, fallback: T): Flow<T> =
        this.catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "$tagName stream error", fsErr ?: error)
            emit(fallback)
        }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "MainArenaVM"
        const val STOP_TIMEOUT = 5000L
    }
}
