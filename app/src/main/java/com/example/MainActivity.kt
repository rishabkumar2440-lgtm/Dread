package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.signOut
import com.example.data.firebase.authStateFlow
import com.example.data.model.Tournament
import com.example.data.model.UiState
import com.example.data.repository.PlayerRepository
import com.example.data.repository.SupportRepository
import com.example.data.repository.TournamentRepository
import com.example.ui.components.formatTimestamp
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerSupportScreen
import com.example.ui.screens.HomeArenaScreen
import com.example.ui.screens.LeaderboardAndReportsScreen
import com.example.ui.screens.TournamentsScreen
import com.example.ui.screens.WalletAndProfileScreen
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.DreadEmpireTheme
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.VoidBlack
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.MainArenaViewModel
import com.example.ui.viewmodel.SupportViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class DreadDestination(
    val label: String,
    val icon: ImageVector,
    val tag: String
) {
    ARENA("Arena", Icons.Default.Home, "nav_arena"),
    TOURNAMENTS("Brackets", Icons.Default.EmojiEvents, "nav_tournaments"),
    RANKS("Ranks", Icons.Default.Leaderboard, "nav_ranks"),
    SUPPORT("Support", Icons.Default.SupportAgent, "nav_support"),
    PROFILE("Profile", Icons.Default.Person, "nav_profile")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DreadEmpireTheme {
                DreadEmpireApp()
            }
        }
    }
}

@Composable
fun DreadEmpireApp() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedEmpireShell(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedEmpireShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mainVm: MainArenaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                MainArenaViewModel(
                    playerRepository = PlayerRepository(db),
                    tournamentRepository = TournamentRepository(db),
                    supportRepository = SupportRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val supportVm: SupportViewModel = viewModel(
        key = "sup_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                SupportViewModel(
                    supportRepository = SupportRepository(db),
                    playerRepository = PlayerRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val adminVm: AdminViewModel = viewModel(
        key = "adm_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                AdminViewModel(
                    playerRepository = PlayerRepository(db),
                    tournamentRepository = TournamentRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val profileState by mainVm.userProfileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val privateInfo by mainVm.privateInfoState.collectAsStateWithLifecycle()
    val isAdmin by mainVm.isAdmin.collectAsStateWithLifecycle()
    val isSupportStaff by mainVm.isSupportStaff.collectAsStateWithLifecycle()
    val tournamentsState by mainVm.tournamentsState.collectAsStateWithLifecycle()
    val registrations by mainVm.myRegistrationsState.collectAsStateWithLifecycle()
    val team by mainVm.myTeamState.collectAsStateWithLifecycle()
    val wallet by mainVm.walletState.collectAsStateWithLifecycle()
    val transactions by mainVm.transactionsState.collectAsStateWithLifecycle()
    val announcements by mainVm.announcementsState.collectAsStateWithLifecycle()
    val notifications by mainVm.notificationsState.collectAsStateWithLifecycle()
    val unreadAlerts by mainVm.unreadAlertsCount.collectAsStateWithLifecycle()
    val myReports by mainVm.myReportsState.collectAsStateWithLifecycle()
    val selectedResultsState by mainVm.selectedResultsState.collectAsStateWithLifecycle()
    val roomResults by mainVm.roomResultMap.collectAsStateWithLifecycle()
    val mainBusy by mainVm.busy.collectAsStateWithLifecycle()
    val mainMessage by mainVm.actionMessage.collectAsStateWithLifecycle()

    val supportConfig by supportVm.supportConfig.collectAsStateWithLifecycle()
    val faqs by supportVm.faqsState.collectAsStateWithLifecycle()
    val myTicketsState by supportVm.myTicketsState.collectAsStateWithLifecycle()
    val staffTicketsState by supportVm.staffTicketsState.collectAsStateWithLifecycle()
    val activeTicket by supportVm.activeTicket.collectAsStateWithLifecycle()
    val activeMessagesState by supportVm.activeMessagesState.collectAsStateWithLifecycle()
    val supportBusy by supportVm.busy.collectAsStateWithLifecycle()
    val supportMessage by supportVm.statusMessage.collectAsStateWithLifecycle()

    val allUsers by adminVm.allUsers.collectAsStateWithLifecycle()
    val allReports by adminVm.allReports.collectAsStateWithLifecycle()
    val allAdminRoles by adminVm.allAdminRoles.collectAsStateWithLifecycle()
    val adminBusy by adminVm.busy.collectAsStateWithLifecycle()
    val adminMessage by adminVm.adminMessage.collectAsStateWithLifecycle()

    var currentDestination by remember { mutableStateOf(DreadDestination.ARENA) }
    var selectedTournament by remember { mutableStateOf<Tournament?>(null) }
    var showAdminConsole by remember { mutableStateOf(false) }
    var showAlertsDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(mainMessage) {
        if (!mainMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(mainMessage!!)
            mainVm.clearMessage()
        }
    }
    LaunchedEffect(supportMessage) {
        if (!supportMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(supportMessage!!)
            supportVm.clearStatusMessage()
        }
    }
    LaunchedEffect(adminMessage) {
        if (!adminMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(adminMessage!!)
            adminVm.clearMessage()
        }
    }

    if (showAdminConsole && isSupportStaff) {
        Scaffold(
            containerColor = VoidBlack,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                AdminDashboardScreen(
                    isAdmin = isAdmin,
                    isSuperAdmin = adminVm.isSuperAdmin,
                    currentUserId = currentUserId,
                    currentStaffName = profile?.ign ?: Firebase.auth.currentUser?.displayName ?: "DREAD Staff",
                    tournaments = (tournamentsState as? UiState.Success)?.data ?: emptyList(),
                    announcements = announcements,
                    allUsers = allUsers,
                    allReports = allReports,
                    allAdminRoles = allAdminRoles,
                    staffTicketsState = staffTicketsState,
                    activeTicket = activeTicket,
                    activeMessagesState = activeMessagesState,
                    supportConfig = supportConfig,
                    faqs = faqs,
                    busy = adminBusy || supportBusy,
                    onBack = {
                        supportVm.closeActiveTicket()
                        showAdminConsole = false
                    },
                    onSeedTournaments = { adminVm.seedStarterTournaments() },
                    onSaveTournament = { id, t, m, g, map, fee, prize, kill, mt, rt, slots, st, r, w, p ->
                        adminVm.saveTournament(id, t, m, g, map, fee, prize, kill, mt, rt, slots, st, r, w, p)
                    },
                    onDeleteTournament = { adminVm.deleteTournament(it) },
                    onPublishRoom = { tid, rid, rpass, rev, notes ->
                        adminVm.publishRoomCredentials(tid, rid, rpass, rev, notes)
                    },
                    onPublishResultRow = { tid, uid, name, ff, rank, kills, place, prize ->
                        adminVm.publishResultEntry(tid, uid, name, ff, rank, kills, place, prize)
                    },
                    onCreditPrize = { uid, amt, title, note ->
                        adminVm.creditPrize(uid, amt, title, note)
                    },
                    onSetAccountStatus = { uid, susp -> adminVm.setAccountStatus(uid, susp) },
                    onPostAnnouncement = { t, b, c, pin -> adminVm.postAnnouncement(t, b, c, pin) },
                    onDeleteAnnouncement = { adminVm.deleteAnnouncement(it) },
                    onUpdateReportStatus = { id, st, note -> adminVm.updateReportStatus(id, st, note) },
                    onAssignRole = { uid, em, nm, r -> adminVm.assignRole(uid, em, nm, r) },
                    onRemoveRole = { adminVm.removeRole(it) },
                    onOpenStaffTicket = { supportVm.openTicket(it, asStaff = true) },
                    onCloseStaffTicket = { supportVm.closeActiveTicket() },
                    onSendStaffMessage = { tkt, nm, staff, body, att, done ->
                        supportVm.sendMessage(tkt, nm, staff, body, att, done)
                    },
                    onUpdateTicketControls = { tkt, st, prio, aUid, aName ->
                        supportVm.updateTicketStaffControls(tkt, st, prio, aUid, aName)
                    },
                    onSaveSupportConfig = { supportVm.saveSupportConfig(it) },
                    onSaveFaq = { id, q, a, c, ord -> supportVm.saveFaq(id, q, a, c, ord) },
                    onDeleteFaq = { supportVm.deleteFaq(it) }
                )
            }
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            containerColor = VoidBlack,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && activeTicket == null) {
                    NavigationBar(
                        containerColor = TacticalSlate,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        DreadDestination.entries.forEach { dest ->
                            NavigationBarItem(
                                selected = currentDestination == dest,
                                onClick = { currentDestination = dest },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = CyanContainer
                                ),
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && activeTicket == null) {
                    NavigationRail(containerColor = TacticalSlate) {
                        DreadDestination.entries.forEach { dest ->
                            NavigationRailItem(
                                selected = currentDestination == dest,
                                onClick = { currentDestination = dest },
                                icon = { Icon(dest.icon, contentDescription = dest.label) },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = CyanContainer
                                ),
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentDestination) {
                        DreadDestination.ARENA -> HomeArenaScreen(
                            profileState = profileState,
                            tournamentsState = tournamentsState,
                            registrations = registrations,
                            announcements = announcements,
                            wallet = wallet,
                            unreadAlerts = unreadAlerts,
                            busy = mainBusy,
                            onSaveProfile = { i, u, v -> mainVm.savePlayerProfile(i, u, v) },
                            onOpenTournament = {
                                selectedTournament = it
                                currentDestination = DreadDestination.TOURNAMENTS
                            },
                            onOpenSupport = { currentDestination = DreadDestination.SUPPORT },
                            onOpenNotifications = { showAlertsDialog = true },
                            onOpenLeaderboard = { currentDestination = DreadDestination.RANKS }
                        )
                        DreadDestination.TOURNAMENTS -> TournamentsScreen(
                            tournamentsState = tournamentsState,
                            registrations = registrations,
                            profile = profile,
                            team = team,
                            roomResults = roomResults,
                            busy = mainBusy,
                            selectedTournament = selectedTournament,
                            onSelectTournament = { selectedTournament = it },
                            onRegister = { t, p, tm -> mainVm.registerForTournament(t, p, tm) },
                            onCancelRegistration = { mainVm.cancelRegistration(it) },
                            onFetchRoom = { mainVm.fetchRoomDetails(it) }
                        )
                        DreadDestination.RANKS -> LeaderboardAndReportsScreen(
                            tournamentsState = tournamentsState,
                            resultsState = selectedResultsState,
                            myReports = myReports,
                            profile = profile,
                            supportConfig = supportConfig,
                            busy = mainBusy,
                            onSelectTournamentForResults = { mainVm.selectTournamentForResults(it) },
                            onSubmitAntiCheatReport = { ign, uid, tid, r, d, th ->
                                mainVm.submitAntiCheatReport(ign, uid, tid, r, d, th)
                            }
                        )
                        DreadDestination.SUPPORT -> CustomerSupportScreen(
                            profile = profile,
                            supportConfig = supportConfig,
                            faqs = faqs,
                            myTicketsState = myTicketsState,
                            activeTicket = activeTicket,
                            activeMessagesState = activeMessagesState,
                            busy = supportBusy,
                            onCreateTicket = { ign, cat, sub, desc, th, done ->
                                supportVm.createTicket(ign, cat, sub, desc, th, done)
                            },
                            onOpenTicket = { supportVm.openTicket(it, asStaff = false) },
                            onCloseTicket = { supportVm.closeActiveTicket() },
                            onSendMessage = { tkt, nm, staff, body, att, done ->
                                supportVm.sendMessage(tkt, nm, staff, body, att, done)
                            }
                        )
                        DreadDestination.PROFILE -> WalletAndProfileScreen(
                            profile = profile,
                            privateInfo = privateInfo,
                            team = team,
                            wallet = wallet,
                            transactions = transactions,
                            notifications = notifications,
                            supportConfig = supportConfig,
                            isAdminOrStaff = isSupportStaff,
                            busy = mainBusy,
                            onSaveProfile = { i, u, v -> mainVm.savePlayerProfile(i, u, v) },
                            onCreateTeam = { n, tag, ign -> mainVm.createTeam(n, tag, ign) },
                            onJoinTeam = { code, ign -> mainVm.joinTeam(code, ign) },
                            onLeaveTeam = { mainVm.leaveTeam(it) },
                            onToggleAlerts = { mainVm.updateAlertsEnabled(it) },
                            onMarkNotificationRead = { mainVm.markNotificationRead(it) },
                            onOpenSupport = { currentDestination = DreadDestination.SUPPORT },
                            onOpenAdminConsole = { showAdminConsole = true },
                            onSignOut = {
                                signOut(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAlertsDialog) {
        AlertDialog(
            onDismissRequest = { showAlertsDialog = false },
            containerColor = ElevatedCarbon,
            title = { Text("Notifications", color = ElectricCyan) },
            text = {
                if (notifications.isEmpty()) {
                    Text("No tournament or support notifications yet.")
                } else {
                    androidx.compose.foundation.layout.Column(
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                    ) {
                        notifications.take(6).forEach { n ->
                            androidx.compose.foundation.layout.Column {
                                Text(n.title, style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                                Text(n.message, style = MaterialTheme.typography.bodySmall)
                                Text(formatTimestamp(n.createdAt), style = MaterialTheme.typography.labelSmall)
                            }
                            if (!n.read) {
                                mainVm.markNotificationRead(n.id)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAlertsDialog = false }) {
                    Text("Close", color = ElectricCyan)
                }
            }
        )
    }
}
