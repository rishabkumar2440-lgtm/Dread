package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AntiCheatReport
import com.example.data.model.SupportConfig
import com.example.data.model.Tournament
import com.example.data.model.TournamentResult
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.util.ImageEncodeUtil
import com.example.ui.components.Base64Thumbnail
import com.example.ui.components.DreadCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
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
import kotlinx.coroutines.launch

@Composable
fun LeaderboardAndReportsScreen(
    tournamentsState: UiState<List<Tournament>>,
    resultsState: UiState<List<TournamentResult>>,
    myReports: List<AntiCheatReport>,
    profile: UserProfile?,
    supportConfig: SupportConfig,
    busy: Boolean,
    onSelectTournamentForResults: (String?) -> Unit,
    onSubmitAntiCheatReport: (
        reporterIgn: String,
        accusedFfUid: String,
        tournamentId: String?,
        reason: String,
        description: String,
        evidenceThumb: String?
    ) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tournaments = (tournamentsState as? UiState.Success)?.data ?: emptyList()
    var activeTournamentId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(tournaments) {
        if (activeTournamentId == null && tournaments.isNotEmpty()) {
            val preferred = tournaments.firstOrNull { it.status == "completed" } ?: tournaments.first()
            activeTournamentId = preferred.id
            onSelectTournamentForResults(preferred.id)
        }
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
                text = { Text("Leaderboard & Results", style = MaterialTheme.typography.titleSmall) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Fair-Play & Anti-Cheat", style = MaterialTheme.typography.titleSmall) }
            )
        }

        if (selectedTab == 0) {
            LeaderboardTab(
                tournaments = tournaments,
                activeTournamentId = activeTournamentId,
                resultsState = resultsState,
                onSelect = {
                    activeTournamentId = it
                    onSelectTournamentForResults(it)
                }
            )
        } else {
            AntiCheatAndPolicyTab(
                tournaments = tournaments,
                myReports = myReports,
                profile = profile,
                supportConfig = supportConfig,
                busy = busy,
                onSubmit = onSubmitAntiCheatReport
            )
        }
    }
}

@Composable
private fun LeaderboardTab(
    tournaments: List<Tournament>,
    activeTournamentId: String?,
    resultsState: UiState<List<TournamentResult>>,
    onSelect: (String) -> Unit
) {
    val activeTournament = tournaments.firstOrNull { it.id == activeTournamentId }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                title = "Match Rankings & Winners",
                subtitle = "Kills, placement points, total score, and verified ₹ prizes"
            )
            Spacer(Modifier.height(8.dp))
            if (tournaments.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tournaments, key = { it.id }) { t ->
                        FilterChip(
                            selected = t.id == activeTournamentId,
                            onClick = { onSelect(t.id) },
                            label = { Text(t.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = ElectricCyan,
                                containerColor = ElevatedCarbon
                            )
                        )
                    }
                }
            }
        }

        if (activeTournament != null && !activeTournament.winnerSummary.isNullOrBlank()) {
            item {
                DreadCard(highlightBorder = true) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.EmojiEvents, null, tint = ChampionshipGold, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("PUBLISHED WINNER", style = MaterialTheme.typography.labelSmall, color = ChampionshipGold)
                            Text(activeTournament.winnerSummary, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }

        if (activeTournament != null && !activeTournament.resultProofThumb.isNullOrBlank()) {
            item {
                DreadCard {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("OFFICIAL MATCH SCREENSHOT", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Base64Thumbnail(
                            base64 = activeTournament.resultProofThumb,
                            contentDescription = "Match Result Screenshot",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                        )
                    }
                }
            }
        }

        when (resultsState) {
            is UiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ElectricCyan)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(resultsState.message, color = CrimsonAlert)
                }
            }
            is UiState.Success -> {
                val rows = resultsState.data
                if (rows.isEmpty()) {
                    item {
                        DreadCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.EmojiEvents, null, tint = ChampionshipGold, modifier = Modifier.size(34.dp))
                                Text("Results Pending Verification", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Standings appear here as soon as tournament admins upload and verify the official match scoreboard.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(rows, key = { it.id }) { row ->
                        val isWinner = row.rank == 1L
                        DreadCard(highlightBorder = isWinner) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isWinner) GoldContainer else CyanContainer,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                "#${row.rank}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (isWinner) ChampionshipGold else ElectricCyan
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(row.playerOrTeamName, style = MaterialTheme.typography.titleMedium)
                                            if (row.verified) {
                                                Spacer(Modifier.width(4.dp))
                                                Icon(Icons.Default.Verified, "Verified", tint = NeonEmerald, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Text(
                                            "UID: ${row.ffUid} • Kills: ${row.kills} • Place: ${row.placementPoints}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${row.totalPoints} PTS", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                                    if (row.prizeInr > 0L) {
                                        Text(formatInr(row.prizeInr), style = MaterialTheme.typography.labelSmall, color = ChampionshipGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AntiCheatAndPolicyTab(
    tournaments: List<Tournament>,
    myReports: List<AntiCheatReport>,
    profile: UserProfile?,
    supportConfig: SupportConfig,
    busy: Boolean,
    onSubmit: (String, String, String?, String, String, String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var accusedUid by remember { mutableStateOf("") }
    var selectedReason by remember { mutableStateOf("Aimbot / Headshot Script") }
    var description by remember { mutableStateOf("") }
    var selectedTournamentId by remember { mutableStateOf<String?>(null) }
    var evidenceThumb by remember { mutableStateOf<String?>(null) }
    var compressing by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                compressing = true
                evidenceThumb = ImageEncodeUtil.compressUriToBase64Thumbnail(context, uri)
                compressing = false
            }
        }
    }

    val reasons = listOf(
        "Aimbot / Headshot Script",
        "Wallhack / ESP / Speed",
        "Emulator in Mobile Lobby",
        "Solo Teaming / Collusion",
        "Account Smurfing"
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            DreadCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Gavel, null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("FAIR-PLAY & ANTI-CHEATING POLICY", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    }
                    Text(supportConfig.fairPlayPolicyText, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            DreadCard(highlightBorder = true) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ReportProblem, null, tint = CrimsonAlert, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("REPORT SUSPECTED CHEATER", style = MaterialTheme.typography.titleMedium, color = CrimsonAlert)
                    }
                    OutlinedTextField(
                        value = accusedUid,
                        onValueChange = { if (it.length <= 20) accusedUid = it },
                        label = { Text("Suspect Free Fire UID") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("anticheat_uid_input")
                    )
                    Text("Violation Type", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(reasons) { reason ->
                            FilterChip(
                                selected = selectedReason == reason,
                                onClick = { selectedReason = reason },
                                label = { Text(reason) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonAlert.copy(alpha = 0.2f),
                                    selectedLabelColor = CrimsonAlert
                                )
                            )
                        }
                    }
                    if (tournaments.isNotEmpty()) {
                        Text("Match (Optional)", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(tournaments.take(6)) { t ->
                                FilterChip(
                                    selected = selectedTournamentId == t.id,
                                    onClick = {
                                        selectedTournamentId = if (selectedTournamentId == t.id) null else t.id
                                    },
                                    label = { Text(t.title) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = description,
                        onValueChange = { if (it.length <= 1000) description = it },
                        label = { Text("Describe round, killcam, or suspicious behavior (min 10 chars)") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("anticheat_desc_input")
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, null, tint = ElectricCyan)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (compressing) "Processing..." else if (evidenceThumb != null) "Change Proof" else "Attach Screenshot",
                                color = ElectricCyan
                            )
                        }
                        if (evidenceThumb != null) {
                            Base64Thumbnail(
                                base64 = evidenceThumb,
                                contentDescription = "Selected proof screenshot",
                                modifier = Modifier.size(56.dp)
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onSubmit(
                                profile?.ign ?: "Player",
                                accusedUid,
                                selectedTournamentId,
                                selectedReason,
                                description,
                                evidenceThumb
                            )
                            accusedUid = ""
                            description = ""
                            evidenceThumb = null
                        },
                        enabled = !busy && !compressing && accusedUid.trim().length >= 4 && description.trim().length >= 10,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("submit_anticheat_button")
                    ) {
                        Text("Submit Anti-Cheat Report", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        if (myReports.isNotEmpty()) {
            item {
                HorizontalDivider(color = SteelBorder)
                SectionHeader("My Submitted Reports", "Tracked by DREAD EMPIRE fair-play moderators")
            }
            items(myReports, key = { it.id }) { report ->
                DreadCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("UID: ${report.accusedFfUid}", style = MaterialTheme.typography.titleSmall)
                            StatusPill(
                                report.status.uppercase(),
                                if (report.status == "resolved") EmeraldContainer else CyanContainer,
                                if (report.status == "resolved") NeonEmerald else ElectricCyan
                            )
                        }
                        Text(report.reason, style = MaterialTheme.typography.labelMedium, color = CrimsonAlert)
                        Text(report.description, style = MaterialTheme.typography.bodySmall)
                        if (!report.adminNote.isNullOrBlank()) {
                            Text(
                                "Moderator Note: ${report.adminNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampionshipGold
                            )
                        }
                        Text(formatTimestamp(report.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
