package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Announcement
import com.example.data.model.Tournament
import com.example.data.model.TournamentRegistration
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import com.example.ui.components.DreadCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TournamentStatusPill
import com.example.ui.components.formatDateTimeMillis
import com.example.ui.components.formatInr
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
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.VoltageCobalt

private enum class HomeFilter(val label: String) {
    ALL("All"),
    LIVE("Live"),
    UPCOMING("Upcoming"),
    FREE("Free Entry"),
    PAID("Paid Entry")
}

@Composable
fun HomeArenaScreen(
    profileState: UiState<UserProfile?>,
    tournamentsState: UiState<List<Tournament>>,
    registrations: List<TournamentRegistration>,
    announcements: List<Announcement>,
    wallet: Wallet?,
    unreadAlerts: Int,
    busy: Boolean,
    onSaveProfile: (String, String, String) -> Unit,
    onOpenTournament: (Tournament) -> Unit,
    onOpenSupport: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenLeaderboard: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf(HomeFilter.ALL) }
    val profile = (profileState as? UiState.Success)?.data
    val confirmedIds = remember(registrations) {
        registrations.filter { it.regStatus == "confirmed" }.map { it.tournamentId }.toSet()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Brand & Support / Alerts Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.dread_empire_crest_1797177732445),
                        contentDescription = "DREAD EMPIRE Crest",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "DREAD EMPIRE",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ElectricCyan
                        )
                        Text(
                            text = if (profile != null) "IGN: ${profile.ign} • ${profile.gameVersion}" else "Free Fire Esports India",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onOpenSupport,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("home_support_button")
                    ) {
                        Icon(
                            Icons.Default.SupportAgent,
                            contentDescription = "Customer Support",
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Support", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    }

                    Spacer(Modifier.width(4.dp))

                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadAlerts > 0) {
                                    Badge(containerColor = CrimsonAlert) {
                                        Text(unreadAlerts.coerceAtMost(99).toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                Icons.Default.Notifications,
                                contentDescription = "Tournament & Support Alerts",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }

        // First-time Free Fire UID / IGN onboarding card if missing
        if (profileState is UiState.Success && profile == null) {
            item {
                ProfileSetupCard(
                    initialIgn = "",
                    initialFfUid = "",
                    initialGameVersion = "Free Fire MAX",
                    busy = busy,
                    onSave = onSaveProfile
                )
            }
        }

        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.dread_hero_banner_1797177733173),
                    contentDescription = "DREAD EMPIRE Esports Arena",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    VoidBlack.copy(alpha = 0.92f),
                                    VoidBlack.copy(alpha = 0.65f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill("SEASON ARENA • INDIA", CyanContainer, ElectricCyan)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = VoidBlack.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "Wallet: ${formatInr(wallet?.balanceInr ?: 0L)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampionshipGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "RULE THE BERMUDA LOBBY",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Solo, Duo, Squad & Clash Squad brackets • Verified ₹ Prize Ledger",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Prize Pool & Tournament Announcements
        if (announcements.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Empire Announcements",
                    subtitle = "Prize pool & schedule updates"
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(announcements, key = { it.id }) { ann ->
                        DreadCard(
                            highlightBorder = ann.pinned,
                            modifier = Modifier.width(290.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.Campaign,
                                            contentDescription = null,
                                            tint = if (ann.pinned) ChampionshipGold else ElectricCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        StatusPill(
                                            ann.category,
                                            if (ann.pinned) GoldContainer else CyanContainer,
                                            if (ann.pinned) ChampionshipGold else ElectricCyan
                                        )
                                    }
                                }
                                Text(
                                    text = ann.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = ann.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Tournament Filters
        item {
            SectionHeader(
                title = "Active & Upcoming Brackets",
                subtitle = "Tap any match to inspect rules or register"
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(HomeFilter.entries) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanContainer,
                            selectedLabelColor = ElectricCyan,
                            containerColor = ElevatedCarbon
                        )
                    )
                }
            }
        }

        // Tournament List
        when (tournamentsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ElectricCyan)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    DreadCard {
                        Text(
                            text = tournamentsState.message,
                            color = CrimsonAlert,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val all = tournamentsState.data
                val filtered = all.filter { t ->
                    when (selectedFilter) {
                        HomeFilter.ALL -> true
                        HomeFilter.LIVE -> t.status == "live"
                        HomeFilter.UPCOMING -> t.status == "upcoming"
                        HomeFilter.FREE -> t.isFree
                        HomeFilter.PAID -> !t.isFree
                    }
                }
                val completedWithWinner = all.filter { it.status == "completed" }

                if (filtered.isEmpty()) {
                    item {
                        DreadCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    "No Tournaments Match This Filter",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    "Switch filters above or ask an Admin to publish upcoming Free Fire lobbies.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { tournament ->
                        TournamentHomeCard(
                            tournament = tournament,
                            isRegistered = tournament.id in confirmedIds,
                            onClick = { onOpenTournament(tournament) }
                        )
                    }
                }

                // Latest Tournament Results Snapshot
                if (completedWithWinner.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Latest Tournament Results",
                            subtitle = "Verified winners & Booyah leaders",
                            trailing = {
                                OutlinedButton(
                                    onClick = onOpenLeaderboard,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Full Ranks", color = ElectricCyan)
                                }
                            }
                        )
                    }
                    items(completedWithWinner.take(3), key = { "res_${it.id}" }) { comp ->
                        DreadCard(onClick = onOpenLeaderboard) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(comp.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = comp.winnerSummary?.takeIf { it.isNotBlank() }
                                            ?: "Tap to view kills & placement leaderboard",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChampionshipGold
                                    )
                                }
                                StatusPill(formatInr(comp.prizePoolInr), GoldContainer, ChampionshipGold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TournamentHomeCard(
    tournament: Tournament,
    isRegistered: Boolean,
    onClick: () -> Unit
) {
    val fillRatio = if (tournament.maxSlots > 0) {
        (tournament.filledSlots.toFloat() / tournament.maxSlots.toFloat()).coerceIn(0f, 1f)
    } else 0f

    DreadCard(highlightBorder = isRegistered || tournament.status == "live", onClick = onClick) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(tournament.modeEnum.displayName, CyanContainer, ElectricCyan)
                    TournamentStatusPill(tournament.status)
                }
                if (isRegistered) {
                    StatusPill("REGISTERED", EmeraldContainer, NeonEmerald)
                } else {
                    StatusPill(
                        if (tournament.isFree) "FREE ENTRY" else "ENTRY ${formatInr(tournament.entryFeeInr)}",
                        if (tournament.isFree) EmeraldContainer else GoldContainer,
                        if (tournament.isFree) NeonEmerald else ChampionshipGold
                    )
                }
            }

            Text(
                text = tournament.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("PRIZE POOL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        formatInr(tournament.prizePoolInr),
                        style = MaterialTheme.typography.titleLarge,
                        color = ChampionshipGold
                    )
                }
                Column {
                    Text("MAP / CLIENT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${tournament.mapName} • ${tournament.gameTitle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Schedule,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = formatDateTimeMillis(tournament.matchTimeMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Slots: ${tournament.filledSlots} / ${tournament.maxSlots}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${tournament.availableSlots} available",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
                LinearProgressIndicator(
                    progress = { fillRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (tournament.availableSlots == 0L) CrimsonAlert else ElectricCyan,
                    trackColor = SteelBorder
                )
            }

            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRegistered) VoltageCobalt else ElectricCyan,
                    contentColor = if (isRegistered) MaterialTheme.colorScheme.onSecondary else DeepCyanInk
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("tournament_cta_${tournament.id}")
            ) {
                Text(
                    text = when {
                        isRegistered -> "View Room & Status"
                        tournament.status != "upcoming" -> "View Details"
                        tournament.availableSlots <= 0L -> "Lobby Full"
                        else -> "Register Now"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
