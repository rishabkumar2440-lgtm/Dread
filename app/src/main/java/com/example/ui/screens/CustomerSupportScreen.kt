package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.FaqCategory
import com.example.data.model.FaqItem
import com.example.data.model.SupportConfig
import com.example.data.model.SupportMessage
import com.example.data.model.SupportTicket
import com.example.data.model.TicketCategory
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.util.ImageEncodeUtil
import com.example.ui.components.Base64Thumbnail
import com.example.ui.components.DreadCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TicketStatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.components.openExternalUrl
import com.example.ui.components.openSupportEmail
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.DeepCyanInk
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.HighSurfaceCarbon
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.VoltageCobalt
import kotlinx.coroutines.launch

@Composable
fun CustomerSupportScreen(
    profile: UserProfile?,
    supportConfig: SupportConfig,
    faqs: List<FaqItem>,
    myTicketsState: UiState<List<SupportTicket>>,
    activeTicket: SupportTicket?,
    activeMessagesState: UiState<List<SupportMessage>>,
    busy: Boolean,
    onCreateTicket: (
        playerIgn: String,
        category: TicketCategory,
        subject: String,
        description: String,
        screenshotThumb: String?,
        onCreated: () -> Unit
    ) -> Unit,
    onOpenTicket: (SupportTicket) -> Unit,
    onCloseTicket: () -> Unit,
    onSendMessage: (
        ticket: SupportTicket,
        senderName: String,
        asStaff: Boolean,
        body: String,
        attachmentThumb: String?,
        onSent: () -> Unit
    ) -> Unit
) {
    if (activeTicket != null) {
        BackHandler { onCloseTicket() }
        TicketChatScreen(
            ticket = activeTicket,
            messagesState = activeMessagesState,
            senderName = profile?.ign ?: "Player",
            asSupportStaff = false,
            busy = busy,
            onBack = onCloseTicket,
            onSendMessage = onSendMessage
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateTicketDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Availability & Response SLA Header
        Surface(
            color = TacticalSlate,
            border = BorderStroke(1.dp, SteelBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SupportAgent, null, tint = ElectricCyan, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("DREAD SUPPORT CENTER", style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                    }
                    Button(
                        onClick = { showCreateTicketDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepCyanInk),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("create_ticket_button")
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Ticket", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, null, tint = ChampionshipGold, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "${supportConfig.availabilityHours} • ${supportConfig.expectedResponseTime}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Segmented Tabs: Prioritizes In-App Tickets & FAQ first
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = TacticalSlate,
            contentColor = ElectricCyan
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("My Tickets", style = MaterialTheme.typography.titleSmall) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("FAQ Search", style = MaterialTheme.typography.titleSmall) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Channels", style = MaterialTheme.typography.titleSmall) }
            )
        }

        when (selectedTab) {
            0 -> MyTicketsTab(
                myTicketsState = myTicketsState,
                onCreateClick = { showCreateTicketDialog = true },
                onOpenTicket = onOpenTicket
            )
            1 -> FaqCenterTab(faqs = faqs)
            2 -> ContactChannelsTab(
                supportConfig = supportConfig,
                onCreateTicket = { showCreateTicketDialog = true }
            )
        }
    }

    if (showCreateTicketDialog) {
        CreateSupportTicketDialog(
            playerIgn = profile?.ign ?: "Player",
            busy = busy,
            onDismiss = { showCreateTicketDialog = false },
            onSubmit = { category, subject, description, thumb ->
                onCreateTicket(profile?.ign ?: "Player", category, subject, description, thumb) {
                    showCreateTicketDialog = false
                    selectedTab = 0
                }
            }
        )
    }
}

@Composable
private fun MyTicketsTab(
    myTicketsState: UiState<List<SupportTicket>>,
    onCreateClick: () -> Unit,
    onOpenTicket: (SupportTicket) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            DreadCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("PRIVATE TICKET WORKFLOW", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                    Text(
                        "1. Select your issue category (Payment, Prize & Room tickets are prioritized).\n2. Attach a screenshot if needed via the Android Photo Picker.\n3. Chat directly with support agents—only you and authorized staff can view your tickets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        when (myTicketsState) {
            is UiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ElectricCyan)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(myTicketsState.message, color = CrimsonAlert)
                }
            }
            is UiState.Success -> {
                val tickets = myTicketsState.data
                if (tickets.isEmpty()) {
                    item {
                        DreadCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Forum, null, tint = ElectricCyan, modifier = Modifier.size(36.dp))
                                Text("No Support Tickets Yet", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Need help with registration, room access, missing ₹ prizes, or cheating reports? Open a ticket anytime.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onCreateClick,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepCyanInk),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Create Support Ticket")
                                }
                            }
                        }
                    }
                } else {
                    items(tickets, key = { it.id }) { ticket ->
                        DreadCard(
                            highlightBorder = ticket.unreadForPlayer > 0,
                            onClick = { onOpenTicket(ticket) }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(ticket.ticketCode, CyanContainer, ElectricCyan)
                                        if (ticket.isUrgent) {
                                            StatusPill("URGENT", CrimsonAlert.copy(alpha = 0.2f), CrimsonAlert)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (ticket.unreadForPlayer > 0) {
                                            StatusPill("${ticket.unreadForPlayer} NEW", EmeraldContainer, NeonEmerald)
                                        }
                                        TicketStatusPill(ticket.status)
                                    }
                                }
                                Text(ticket.subject, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    ticket.categoryEnum.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan
                                )
                                Text(
                                    ticket.lastMessagePreview.ifBlank { ticket.description },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                                Text(
                                    "Submitted: ${formatTimestamp(ticket.createdAt)}" +
                                        if (!ticket.assignedAgentName.isNullOrBlank()) " • Agent: ${ticket.assignedAgentName}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FaqCenterTab(faqs: List<FaqItem>) {
    var query by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf<FaqCategory?>(null) }
    var expandedId by remember { mutableStateOf<String?>(null) }

    val filtered = remember(faqs, query, selectedCat) {
        faqs.filter { faq ->
            val matchesCat = selectedCat == null || faq.categoryEnum == selectedCat
            val matchesText = query.isBlank() ||
                faq.question.contains(query, ignoreCase = true) ||
                faq.answer.contains(query, ignoreCase = true)
            matchesCat && matchesText
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search FAQs (e.g. room, refund, prize, UID)") },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = ElectricCyan) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("faq_search_input")
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCat == null,
                        onClick = { selectedCat = null },
                        label = { Text("All Topics") }
                    )
                }
                items(FaqCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCat == cat,
                        onClick = { selectedCat = cat },
                        label = { Text(cat.displayName) }
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { faq ->
            val isExpanded = expandedId == faq.id
            DreadCard(onClick = { expandedId = if (isExpanded) null else faq.id }) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatusPill(faq.categoryEnum.displayName, CyanContainer, ElectricCyan)
                            Spacer(Modifier.height(6.dp))
                            Text(faq.question, style = MaterialTheme.typography.titleSmall)
                        }
                        Icon(
                            if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Answer",
                            tint = ElectricCyan
                        )
                    }
                    AnimatedVisibility(visible = isExpanded) {
                        Column {
                            HorizontalDivider(color = SteelBorder, modifier = Modifier.padding(vertical = 10.dp))
                            Text(faq.answer, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                DreadCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.HelpOutline, null, tint = ElectricCyan, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No matching FAQ entries found.", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactChannelsTab(
    supportConfig: SupportConfig,
    onCreateTicket: () -> Unit
) {
    val context = LocalContext.current
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                title = "Official Support Channels",
                subtitle = "Configured directly by DREAD EMPIRE administrators"
            )
        }

        item {
            DreadCard(highlightBorder = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Chat, null, tint = ElectricCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("In-App Support Chat & Tickets", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    }
                    Text(
                        "Fastest way to resolve prize, room, or registration issues with private screenshot attachments.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = onCreateTicket,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepCyanInk),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Open In-App Ticket")
                    }
                }
            }
        }

        item {
            ConfigurableChannelCard(
                title = "WhatsApp Support",
                configuredValue = supportConfig.whatsappUrl,
                buttonLabel = "Open WhatsApp Support",
                onOpen = { openExternalUrl(context, supportConfig.whatsappUrl) }
            )
        }

        item {
            ConfigurableChannelCard(
                title = "Telegram Support",
                configuredValue = supportConfig.telegramUrl,
                buttonLabel = "Open Telegram Support",
                onOpen = { openExternalUrl(context, supportConfig.telegramUrl) }
            )
        }

        item {
            ConfigurableChannelCard(
                title = "Email Support",
                configuredValue = supportConfig.supportEmail,
                buttonLabel = "Send Support Email",
                icon = Icons.Default.Email,
                onOpen = { openSupportEmail(context, supportConfig.supportEmail, "DREAD EMPIRE Support Request") }
            )
        }
    }
}

@Composable
private fun ConfigurableChannelCard(
    title: String,
    configuredValue: String,
    buttonLabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Default.SupportAgent,
    onOpen: () -> Unit
) {
    val isConfigured = configuredValue.isNotBlank()
    DreadCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = if (isConfigured) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = if (isConfigured) configuredValue else "Not configured by tournament admin yet. Please use In-App Support Chat above.",
                style = MaterialTheme.typography.bodySmall,
                color = if (isConfigured) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onOpen,
                enabled = isConfigured,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(if (isConfigured) buttonLabel else "Unavailable (Not Configured)")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateSupportTicketDialog(
    playerIgn: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (TicketCategory, String, String, String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedCategory by remember { mutableStateOf(TicketCategory.TOURNAMENT_REGISTRATION) }
    var catExpanded by remember { mutableStateOf(false) }
    var subject by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var screenshotThumb by remember { mutableStateOf<String?>(null) }
    var compressing by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                compressing = true
                screenshotThumb = ImageEncodeUtil.compressUriToBase64Thumbnail(context, uri)
                compressing = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCarbon,
        title = { Text("Create Support Ticket", style = MaterialTheme.typography.headlineSmall, color = ElectricCyan) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Submitting as IGN: $playerIgn", style = MaterialTheme.typography.labelSmall, color = ChampionshipGold)
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = !catExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedCategory.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Issue Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = catExpanded,
                        onDismissRequest = { catExpanded = false },
                        containerColor = ElevatedCarbon
                    ) {
                        TicketCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.displayName) },
                                onClick = {
                                    selectedCategory = cat
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }

                if (selectedCategory.defaultPriority == "urgent") {
                    StatusPill("AUTO-MARKED URGENT PRIORITY", CrimsonAlert.copy(alpha = 0.2f), CrimsonAlert)
                }

                OutlinedTextField(
                    value = subject,
                    onValueChange = { if (it.length <= 100) subject = it },
                    label = { Text("Subject (3–100 chars)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ticket_subject_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 1500) description = it },
                    label = { Text("Describe the issue (min 10 chars)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("ticket_desc_input")
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, null, tint = ElectricCyan)
                        Spacer(Modifier.width(6.dp))
                        Text(if (compressing) "Encoding..." else "Screenshot (Optional)", color = ElectricCyan)
                    }
                    if (screenshotThumb != null) {
                        Base64Thumbnail(screenshotThumb, "Ticket Screenshot", Modifier.size(48.dp))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedCategory, subject, description, screenshotThumb) },
                enabled = !busy && !compressing && subject.trim().length >= 3 && description.trim().length >= 10,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepCyanInk),
                modifier = Modifier.testTag("submit_ticket_button")
            ) {
                Text("Submit Ticket")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun TicketChatScreen(
    ticket: SupportTicket,
    messagesState: UiState<List<SupportMessage>>,
    senderName: String,
    asSupportStaff: Boolean,
    busy: Boolean,
    onBack: () -> Unit,
    onSendMessage: (
        ticket: SupportTicket,
        senderName: String,
        asStaff: Boolean,
        body: String,
        attachmentThumb: String?,
        onSent: () -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var messageText by remember { mutableStateOf("") }
    var attachmentThumb by remember { mutableStateOf<String?>(null) }
    var compressing by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                compressing = true
                attachmentThumb = ImageEncodeUtil.compressUriToBase64Thumbnail(context, uri)
                compressing = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
        // Chat Top Bar
        Surface(
            color = TacticalSlate,
            border = BorderStroke(1.dp, SteelBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to Tickets", tint = ElectricCyan)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(ticket.ticketCode, style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                        TicketStatusPill(ticket.status)
                    }
                    Text(ticket.subject, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                }
            }
        }

        // Messages Feed
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (messagesState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(color = ElectricCyan, modifier = Modifier.align(Alignment.Center))
                }
                is UiState.Error -> {
                    Text(messagesState.message, color = CrimsonAlert, modifier = Modifier.padding(16.dp))
                }
                is UiState.Success -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(messagesState.data, key = { it.id }) { msg ->
                            val isMine = (asSupportStaff && msg.senderRole == "support") ||
                                (!asSupportStaff && msg.senderRole == "player")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (msg.senderRole == "support") VoltageCobalt.copy(alpha = 0.25f) else HighSurfaceCarbon,
                                    border = BorderStroke(
                                        1.dp,
                                        if (msg.senderRole == "support") ElectricCyan.copy(alpha = 0.6f) else SteelBorder
                                    ),
                                    modifier = Modifier.widthIn(max = 300.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (msg.senderRole == "support") "${msg.senderName} • STAFF" else msg.senderName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (msg.senderRole == "support") ChampionshipGold else ElectricCyan
                                        )
                                        Text(msg.body, style = MaterialTheme.typography.bodyMedium)
                                        if (!msg.attachmentThumb.isNullOrBlank()) {
                                            Base64Thumbnail(
                                                base64 = msg.attachmentThumb,
                                                contentDescription = "Chat Attachment",
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(140.dp)
                                            )
                                        }
                                        Text(
                                            formatTimestamp(msg.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Composer Bar
        Surface(
            color = TacticalSlate,
            border = BorderStroke(1.dp, SteelBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                if (attachmentThumb != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Base64Thumbnail(attachmentThumb, "Attachment Preview", Modifier.size(48.dp))
                        TextButton(onClick = { attachmentThumb = null }) {
                            Text("Remove Image", color = CrimsonAlert)
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, "Attach Evidence", tint = ElectricCyan)
                    }
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { if (it.length <= 1500) messageText = it },
                        placeholder = {
                            Text(if (compressing) "Processing image..." else "Type reply...")
                        },
                        maxLines = 3,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )
                    IconButton(
                        onClick = {
                            onSendMessage(ticket, senderName, asSupportStaff, messageText, attachmentThumb) {
                                messageText = ""
                                attachmentThumb = null
                            }
                        },
                        enabled = !busy && !compressing && messageText.trim().isNotEmpty(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, "Send Message", tint = ElectricCyan)
                    }
                }
            }
        }
    }
}
