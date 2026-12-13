package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.friendlyFirestoreMessage
import com.example.data.model.FaqItem
import com.example.data.model.SupportConfig
import com.example.data.model.SupportMessage
import com.example.data.model.SupportTicket
import com.example.data.model.TicketCategory
import com.example.data.model.UiState
import com.example.data.repository.PlayerRepository
import com.example.data.repository.SupportRepository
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class SupportViewModel(
    private val supportRepository: SupportRepository,
    private val playerRepository: PlayerRepository,
    val currentUserId: String
) : ViewModel() {

    val isSuperAdmin: Boolean = playerRepository.isSuperAdminCurrent()

    private val isSupportStaffFlag = MutableStateFlow(isSuperAdmin)

    init {
        viewModelScope.launch {
            playerRepository.observeAdminRole(currentUserId)
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                }
                .collect { role ->
                    isSupportStaffFlag.value = isSuperAdmin || (role?.role in listOf("super_admin", "admin", "support_agent"))
                }
        }
    }

    val supportConfig: StateFlow<SupportConfig> = supportRepository.observeSupportConfig()
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            emit(SupportConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SupportConfig())

    val faqsState: StateFlow<List<FaqItem>> = supportRepository.observeFaqs()
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myTicketsState: StateFlow<UiState<List<SupportTicket>>> = supportRepository.observeMyTickets(currentUserId)
        .map<List<SupportTicket>, UiState<List<SupportTicket>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            Log.w("SupportVM", "observeMyTickets error", fsErr ?: error)
            emit(UiState.Error(friendlyFirestoreMessage(error, "Unable to load tickets.")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val staffTicketsState: StateFlow<UiState<List<SupportTicket>>> = isSupportStaffFlag
        .flatMapLatest { isStaff ->
            if (!isStaff) flowOf(UiState.Success(emptyList()))
            else supportRepository.observeStaffTickets(currentUserId, isSuperAdmin)
                .map<List<SupportTicket>, UiState<List<SupportTicket>>> { UiState.Success(it) }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    emit(UiState.Error(friendlyFirestoreMessage(error, "Unable to load staff tickets.")))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private val _activeTicket = MutableStateFlow<SupportTicket?>(null)
    val activeTicket: StateFlow<SupportTicket?> = _activeTicket.asStateFlow()

    val activeMessagesState: StateFlow<UiState<List<SupportMessage>>> = _activeTicket
        .flatMapLatest { ticket ->
            if (ticket == null) flowOf(UiState.Success(emptyList()))
            else supportRepository.observeTicketMessages(ticket.id, ticket.userId, isSuperAdmin)
                .map<List<SupportMessage>, UiState<List<SupportMessage>>> { UiState.Success(it) }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    emit(UiState.Error(friendlyFirestoreMessage(error, "Unable to load conversation.")))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun openTicket(ticket: SupportTicket, asStaff: Boolean) {
        _activeTicket.value = ticket
        viewModelScope.launch {
            supportRepository.markTicketRead(ticket.id, asStaff)
        }
    }

    fun closeActiveTicket() {
        _activeTicket.value = null
    }

    fun createTicket(
        playerIgn: String,
        category: TicketCategory,
        subject: String,
        description: String,
        screenshotThumb: String?,
        onCreated: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = supportRepository.createTicket(playerIgn, category, subject, description, screenshotThumb)
            _busy.value = false
            res.fold(
                onSuccess = {
                    _statusMessage.value = "Support ticket submitted."
                    onCreated()
                },
                onFailure = {
                    _statusMessage.value = friendlyFirestoreMessage(it, "Could not create support ticket.")
                }
            )
        }
    }

    fun sendMessage(
        ticket: SupportTicket,
        senderName: String,
        asSupportStaff: Boolean,
        body: String,
        attachmentThumb: String?,
        onSent: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = supportRepository.sendTicketMessage(ticket, senderName, asSupportStaff, body, attachmentThumb)
            _busy.value = false
            res.fold(
                onSuccess = { onSent() },
                onFailure = {
                    _statusMessage.value = friendlyFirestoreMessage(it, "Failed to send message.")
                }
            )
        }
    }

    fun updateTicketStaffControls(
        ticket: SupportTicket,
        newStatus: String,
        newPriority: String,
        assignedAgentUid: String?,
        assignedAgentName: String?
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = supportRepository.updateTicketStaffControls(
                ticket, newStatus, newPriority, assignedAgentUid, assignedAgentName
            )
            _busy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Ticket updated." },
                onFailure = { friendlyFirestoreMessage(it, "Could not update ticket.") }
            )
        }
    }

    fun saveSupportConfig(config: SupportConfig) {
        viewModelScope.launch {
            _busy.value = true
            val res = supportRepository.updateSupportConfig(config)
            _busy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Support configuration saved." },
                onFailure = { friendlyFirestoreMessage(it, "Could not save support config.") }
            )
        }
    }

    fun saveFaq(faqId: String?, question: String, answer: String, category: String, sortOrder: Long) {
        viewModelScope.launch {
            _busy.value = true
            val res = supportRepository.upsertFaq(faqId, question, answer, category, sortOrder)
            _busy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "FAQ saved." },
                onFailure = { friendlyFirestoreMessage(it, "Could not save FAQ.") }
            )
        }
    }

    fun deleteFaq(faqId: String) {
        viewModelScope.launch {
            val res = supportRepository.deleteFaq(faqId)
            _statusMessage.value = res.fold(
                onSuccess = { "FAQ removed." },
                onFailure = { friendlyFirestoreMessage(it, "Could not remove FAQ.") }
            )
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
