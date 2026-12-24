package com.example.ui.room

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DirectoryProfile
import com.example.data.RumivoCatalogs
import com.example.data.SoundboardEffect
import com.example.data.VoiceRoom
import com.example.ui.components.GoldGradientButton
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ImperialRose
import com.example.ui.theme.LightChampagneGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.RoyalBlueElevated
import com.example.ui.theme.RoyalNavyBg
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextSilverBlue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomSettingsDialog(
    room: VoiceRoom,
    directory: List<DirectoryProfile>,
    onDismiss: () -> Unit,
    onSave: (seatCount: Int, coupleMode: Boolean, publicRoom: Boolean, themeId: String, pin: String) -> Unit,
    onUpdateIdentity: (title: String, coverUrl: String) -> Unit = { _, _ -> },
    onManageAdmin: (targetUid: String, add: Boolean) -> Unit
) {
    var roomTitle by remember { mutableStateOf(room.title) }
    var roomCoverUrl by remember { mutableStateOf(room.coverUrl) }
    var seatCount by remember { mutableIntStateOf(room.seatCount) }
    var coupleMode by remember { mutableStateOf(room.coupleModeEnabled) }
    var publicRoom by remember { mutableStateOf(room.publicRoom) }
    var themeId by remember { mutableStateOf(room.themeId) }
    var pin by remember { mutableStateOf(room.passwordPin) }
    var adminDigitalId by remember { mutableStateOf("") }

    val context = LocalContext.current
    val roomDpPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            roomCoverUrl = uri.toString()
        }
    }

    val maxAdmins = room.maxAdminSlots()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalNavyBg,
        title = { Text("Room Settings & Controls", color = BurnishedGold, style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Room Name & Room DP (Unlimited)", style = MaterialTheme.typography.labelLarge, color = LightChampagneGold)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (roomCoverUrl.isNotBlank()) {
                        AsyncImage(
                            model = roomCoverUrl,
                            contentDescription = "Room DP preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.5.dp, BurnishedGold, RoundedCornerShape(12.dp))
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RoyalBlueElevated,
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = "Pick room DP",
                                tint = BurnishedGold,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = roomTitle,
                            onValueChange = { roomTitle = it.take(80) },
                            label = { Text("Room Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("room_settings_title_input")
                        )
                        OutlinedButton(
                            onClick = {
                                roomDpPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth().testTag("pick_room_dp_button")
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (roomCoverUrl.isBlank()) "Choose Room DP" else "Change Room DP", color = TextIvory, fontSize = 12.sp)
                        }
                    }
                }
                Text("Seat Resizing (10, 15, or 21 Seats)", style = MaterialTheme.typography.labelLarge, color = LightChampagneGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 15, 21).forEach { count ->
                        FilterChip(
                            selected = seatCount == count,
                            onClick = { seatCount = count },
                            label = { Text("$count Seats") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BurnishedGold, selectedLabelColor = OnGoldDark)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Couple Mode (Glowing Dual-Seats)", style = MaterialTheme.typography.labelLarge, color = ImperialRose)
                        Text("Pairs seats with glowing heart bridges", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                    }
                    Switch(checked = coupleMode, onCheckedChange = { coupleMode = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (publicRoom) "Visibility: PUBLIC MODE" else "Visibility: UNPUBLIC MODE",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (publicRoom) LiveEmerald else AlertCrimson
                        )
                        Text(
                            if (publicRoom) "Visible to all users on Home" else "Completely hidden from regular users",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSilverBlue
                        )
                    }
                    Switch(checked = publicRoom, onCheckedChange = { publicRoom = it })
                }

                Text("Room Theme", style = MaterialTheme.typography.labelLarge, color = LightChampagneGold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RumivoCatalogs.roomThemes.forEach { t ->
                        FilterChip(
                            selected = themeId == t.id,
                            onClick = { themeId = t.id },
                            label = { Text(t.name, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("Room Password Lock (leave blank to unlock)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Room Admin Limit (5 for Lv.1-119, 10 for Lv.120+)
                var adminError by remember { mutableStateOf<String?>(null) }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoyalBlueElevated,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Room Admins: ${room.adminUids.size}/$maxAdmins",
                            style = MaterialTheme.typography.titleSmall,
                            color = BurnishedGold
                        )
                        Text(
                            if (room.roomLevel < 120) "Room Lv.${room.roomLevel} (Lv.1–119 max 5 admins • Unlocks 10 at Lv.120+)"
                            else "Room Lv.${room.roomLevel} (Lv.120+ Unlocked: Max 10 Admins!)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSilverBlue
                        )
                        if (room.adminUids.isNotEmpty()) {
                            room.adminUids.forEach { adminUid ->
                                val profile = directory.firstOrNull { it.userId == adminUid }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "• ${profile?.displayName ?: "Admin"} (${profile?.digitalId ?: adminUid.take(6)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextIvory,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { onManageAdmin(adminUid, false) }) {
                                        Text("Remove", color = AlertCrimson, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = adminDigitalId,
                            onValueChange = {
                                adminDigitalId = it.trim().uppercase().take(24)
                                adminError = null
                            },
                            label = { Text("Assign Admin by Digital ID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (adminError != null) {
                            Text(adminError ?: "", style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
                        }
                        Button(
                            onClick = {
                                val trimmed = adminDigitalId.trim()
                                if (trimmed.isBlank()) {
                                    adminError = "Enter a member's Digital ID (e.g. RM-123456)."
                                    return@Button
                                }
                                if (room.adminUids.size >= maxAdmins) {
                                    adminError = "Room Admin cap reached (${room.adminUids.size}/$maxAdmins)."
                                    return@Button
                                }
                                val found = directory.firstOrNull { it.digitalId.equals(trimmed, ignoreCase = true) }
                                if (found == null) {
                                    adminError = "No RUMIVO user found for Digital ID '$trimmed'."
                                } else {
                                    adminError = null
                                    onManageAdmin(found.userId, true)
                                    adminDigitalId = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Add Room Admin", color = OnGoldDark)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleanTitle = roomTitle.trim()
                    if (cleanTitle.isNotEmpty() && (cleanTitle != room.title || roomCoverUrl != room.coverUrl)) {
                        onUpdateIdentity(cleanTitle, roomCoverUrl)
                    }
                    onSave(seatCount, coupleMode, publicRoom, themeId, pin)
                },
                modifier = Modifier.testTag("save_room_settings_button")
            ) {
                Text("Save Settings", color = BurnishedGold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = TextSilverBlue) }
        }
    )
}

@Composable
fun SoundboardDialog(
    onDismiss: () -> Unit,
    onPlayEffect: (SoundboardEffect) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalNavyBg,
        title = { Text("Live Party Soundboard", color = BurnishedGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RumivoCatalogs.soundboardEffects.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { effect ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = RoyalBlueElevated,
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onPlayEffect(effect) }
                                    .testTag("sound_${effect.id}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Text(effect.emoji, fontSize = 24.sp)
                                    Spacer(Modifier.height(4.dp))
                                    Text(effect.label, style = MaterialTheme.typography.labelMedium, color = TextIvory)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = BurnishedGold) }
        }
    )
}

@Composable
fun MicQueueDialog(
    room: VoiceRoom,
    currentUserId: String,
    directory: List<DirectoryProfile>,
    onDismiss: () -> Unit,
    onToggleQueue: () -> Unit
) {
    val inQueue = currentUserId in room.micQueueUids
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalNavyBg,
        title = { Text("Mic Queue (${room.micQueueUids.size} Waiting)", color = BurnishedGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (room.micQueueUids.isEmpty()) {
                    Text("No one is waiting in the Mic Queue right now.", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                } else {
                    room.micQueueUids.forEachIndexed { idx, uid ->
                        val profile = directory.firstOrNull { it.userId == uid }
                        Text(
                            "#${idx + 1} ${profile?.displayName ?: "Member"} (${profile?.digitalId ?: uid.take(6)})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextIvory
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                GoldGradientButton(
                    text = if (inQueue) "Leave Mic Queue" else "Request Mic Slot",
                    onClick = onToggleQueue,
                    testTag = "toggle_mic_queue_button"
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = TextSilverBlue) }
        }
    )
}

@Composable
fun YoutubeMusicDialog(
    room: VoiceRoom,
    onDismiss: () -> Unit,
    onUpdateMusic: (title: String, url: String, playing: Boolean) -> Unit
) {
    val context = LocalContext.current
    var titleInput by remember { mutableStateOf(room.youtubeTitle) }
    var urlInput by remember { mutableStateOf(room.youtubeUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalNavyBg,
        title = { Text("YouTube Room Music Player", color = BurnishedGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Synced Royal Lounge Playlist", style = MaterialTheme.typography.labelMedium, color = StudioCyan)
                RumivoCatalogs.curatedYoutubeTracks.forEach { (trackTitle, trackUrl) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (urlInput == trackUrl) Color(0x33F5C542) else RoyalBlueElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                titleInput = trackTitle
                                urlInput = trackUrl
                                onUpdateMusic(trackTitle, trackUrl, true)
                            }
                    ) {
                        Text(
                            "🎵 $trackTitle",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextIvory,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it.take(100) },
                    label = { Text("Track Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it.take(280) },
                    label = { Text("YouTube URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onUpdateMusic(titleInput, urlInput, !room.musicPlaying) },
                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            if (room.musicPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = OnGoldDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (room.musicPlaying) "Pause" else "Play", color = OnGoldDark)
                    }
                    Button(
                        onClick = {
                            if (urlInput.startsWith("http")) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(urlInput)))
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlueElevated),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, tint = LightChampagneGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("YouTube", color = LightChampagneGold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = BurnishedGold) }
        }
    )
}
