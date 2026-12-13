package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Team
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentRegistration
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.RoomFetchResult
import com.example.ui.components.Base64Thumbnail
import com.example.ui.components.DreadCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TournamentStatusPill
import com.example.ui.components.formatDateTimeMillis
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.DeepCyanInk
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.VoltageCobalt

@Composable
fun TournamentsScreen(
    tournamentsState: UiState<List<Tournament>>,
    registrations: List<TournamentRegistration>,
    profile: UserProfile?,
    team: Team?,
    roomResults: Map<String, RoomFetchResult>,
    busy: Boolean,
    selectedTournament: Tournament?,
    onSelectTournament: (Tournament?) -> Unit,
    onRegister: (Tournament, UserProfile, Team?) -> Unit,
    onCancelRegistration: (Tournament) -> Unit,
    onFetchRoom: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedMode by remember { mutableStateOf<TournamentMode?>(null) }

    val confirmedIds = remember(registrations) {
        registrations.filter { it.regStatus == "confirmed" }.map { it.tournamentId }.toSet()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = TacticalSlate,
            contentColor = ElectricCyan
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("All Brackets", style = MaterialTheme.typography.titleSmall) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    val activeCount = confirmedIds.size
                    Text("My Tournaments ($activeCount)", style = MaterialTheme.typography.titleSmall)
                }
            )
        }

        if (selectedTab == 0) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedMode == null,
                        onClick = { selectedMode = null },
                        label = { Text("All Modes") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanContainer,
                            selectedLabelColor = ElectricCyan,
                            containerColor = ElevatedCarbon
                        )
                    )
                }
                items(TournamentMode.entries) { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = { selectedMode = mode },
                        label = { Text(mode.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanContainer,
                            selectedLabelColor = ElectricCyan,
                            containerColor = ElevatedCarbon
                        )
                    )
                }
            }

            when (tournamentsState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ElectricCyan)
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.padding(16.dp)) {
                        Text(tournamentsState.message, color = CrimsonAlert)
                    }
                }
                is UiState.Success -> {
                    val list = tournamentsState.data.filter {
                        selectedMode == null || it.modeEnum == selectedMode
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (list.isEmpty()) {
                            item {
                                DreadCard {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.EmojiEvents, null, tint = ElectricCyan, modifier = Modifier.size(34.dp))
                                        Text("No ${selectedMode?.displayName ?: ""} Tournaments Yet", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "Check back soon or ask an Admin to create a new lobby.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(list, key = { it.id }) { item ->
                                TournamentHomeCard(
                                    tournament = item,
                                    isRegistered = item.id in confirmedIds,
                                    onClick = { onSelectTournament(item) }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val tournamentsMap = ((tournamentsState as? UiState.Success)?.data ?: emptyList()).associateBy { it.id }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    SectionHeader(
                        title = "My Match Schedule & History",
                        subtitle = "Room ID & Password unlock at the scheduled reveal time"
                    )
                }
                if (registrations.isEmpty()) {
                    item {
                        DreadCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Schedule, null, tint = ElectricCyan, modifier = Modifier.size(34.dp))
                                Text("No Registrations Yet", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Register for an upcoming Solo, Duo, Squad, or Clash Squad bracket to see your schedule and room details here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(registrations, key = { it.id }) { reg ->
                        val linkedTournament = tournamentsMap[reg.tournamentId]
                        DreadCard(
                            highlightBorder = reg.regStatus == "confirmed",
                            onClick = { if (linkedTournament != null) onSelectTournament(linkedTournament) }
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill(TournamentMode.fromWire(reg.mode).displayName, CyanContainer, ElectricCyan)
                                    StatusPill(
                                        reg.regStatus.uppercase(),
                                        if (reg.regStatus == "confirmed") EmeraldContainer else CrimsonAlert.copy(alpha = 0.2f),
                                        if (reg.regStatus == "confirmed") NeonEmerald else CrimsonAlert
                                    )
                                }
                                Text(reg.tournamentTitle, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "IGN: ${reg.ign} (UID: ${reg.ffUid})" +
                                        if (!reg.teamName.isNullOrBlank()) " • Squad: ${reg.teamName}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Match Time: ${formatDateTimeMillis(reg.matchTimeMillis)} • Registered: ${formatTimestamp(reg.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan
                                )
                                if (reg.regStatus == "confirmed" && linkedTournament != null) {
                                    OutlinedButton(
                                        onClick = { onSelectTournament(linkedTournament) },
                                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Default.Key, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Check Room ID & Details", color = ElectricCyan)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedTournament != null) {
        TournamentDetailDialog(
            tournament = selectedTournament,
            isRegistered = selectedTournament.id in confirmedIds,
            profile = profile,
            team = team,
            roomFetchResult = roomResults[selectedTournament.id],
            busy = busy,
            onDismiss = { onSelectTournament(null) },
            onRegister = {
                if (profile != null) {
                    onRegister(selectedTournament, profile, team)
                }
            },
            onCancelRegistration = { onCancelRegistration(selectedTournament) },
            onFetchRoom = { onFetchRoom(selectedTournament.id) }
        )
    }
}

@Composable
fun TournamentDetailDialog(
    tournament: Tournament,
    isRegistered: Boolean,
    profile: UserProfile?,
    team: Team?,
    roomFetchResult: RoomFetchResult?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onRegister: () -> Unit,
    onCancelRegistration: () -> Unit,
    onFetchRoom: () -> Unit
) {
    val context = LocalContext.current

    LaunchedEffect(tournament.id, isRegistered) {
        if (isRegistered) {
            onFetchRoom()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCarbon,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(tournament.modeEnum.displayName, CyanContainer, ElectricCyan)
                    TournamentStatusPill(tournament.status)
                }
                Text(tournament.title, style = MaterialTheme.typography.headlineSmall)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TacticalSlate,
                    border = BorderStroke(1.dp, SteelBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DetailRow("Game & Map", "${tournament.gameTitle} • ${tournament.mapName}")
                        DetailRow("Mode", "${tournament.modeEnum.displayName} (${tournament.modeEnum.teamSizeLabel})")
                        DetailRow("Entry Fee", if (tournament.isFree) "FREE" else formatInr(tournament.entryFeeInr))
                        DetailRow("Prize Pool", formatInr(tournament.prizePoolInr))
                        if (tournament.perKillInr > 0L) {
                            DetailRow("Per Kill Reward", formatInr(tournament.perKillInr))
                        }
                        DetailRow("Match Schedule", formatDateTimeMillis(tournament.matchTimeMillis))
                        DetailRow("Room Reveal Time", formatDateTimeMillis(tournament.roomRevealAtMillis))
                        DetailRow("Slots", "${tournament.filledSlots}/${tournament.maxSlots} (${tournament.availableSlots} open)")
                    }
                }

                // Paid Entry Transparency Disclosure
                if (!tournament.isFree) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GoldContainer,
                        border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Paid Entry Disclosure: Entry fee is ${formatInr(tournament.entryFeeInr)}. Live payment gateway credentials must be configured by the organizer before paid slots can be charged. No simulated payments are permitted.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampionshipGold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Room ID & Password Section for Registered Players
                if (isRegistered) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TacticalSlate,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Key, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("CUSTOM ROOM ACCESS", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                                }
                                IconButton(
                                    onClick = onFetchRoom,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, "Refresh Room Details", tint = ElectricCyan)
                                }
                            }
                            when (roomFetchResult) {
                                is RoomFetchResult.Available -> {
                                    val creds = roomFetchResult.credentials
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("ROOM ID", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(creds.roomId, style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                                            Spacer(Modifier.height(4.dp))
                                            Text("PASSWORD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(creds.roomPassword, style = MaterialTheme.typography.titleLarge, color = ChampionshipGold)
                                        }
                                        IconButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("Room", "ID: ${creds.roomId} | Pass: ${creds.roomPassword}"))
                                                Toast.makeText(context, "Room ID & Password copied", Toast.LENGTH_SHORT).show()
                                            }
                                        ) {
                                            Icon(Icons.Default.ContentCopy, "Copy Room Details", tint = ElectricCyan)
                                        }
                                    }
                                    if (!creds.notes.isNullOrBlank()) {
                                        Text(creds.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                is RoomFetchResult.LockedOrNotPublished, null -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Lock, null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Room ID & Password unlock at ${formatDateTimeMillis(tournament.roomRevealAtMillis)} once published by the tournament admin.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                is RoomFetchResult.Error -> {
                                    Text(roomFetchResult.message, style = MaterialTheme.typography.bodySmall, color = CrimsonAlert)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = SteelBorder)
                Text("TOURNAMENT RULES", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                Text(tournament.rules, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)

                if (!tournament.resultProofThumb.isNullOrBlank()) {
                    Text("VERIFIED RESULT PROOF", style = MaterialTheme.typography.labelLarge, color = ChampionshipGold)
                    Base64Thumbnail(
                        base64 = tournament.resultProofThumb,
                        contentDescription = "Tournament Result Proof",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                    )
                }

                if (profile == null) {
                    Text(
                        "Save your Free Fire IGN and UID on the Home or Profile tab before registering.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonAlert
                    )
                } else if (tournament.mode in listOf("duo", "squad", "clash_squad") && team == null) {
                    Text(
                        "Tip: Create or join a Squad in Profile to register with your team name attached.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChampionshipGold
                    )
                }
            }
        },
        confirmButton = {
            if (!isRegistered && tournament.status == "upcoming" && tournament.availableSlots > 0) {
                Button(
                    onClick = onRegister,
                    enabled = !busy && profile != null && tournament.isFree,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepCyanInk),
                    modifier = Modifier.testTag("confirm_register_button")
                ) {
                    Text(if (tournament.isFree) "Register Now" else "Gateway Required")
                }
            } else if (isRegistered && tournament.status == "upcoming") {
                OutlinedButton(
                    onClick = onCancelRegistration,
                    enabled = !busy,
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f))
                ) {
                    Text("Cancel Slot", color = CrimsonAlert)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = VoltageCobalt)
            }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
