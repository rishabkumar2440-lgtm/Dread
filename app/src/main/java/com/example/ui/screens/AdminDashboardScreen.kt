package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminRole
import com.example.data.model.Announcement
import com.example.data.model.AntiCheatReport
import com.example.data.model.FaqCategory
import com.example.data.model.FaqItem
import com.example.data.model.SupportConfig
import com.example.data.model.SupportMessage
import com.example.data.model.SupportTicket
import com.example.data.model.TicketStatus
import com.example.data.model.Tournament
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.Base64Thumbnail
import com.example.ui.components.DreadCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TicketStatusPill
import com.example.ui.components.TournamentStatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.DeepCyanInk
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TacticalSlate

@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    isSuperAdmin: Boolean,
    currentUserId: String,
    currentStaffName: String,
    tournaments: List<Tournament>,
    announcements: List<Announcement>,
    allUsers: List<UserProfile>,
    allReports: List<AntiCheatReport>,
    allAdminRoles: List<AdminRole>,
    staffTicketsState: UiState<List<SupportTicket>>,
    activeTicket: SupportTicket?,
    activeMessagesState: UiState<List<SupportMessage>>,
    supportConfig: SupportConfig,
    faqs: List<FaqItem>,
    busy: Boolean,
    onBack: () -> Unit,
    onSeedTournaments: () -> Unit,
    onSaveTournament: (String?, String, String, String, String, Long, Long, Long, Long, Long, Long, String, String, String?, String?) -> Unit,
    onDeleteTournament: (String) -> Unit,
    onPublishRoom: (String, String, String, Long, String?) -> Unit,
    onPublishResultRow: (String, String, String, String, Long, Long, Long, Long) -> Unit,
    onCreditPrize: (String, Long, String, String?) -> Unit,
    onSetAccountStatus: (String, Boolean) -> Unit,
    onPostAnnouncement: (String, String, String, Boolean) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onUpdateReportStatus: (String, String, String?) -> Unit,
    onAssignRole: (String, String, String, String) -> Unit,
    onRemoveRole: (String) -> Unit,
    onOpenStaffTicket: (SupportTicket) -> Unit,
    onCloseStaffTicket: () -> Unit,
    onSendStaffMessage: (SupportTicket, String, Boolean, String, String?, () -> Unit) -> Unit,
    onUpdateTicketControls: (SupportTicket, String, String, String?, String?) -> Unit,
    onSaveSupportConfig: (SupportConfig) -> Unit,
    onSaveFaq: (String?, String, String, String, Long) -> Unit,
    onDeleteFaq: (String) -> Unit
) {
    BackHandler {
        if (activeTicket != null) onCloseStaffTicket() else onBack()
    }

    if (activeTicket != null) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Staff Status & Assignment Control Header above TicketChatScreen
            Surface(color = TacticalSlate, border = BorderStroke(1.dp, SteelBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("STAFF TICKET CONTROLS", style = MaterialTheme.typography.labelLarge, color = ChampionshipGold)
                        OutlinedButton(
                            onClick = {
                                onUpdateTicketControls(
                                    activeTicket,
                                    "in_progress",
                                    activeTicket.priority,
                                    currentUserId,
                                    currentStaffName
                                )
                            },
                            modifier = Modifier.height(40.dp)
                        ) {
                            Text("Assign to Me", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TicketStatus.entries) { st ->
                            FilterChip(
                                selected = activeTicket.status == st.wireValue,
                                onClick = {
                                    onUpdateTicketControls(
                                        activeTicket,
                                        st.wireValue,
                                        activeTicket.priority,
                                        activeTicket.assignedAgentUid,
                                        activeTicket.assignedAgentName
                                    )
                                },
                                label = { Text(st.displayName) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onSendStaffMessage(
                                activeTicket,
                                currentStaffName,
                                true,
                                "Please attach a clear screenshot or match ID proof so our team can verify and resolve this faster.",
                                null
                            ) {}
                        },
                        modifier = Modifier.fillMaxWidth().height(42.dp)
                    ) {
                        Text("Request Additional Evidence", color = ChampionshipGold)
                    }
                }
            }
            TicketChatScreen(
                ticket = activeTicket,
                messagesState = activeMessagesState,
                senderName = currentStaffName,
                asSupportStaff = true,
                busy = busy,
                onBack = onCloseStaffTicket,
                onSendMessage = onSendStaffMessage
            )
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(if (isAdmin) 0 else 2) }
    var editingTournament by remember { mutableStateOf<Tournament?>(null) }
    var showCreateTournament by remember { mutableStateOf(false) }
    var roomTargetTournament by remember { mutableStateOf<Tournament?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = TacticalSlate, border = BorderStroke(1.dp, SteelBorder)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = ElectricCyan)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("DREAD EMPIRE COMMAND", style = MaterialTheme.typography.titleLarge, color = ChampionshipGold)
                    Text(
                        if (isSuperAdmin) "Super Admin Console" else if (isAdmin) "Admin Console" else "Support Agent Desk",
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan
                    )
                }
            }
        }

        TabRow(selectedTabIndex = selectedTab, containerColor = TacticalSlate, contentColor = ElectricCyan) {
            if (isAdmin) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Events") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Prizes & Bans") })
            }
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Support Desk") })
            if (isAdmin) {
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Config") })
            }
        }

        when (selectedTab) {
            0 -> AdminEventsTab(
                tournaments = tournaments,
                busy = busy,
                onSeedStarter = onSeedTournaments,
                onCreateNew = { showCreateTournament = true },
                onEdit = { editingTournament = it },
                onDelete = onDeleteTournament,
                onPublishRoom = { roomTargetTournament = it }
            )
            1 -> AdminPrizesAndIntegrityTab(
                tournaments = tournaments,
                announcements = announcements,
                users = allUsers,
                reports = allReports,
                busy = busy,
                onPublishResultRow = onPublishResultRow,
                onCreditPrize = onCreditPrize,
                onSetAccountStatus = onSetAccountStatus,
                onPostAnnouncement = onPostAnnouncement,
                onDeleteAnnouncement = onDeleteAnnouncement,
                onUpdateReportStatus = onUpdateReportStatus
            )
            2 -> AdminSupportDeskTab(
                staffTicketsState = staffTicketsState,
                onOpenTicket = onOpenStaffTicket
            )
            3 -> AdminConfigAndRolesTab(
                isSuperAdmin = isSuperAdmin,
                supportConfig = supportConfig,
                faqs = faqs,
                adminRoles = allAdminRoles,
                busy = busy,
                onSaveSupportConfig = onSaveSupportConfig,
                onSaveFaq = onSaveFaq,
                onDeleteFaq = onDeleteFaq,
                onAssignRole = onAssignRole,
                onRemoveRole = onRemoveRole
            )
        }
    }

    if (showCreateTournament || editingTournament != null) {
        TournamentEditorDialog(
            editing = editingTournament,
            onDismiss = {
                showCreateTournament = false
                editingTournament = null
            },
            onSave = onSaveTournament
        )
    }

    if (roomTargetTournament != null) {
        PublishRoomDialog(
            tournament = roomTargetTournament!!,
            onDismiss = { roomTargetTournament = null },
            onPublish = { rId, rPass, revealAt, notes ->
                onPublishRoom(roomTargetTournament!!.id, rId, rPass, revealAt, notes)
            }
        )
    }
}

@Composable
private fun AdminEventsTab(
    tournaments: List<Tournament>,
    busy: Boolean,
    onSeedStarter: () -> Unit,
    onCreateNew: () -> Unit,
    onEdit: (Tournament) -> Unit,
    onDelete: (String) -> Unit,
    onPublishRoom: (Tournament) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onCreateNew,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepCyanInk),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("admin_create_tournament_btn")
                ) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Create Tournament")
                }
                if (tournaments.isEmpty()) {
                    OutlinedButton(
                        onClick = onSeedStarter,
                        enabled = !busy,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Publish Starters", color = ChampionshipGold)
                    }
                }
            }
        }
        items(tournaments, key = { it.id }) { t ->
            DreadCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(t.modeEnum.displayName, CyanContainer, ElectricCyan)
                        TournamentStatusPill(t.status)
                    }
                    Text(t.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Entry: ${if (t.isFree) "FREE" else formatInr(t.entryFeeInr)} • Prize: ${formatInr(t.prizePoolInr)} • Slots: ${t.filledSlots}/${t.maxSlots}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChampionshipGold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onPublishRoom(t) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Key, null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Room ID", color = ElectricCyan)
                        }
                        IconButton(onClick = { onEdit(t) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Edit, "Edit Tournament", tint = ElectricCyan)
                        }
                        IconButton(onClick = { onDelete(t.id) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Delete, "Delete Tournament", tint = CrimsonAlert)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPrizesAndIntegrityTab(
    tournaments: List<Tournament>,
    announcements: List<Announcement>,
    users: List<UserProfile>,
    reports: List<AntiCheatReport>,
    busy: Boolean,
    onPublishResultRow: (String, String, String, String, Long, Long, Long, Long) -> Unit,
    onCreditPrize: (String, Long, String, String?) -> Unit,
    onSetAccountStatus: (String, Boolean) -> Unit,
    onPostAnnouncement: (String, String, String, Boolean) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onUpdateReportStatus: (String, String, String?) -> Unit
) {
    var selectedTourId by remember(tournaments) { mutableStateOf(tournaments.firstOrNull()?.id ?: "") }
    var resUid by remember { mutableStateOf("") }
    var resName by remember { mutableStateOf("") }
    var resFfUid by remember { mutableStateOf("") }
    var resRank by remember { mutableStateOf("1") }
    var resKills by remember { mutableStateOf("8") }
    var resPlacePts by remember { mutableStateOf("12") }
    var resPrize by remember { mutableStateOf("500") }

    var prizeTargetUid by remember { mutableStateOf("") }
    var prizeAmount by remember { mutableStateOf("") }
    var prizeTitle by remember { mutableStateOf("") }

    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Publish Leaderboard Row
        item {
            DreadCard(highlightBorder = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("PUBLISH LEADERBOARD RESULT ROW", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    if (tournaments.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(tournaments) { t ->
                                FilterChip(
                                    selected = selectedTourId == t.id,
                                    onClick = { selectedTourId = t.id },
                                    label = { Text(t.title) }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = resName, onValueChange = { resName = it }, label = { Text("Player/Squad") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = resFfUid, onValueChange = { resFfUid = it }, label = { Text("FF UID") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = resRank, onValueChange = { resRank = it.filter(Char::isDigit) }, label = { Text("Rank") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = resKills, onValueChange = { resKills = it.filter(Char::isDigit) }, label = { Text("Kills") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = resPlacePts, onValueChange = { resPlacePts = it.filter(Char::isDigit) }, label = { Text("Place Pts") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = resPrize, onValueChange = { resPrize = it.filter(Char::isDigit) }, label = { Text("Prize ₹") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = resUid, onValueChange = { resUid = it }, label = { Text("Firebase UID (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onPublishResultRow(
                                selectedTourId,
                                resUid,
                                resName,
                                resFfUid,
                                (resRank.toLongOrNull() ?: 1L).coerceIn(1L, 100L),
                                resKills.toLongOrNull() ?: 0L,
                                resPlacePts.toLongOrNull() ?: 0L,
                                resPrize.toLongOrNull() ?: 0L
                            )
                            resName = ""; resFfUid = ""
                        },
                        enabled = !busy && selectedTourId.isNotBlank() && resName.trim().length >= 2 && resFfUid.trim().length >= 4,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepCyanInk),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Publish Standing")
                    }
                }
            }
        }

        // Credit Prize to Player Wallet
        item {
            DreadCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CREDIT ₹ PRIZE TO PLAYER WALLET", style = MaterialTheme.typography.titleMedium, color = ChampionshipGold)
                    OutlinedTextField(value = prizeTargetUid, onValueChange = { prizeTargetUid = it }, label = { Text("Player Firebase UID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = prizeAmount, onValueChange = { prizeAmount = it.filter(Char::isDigit) }, label = { Text("Amount ₹") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = prizeTitle, onValueChange = { prizeTitle = it }, label = { Text("Prize Reason") }, singleLine = true, modifier = Modifier.weight(2f))
                    }
                    Button(
                        onClick = {
                            onCreditPrize(prizeTargetUid.trim(), prizeAmount.toLongOrNull() ?: 0L, prizeTitle, "Verified by Admin")
                            prizeAmount = ""; prizeTitle = ""
                        },
                        enabled = !busy && prizeTargetUid.isNotBlank() && (prizeAmount.toLongOrNull() ?: 0L) > 0 && prizeTitle.trim().length >= 2,
                        colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = DeepCyanInk),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Credit Verified Prize")
                    }
                }
            }
        }

        // Announcements
        item {
            DreadCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SEND ANNOUNCEMENT", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    OutlinedTextField(value = annTitle, onValueChange = { if (it.length <= 100) annTitle = it }, label = { Text("Headline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = annBody, onValueChange = { if (it.length <= 600) annBody = it }, label = { Text("Message") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onPostAnnouncement(annTitle, annBody, "tournament", true)
                            annTitle = ""; annBody = ""
                        },
                        enabled = !busy && annTitle.trim().length >= 3 && annBody.trim().length >= 5,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Broadcast Announcement")
                    }
                }
            }
        }

        items(announcements, key = { "ann_${it.id}" }) { ann ->
            DreadCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ann.title, style = MaterialTheme.typography.titleSmall)
                        Text(ann.body, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    }
                    IconButton(onClick = { onDeleteAnnouncement(ann.id) }) {
                        Icon(Icons.Default.Delete, "Delete Announcement", tint = CrimsonAlert)
                    }
                }
            }
        }

        // Player Accounts & Suspension
        if (users.isNotEmpty()) {
            item {
                HorizontalDivider(color = SteelBorder)
                SectionHeader("Player Accounts (${users.size})", "Tap suspend to block fraudulent accounts")
            }
            items(users, key = { "usr_${it.userId}" }) { u ->
                val isSuspended = u.accountStatus == "suspended"
                DreadCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${u.ign} • UID: ${u.ffUid}", style = MaterialTheme.typography.titleSmall)
                            Text("Auth UID: ${u.userId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = { prizeTargetUid = u.userId }) {
                                Text("Select for Prize Credit", color = ChampionshipGold)
                            }
                        }
                        OutlinedButton(
                            onClick = { onSetAccountStatus(u.userId, !isSuspended) },
                            border = BorderStroke(1.dp, if (isSuspended) NeonEmerald else CrimsonAlert),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                if (isSuspended) "Unsuspend" else "Suspend",
                                color = if (isSuspended) NeonEmerald else CrimsonAlert
                            )
                        }
                    }
                }
            }
        }

        // Anti-Cheat Reports Review
        if (reports.isNotEmpty()) {
            item {
                HorizontalDivider(color = SteelBorder)
                SectionHeader("Anti-Cheat & Dispute Reports (${reports.size})")
            }
            items(reports, key = { "rep_${it.id}" }) { r ->
                DreadCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Accused UID: ${r.accusedFfUid}", style = MaterialTheme.typography.titleSmall, color = CrimsonAlert)
                            StatusPill(r.status.uppercase(), CyanContainer, ElectricCyan)
                        }
                        Text("Reported by ${r.reporterIgn} • ${r.reason}", style = MaterialTheme.typography.bodySmall)
                        Text(r.description, style = MaterialTheme.typography.bodySmall)
                        if (!r.evidenceThumb.isNullOrBlank()) {
                            Base64Thumbnail(r.evidenceThumb, "Report Evidence", Modifier.fillMaxWidth().height(120.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onUpdateReportStatus(r.id, "investigating", "Under moderator review") }) {
                                Text("Investigate")
                            }
                            OutlinedButton(onClick = { onUpdateReportStatus(r.id, "resolved", "Action taken by Fair-Play team") }) {
                                Text("Resolve", color = NeonEmerald)
                            }
                            OutlinedButton(onClick = { onUpdateReportStatus(r.id, "dismissed", "Insufficient evidence") }) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSupportDeskTab(
    staffTicketsState: UiState<List<SupportTicket>>,
    onOpenTicket: (SupportTicket) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filterStatus by remember { mutableStateOf("all") }

    val tickets = ((staffTicketsState as? UiState.Success)?.data ?: emptyList()).filter { t ->
        val matchesStatus = when (filterStatus) {
            "all" -> true
            "urgent" -> t.isUrgent && t.status != "resolved" && t.status != "rejected"
            else -> t.status == filterStatus
        }
        val matchesQuery = search.isBlank() ||
            t.ticketCode.contains(search, true) ||
            t.subject.contains(search, true) ||
            t.playerIgn.contains(search, true)
        matchesStatus && matchesQuery
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search ticket ID, IGN, or subject") },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = ElectricCyan) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("all" to "All", "urgent" to "Urgent", "open" to "Open", "in_progress" to "In Progress", "resolved" to "Resolved")) { (key, label) ->
                    FilterChip(
                        selected = filterStatus == key,
                        onClick = { filterStatus = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (tickets.isEmpty()) {
            item {
                DreadCard {
                    Text(
                        "No support tickets match the current filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(tickets, key = { it.id }) { t ->
                DreadCard(
                    highlightBorder = t.isUrgent || t.unreadForStaff > 0,
                    onClick = { onOpenTicket(t) }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(t.ticketCode, CyanContainer, ElectricCyan)
                                if (t.isUrgent) StatusPill("URGENT", CrimsonAlert.copy(alpha = 0.2f), CrimsonAlert)
                                if (t.unreadForStaff > 0) StatusPill("${t.unreadForStaff} UNREAD", GoldContainer, ChampionshipGold)
                            }
                            TicketStatusPill(t.status)
                        }
                        Text("${t.subject} (${t.playerIgn})", style = MaterialTheme.typography.titleSmall)
                        Text(t.categoryEnum.displayName, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Text(t.lastMessagePreview.ifBlank { t.description }, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminConfigAndRolesTab(
    isSuperAdmin: Boolean,
    supportConfig: SupportConfig,
    faqs: List<FaqItem>,
    adminRoles: List<AdminRole>,
    busy: Boolean,
    onSaveSupportConfig: (SupportConfig) -> Unit,
    onSaveFaq: (String?, String, String, String, Long) -> Unit,
    onDeleteFaq: (String) -> Unit,
    onAssignRole: (String, String, String, String) -> Unit,
    onRemoveRole: (String) -> Unit
) {
    var whatsapp by remember(supportConfig) { mutableStateOf(supportConfig.whatsappUrl) }
    var telegram by remember(supportConfig) { mutableStateOf(supportConfig.telegramUrl) }
    var email by remember(supportConfig) { mutableStateOf(supportConfig.supportEmail) }
    var hours by remember(supportConfig) { mutableStateOf(supportConfig.availabilityHours) }
    var sla by remember(supportConfig) { mutableStateOf(supportConfig.expectedResponseTime) }

    var faqQ by remember { mutableStateOf("") }
    var faqA by remember { mutableStateOf("") }
    var faqCat by remember { mutableStateOf(FaqCategory.REGISTRATION.wireValue) }

    var staffUid by remember { mutableStateOf("") }
    var staffEmail by remember { mutableStateOf("") }
    var staffName by remember { mutableStateOf("") }
    var staffRole by remember { mutableStateOf("support_agent") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            DreadCard(highlightBorder = true) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CONFIGURABLE SUPPORT CHANNELS", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("WhatsApp Support Link (e.g. https://wa.me/...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = telegram, onValueChange = { telegram = it }, label = { Text("Telegram Support Link (e.g. https://t.me/...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Official Support Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Support Availability Hours") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sla, onValueChange = { sla = it }, label = { Text("Expected Response Time") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSaveSupportConfig(
                                supportConfig.copy(
                                    whatsappUrl = whatsapp,
                                    telegramUrl = telegram,
                                    supportEmail = email,
                                    availabilityHours = hours,
                                    expectedResponseTime = sla
                                )
                            )
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepCyanInk),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Save Support Configuration")
                    }
                }
            }
        }

        item {
            DreadCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ADD FAQ ENTRY", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(FaqCategory.entries) { c ->
                            FilterChip(selected = faqCat == c.wireValue, onClick = { faqCat = c.wireValue }, label = { Text(c.displayName) })
                        }
                    }
                    OutlinedTextField(value = faqQ, onValueChange = { faqQ = it }, label = { Text("Question") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = faqA, onValueChange = { faqA = it }, label = { Text("Answer") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSaveFaq(null, faqQ, faqA, faqCat, (faqs.size + 1).toLong())
                            faqQ = ""; faqA = ""
                        },
                        enabled = !busy && faqQ.trim().length >= 5 && faqA.trim().length >= 10,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Publish FAQ")
                    }
                }
            }
        }

        if (isSuperAdmin) {
            item {
                DreadCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("STAFF & ADMIN ROLE MANAGER (SUPER ADMIN)", style = MaterialTheme.typography.titleMedium, color = ChampionshipGold)
                        OutlinedTextField(value = staffUid, onValueChange = { staffUid = it }, label = { Text("Staff Firebase UID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = staffEmail, onValueChange = { staffEmail = it }, label = { Text("Staff Google Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = staffName, onValueChange = { staffName = it }, label = { Text("Staff Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = staffRole == "support_agent", onClick = { staffRole = "support_agent" }, label = { Text("Support Agent") })
                            FilterChip(selected = staffRole == "admin", onClick = { staffRole = "admin" }, label = { Text("Admin") })
                        }
                        Button(
                            onClick = {
                                onAssignRole(staffUid, staffEmail, staffName, staffRole)
                                staffUid = ""; staffEmail = ""; staffName = ""
                            },
                            enabled = !busy && staffUid.isNotBlank() && staffEmail.contains("@") && staffName.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = DeepCyanInk),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Assign Role")
                        }
                    }
                }
            }

            items(adminRoles, key = { "role_${it.userId}" }) { role ->
                DreadCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("${role.displayName} (${role.role})", style = MaterialTheme.typography.titleSmall)
                            Text(role.email, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onRemoveRole(role.userId) }) {
                            Icon(Icons.Default.Delete, "Remove Staff Role", tint = CrimsonAlert)
                        }
                    }
                }
            }
        }
    }
}
