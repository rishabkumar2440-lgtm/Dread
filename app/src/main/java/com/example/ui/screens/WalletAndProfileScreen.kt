package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.SupportConfig
import com.example.data.model.Team
import com.example.data.model.UserNotification
import com.example.data.model.UserPrivateInfo
import com.example.data.model.UserProfile
import com.example.data.model.Wallet
import com.example.data.model.WalletTransaction
import com.example.ui.components.DreadCard
import com.example.ui.components.LegalPolicyDialog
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
import com.example.ui.theme.VoltageCobalt

@Composable
fun WalletAndProfileScreen(
    profile: UserProfile?,
    privateInfo: UserPrivateInfo?,
    team: Team?,
    wallet: Wallet?,
    transactions: List<WalletTransaction>,
    notifications: List<UserNotification>,
    supportConfig: SupportConfig,
    isAdminOrStaff: Boolean,
    busy: Boolean,
    onSaveProfile: (String, String, String) -> Unit,
    onCreateTeam: (String, String, String) -> Unit,
    onJoinTeam: (String, String) -> Unit,
    onLeaveTeam: (Team) -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onOpenSupport: () -> Unit,
    onOpenAdminConsole: () -> Unit,
    onSignOut: () -> Unit
) {
    var showEditProfile by remember { mutableStateOf(false) }
    var showGatewayDialog by remember { mutableStateOf(false) }
    var showCreateTeamDialog by remember { mutableStateOf(false) }
    var showJoinTeamDialog by remember { mutableStateOf(false) }
    var legalDialogTitle by remember { mutableStateOf<String?>(null) }
    var legalDialogBody by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Account Suspended Banner if applicable
        if (profile?.accountStatus == "suspended") {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrimsonAlert.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CrimsonAlert)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, null, tint = CrimsonAlert)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Your account is currently suspended. Contact Customer Support to appeal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonAlert
                        )
                    }
                }
            }
        }

        // Wallet Card in INR
        item {
            DreadCard(highlightBorder = true) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccountBalanceWallet, null, tint = ChampionshipGold)
                            Spacer(Modifier.width(8.dp))
                            Text("EMPIRE WALLET (₹)", style = MaterialTheme.typography.titleLarge)
                        }
                        StatusPill("VERIFIED LEDGER", GoldContainer, ChampionshipGold)
                    }

                    Text(
                        text = formatInr(wallet?.balanceInr ?: 0L),
                        style = MaterialTheme.typography.displaySmall,
                        color = ChampionshipGold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = TacticalSlate,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("WINNINGS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatInr(wallet?.totalWinningsInr ?: 0L), style = MaterialTheme.typography.titleMedium, color = NeonEmerald)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = TacticalSlate,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("DEPOSITS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatInr(wallet?.totalDepositedInr ?: 0L), style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showGatewayDialog = true },
                        border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("wallet_deposit_button")
                    ) {
                        Text("Add Funds (Payment Gateway Status)", color = ChampionshipGold)
                    }
                }
            }
        }

        // Player Profile & Free Fire UID
        item {
            DreadCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(profile?.ign ?: "Set Free Fire IGN", style = MaterialTheme.typography.headlineSmall, color = ElectricCyan)
                            Text(
                                "FF UID: ${profile?.ffUid ?: "Not Set"} • ${profile?.gameVersion ?: "Free Fire MAX"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!privateInfo?.email.isNullOrBlank()) {
                                Text(privateInfo!!.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        OutlinedButton(
                            onClick = { showEditProfile = !showEditProfile },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(if (showEditProfile) "Hide" else "Edit", color = ElectricCyan)
                        }
                    }

                    if (showEditProfile || profile == null) {
                        ProfileSetupCard(
                            initialIgn = profile?.ign ?: "",
                            initialFfUid = profile?.ffUid ?: "",
                            initialGameVersion = profile?.gameVersion ?: "Free Fire MAX",
                            busy = busy,
                            onSave = { i, u, v ->
                                onSaveProfile(i, u, v)
                                showEditProfile = false
                            }
                        )
                    }

                    HorizontalDivider(color = SteelBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.NotificationsActive, null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Tournament & Support Alerts", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = privateInfo?.alertsEnabled ?: true,
                            onCheckedChange = onToggleAlerts
                        )
                    }
                }
            }
        }

        // Team / Squad Management
        item {
            DreadCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Groups, null, tint = ElectricCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("MY SQUAD", style = MaterialTheme.typography.titleLarge)
                    }
                    if (team == null) {
                        Text(
                            "Create a squad to get an invite code for Duo/Squad/Clash Squad tournaments, or join an existing squad.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showCreateTeamDialog = true },
                                enabled = profile != null && !busy,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepCyanInk),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("create_team_button")
                            ) {
                                Text("Create Squad")
                            }
                            OutlinedButton(
                                onClick = { showJoinTeamDialog = true },
                                enabled = profile != null && !busy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("join_team_button")
                            ) {
                                Text("Join by Code", color = ElectricCyan)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("[${team.tag}] ${team.name}", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                                Text("Invite Code: ${team.joinCode}", style = MaterialTheme.typography.labelSmall, color = ChampionshipGold)
                            }
                            StatusPill("${team.memberUids.size}/6", CyanContainer, ElectricCyan)
                        }
                        Text(
                            "Roster: ${team.memberIgns.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedButton(
                            onClick = { onLeaveTeam(team) },
                            enabled = !busy,
                            border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f)),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                if (team.captainUid == profile?.userId) "Disband Squad" else "Leave Squad",
                                color = CrimsonAlert
                            )
                        }
                    }
                }
            }
        }

        // Dedicated Support & Admin Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onOpenSupport,
                    colors = ButtonDefaults.buttonColors(containerColor = VoltageCobalt),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("profile_support_button")
                ) {
                    Icon(Icons.Default.SupportAgent, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Customer Support & Ticket Chat", style = MaterialTheme.typography.titleSmall)
                }

                if (isAdminOrStaff) {
                    Button(
                        onClick = onOpenAdminConsole,
                        colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = DeepCyanInk),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("open_admin_console_button")
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Admin & Support Dashboard", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }

        // Wallet Transaction History
        item {
            SectionHeader("Transaction History", "Admin-verified prize payouts & ledger activity")
        }
        if (transactions.isEmpty()) {
            item {
                DreadCard {
                    Text(
                        "No wallet transactions yet. Tournament prizes credited by admins will appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(transactions, key = { it.id }) { tx ->
                val isCredit = tx.direction == "credit"
                DreadCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${tx.txType.uppercase()} • ${formatTimestamp(tx.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!tx.adminNote.isNullOrBlank()) {
                                Text(tx.adminNote, style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                            }
                        }
                        Text(
                            text = "${if (isCredit) "+" else "-"}${formatInr(tx.amountInr)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isCredit) NeonEmerald else CrimsonAlert
                        )
                    }
                }
            }
        }

        // Notifications Feed
        if (notifications.isNotEmpty()) {
            item {
                SectionHeader("Recent Alerts", "Tournament & support updates")
            }
            items(notifications.take(10), key = { it.id }) { notif ->
                DreadCard(
                    highlightBorder = !notif.read,
                    onClick = { if (!notif.read) onMarkNotificationRead(notif.id) }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(notif.title, style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                            if (!notif.read) StatusPill("NEW", CyanContainer, ElectricCyan)
                        }
                        Text(notif.message, style = MaterialTheme.typography.bodySmall)
                        Text(formatTimestamp(notif.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Legal Policies & Sign Out
        item {
            DreadCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Policy, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("POLICIES & LEGAL", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                legalDialogTitle = "Privacy Policy"
                                legalDialogBody = supportConfig.privacyPolicyText
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Privacy Policy", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                legalDialogTitle = "Terms of Service"
                                legalDialogBody = supportConfig.termsOfServiceText
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Terms", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, null, tint = CrimsonAlert)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = CrimsonAlert, style = MaterialTheme.typography.titleSmall)
            }
        }
    }

    if (showGatewayDialog) {
        AlertDialog(
            onDismissRequest = { showGatewayDialog = false },
            containerColor = ElevatedCarbon,
            title = { Text("Payment Gateway Not Configured", color = ChampionshipGold) },
            text = {
                Text(
                    "To protect players from unverified charges, DREAD EMPIRE never simulates deposits or marks unconfigured payments as successful. Real ₹ deposits will unlock only after a licensed Indian payment gateway (such as Razorpay or Cashfree) is configured and verified.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showGatewayDialog = false }) {
                    Text("Understood", color = ElectricCyan)
                }
            }
        )
    }

    if (showCreateTeamDialog) {
        var teamName by remember { mutableStateOf("") }
        var teamTag by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateTeamDialog = false },
            containerColor = ElevatedCarbon,
            title = { Text("Create Esports Squad", color = ElectricCyan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = teamName,
                        onValueChange = { if (it.length <= 30) teamName = it },
                        label = { Text("Squad Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = teamTag,
                        onValueChange = { if (it.length <= 6) teamTag = it.uppercase() },
                        label = { Text("Short Tag (2–6 chars, e.g. DRD)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateTeam(teamName, teamTag, profile?.ign ?: "")
                        showCreateTeamDialog = false
                    },
                    enabled = teamName.trim().length >= 2 && teamTag.trim().length >= 2
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateTeamDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showJoinTeamDialog) {
        var code by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showJoinTeamDialog = false },
            containerColor = ElevatedCarbon,
            title = { Text("Join Squad by Code", color = ElectricCyan) },
            text = {
                OutlinedTextField(
                    value = code,
                    onValueChange = { if (it.length <= 12) code = it.uppercase() },
                    label = { Text("Squad Invite Code (e.g. DE4821)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onJoinTeam(code, profile?.ign ?: "")
                        showJoinTeamDialog = false
                    },
                    enabled = code.trim().length >= 4
                ) {
                    Text("Join Squad")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinTeamDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (legalDialogTitle != null) {
        LegalPolicyDialog(
            title = legalDialogTitle!!,
            body = legalDialogBody,
            onDismiss = { legalDialogTitle = null }
        )
    }
}
