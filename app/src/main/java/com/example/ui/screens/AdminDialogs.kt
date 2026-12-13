package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.data.util.ImageEncodeUtil
import com.example.ui.components.Base64Thumbnail
import com.example.ui.theme.DeepCyanInk
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentEditorDialog(
    editing: Tournament?,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
    var mode by remember(editing) { mutableStateOf(editing?.modeEnum ?: TournamentMode.SOLO) }
    var gameTitle by remember(editing) { mutableStateOf(editing?.gameTitle ?: "Free Fire MAX") }
    var mapName by remember(editing) { mutableStateOf(editing?.mapName ?: "Bermuda") }
    var entryFee by remember(editing) { mutableStateOf((editing?.entryFeeInr ?: 0L).toString()) }
    var prizePool by remember(editing) { mutableStateOf((editing?.prizePoolInr ?: 1000L).toString()) }
    var perKill by remember(editing) { mutableStateOf((editing?.perKillInr ?: 10L).toString()) }
    var maxSlots by remember(editing) { mutableStateOf((editing?.maxSlots ?: 48L).toString()) }
    var hoursFromNow by remember { mutableStateOf("2") }
    var status by remember(editing) { mutableStateOf(editing?.statusEnum ?: TournamentStatus.UPCOMING) }
    var rules by remember(editing) {
        mutableStateOf(
            editing?.rules ?: "Mobile devices only. No hacks, emulators, or teaming. Room credentials unlock 15 minutes before match start."
        )
    }
    var winnerSummary by remember(editing) { mutableStateOf(editing?.winnerSummary ?: "") }
    var proofThumb by remember(editing) { mutableStateOf(editing?.resultProofThumb) }
    var modeExpanded by remember { mutableStateOf(false) }
    var statusExpanded by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                proofThumb = ImageEncodeUtil.compressUriToBase64Thumbnail(context, uri)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCarbon,
        title = { Text(if (editing == null) "Create Tournament" else "Edit Tournament", color = ElectricCyan) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { if (it.length <= 80) title = it }, label = { Text("Tournament Name") }, singleLine = true)
                ExposedDropdownMenuBox(expanded = modeExpanded, onExpandedChange = { modeExpanded = !modeExpanded }) {
                    OutlinedTextField(
                        value = mode.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Mode") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modeExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = modeExpanded, onDismissRequest = { modeExpanded = false }, containerColor = ElevatedCarbon) {
                        TournamentMode.entries.forEach { m ->
                            DropdownMenuItem(text = { Text(m.displayName) }, onClick = { mode = m; modeExpanded = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = gameTitle, onValueChange = { gameTitle = it }, label = { Text("Client") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = mapName, onValueChange = { mapName = it }, label = { Text("Map") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = entryFee, onValueChange = { entryFee = it.filter(Char::isDigit) }, label = { Text("Entry ₹") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = prizePool, onValueChange = { prizePool = it.filter(Char::isDigit) }, label = { Text("Prize ₹") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = perKill, onValueChange = { perKill = it.filter(Char::isDigit) }, label = { Text("Per Kill ₹") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = maxSlots, onValueChange = { maxSlots = it.filter(Char::isDigit) }, label = { Text("Max Slots") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                if (editing == null) {
                    OutlinedTextField(value = hoursFromNow, onValueChange = { hoursFromNow = it.filter(Char::isDigit) }, label = { Text("Starts in (Hours)") }, singleLine = true)
                }
                ExposedDropdownMenuBox(expanded = statusExpanded, onExpandedChange = { statusExpanded = !statusExpanded }) {
                    OutlinedTextField(
                        value = status.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Status") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = statusExpanded, onDismissRequest = { statusExpanded = false }, containerColor = ElevatedCarbon) {
                        TournamentStatus.entries.forEach { s ->
                            DropdownMenuItem(text = { Text(s.displayName) }, onClick = { status = s; statusExpanded = false })
                        }
                    }
                }
                OutlinedTextField(value = rules, onValueChange = { if (it.length <= 2000) rules = it }, label = { Text("Rules") }, minLines = 3)
                OutlinedTextField(value = winnerSummary, onValueChange = { if (it.length <= 300) winnerSummary = it }, label = { Text("Winner Summary (Optional)") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Default.AddPhotoAlternate, null, tint = ElectricCyan)
                        Spacer(Modifier.width(6.dp))
                        Text("Result Screenshot", color = ElectricCyan)
                    }
                    if (proofThumb != null) {
                        Base64Thumbnail(proofThumb, "Proof", Modifier.size(44.dp))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val hrs = (hoursFromNow.toLongOrNull() ?: 2L).coerceAtLeast(1L)
                    val matchMillis = editing?.matchTimeMillis ?: (System.currentTimeMillis() + hrs * 3_600_000L)
                    val revealMillis = editing?.roomRevealAtMillis ?: (matchMillis - 900_000L)
                    onSave(
                        editing?.id,
                        title,
                        mode.wireValue,
                        if (gameTitle.trim() == "Free Fire") "Free Fire" else "Free Fire MAX",
                        mapName,
                        entryFee.toLongOrNull() ?: 0L,
                        prizePool.toLongOrNull() ?: 0L,
                        perKill.toLongOrNull() ?: 0L,
                        matchMillis,
                        revealMillis,
                        (maxSlots.toLongOrNull() ?: 48L).coerceIn(2L, 100L),
                        status.wireValue,
                        rules,
                        winnerSummary.takeIf { it.isNotBlank() },
                        proofThumb
                    )
                    onDismiss()
                },
                enabled = title.trim().length >= 3 && rules.trim().length >= 5,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepCyanInk)
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun PublishRoomDialog(
    tournament: Tournament,
    onDismiss: () -> Unit,
    onPublish: (roomId: String, password: String, revealAtMillis: Long, notes: String?) -> Unit
) {
    var roomId by remember { mutableStateOf("") }
    var roomPassword by remember { mutableStateOf("") }
    var revealNow by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCarbon,
        title = { Text("Publish Room: ${tournament.title}", color = ElectricCyan) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = roomId, onValueChange = { if (it.length <= 40) roomId = it }, label = { Text("Custom Room ID") }, singleLine = true)
                OutlinedTextField(value = roomPassword, onValueChange = { if (it.length <= 40) roomPassword = it }, label = { Text("Room Password") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { if (it.length <= 300) notes = it }, label = { Text("Lobby Notes (Optional)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { revealNow = true }, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text(if (revealNow) "✓ Reveal Now" else "Reveal Now", color = ElectricCyan)
                    }
                    OutlinedButton(onClick = { revealNow = false }, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text(if (!revealNow) "✓ At Schedule" else "At Schedule", color = ElectricCyan)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val revealMillis = if (revealNow) System.currentTimeMillis() - 1000L else tournament.roomRevealAtMillis
                    onPublish(roomId, roomPassword, revealMillis, notes.takeIf { it.isNotBlank() })
                    onDismiss()
                },
                enabled = roomId.isNotBlank() && roomPassword.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepCyanInk)
            ) {
                Text("Publish Room")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
