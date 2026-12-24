package com.example.ui.room

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.SportsKabaddi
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RumivoCatalogs
import com.example.data.SeatSlot
import com.example.data.VoiceRoom
import com.example.ui.components.GoldGradientButton
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.DeepAntiqueGold
import com.example.ui.theme.ImperialRose
import com.example.ui.theme.LightChampagneGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.RoyalBlueElevated
import com.example.ui.theme.RoyalNavyBg
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextSilverBlue

@Composable
fun VipEntryEffectBanner(
    entryText: String,
    activeUntilMs: Long,
    nowMs: Long
) {
    val visible = entryText.isNotBlank() && nowMs < activeUntilMs
    val isFounderEntry = entryText.contains("WELCOME OWNER", ignoreCase = true) ||
        entryText.contains("FOUNDER SIR", ignoreCase = true)
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut()
    ) {
        Surface(
            shape = RoundedCornerShape(if (isFounderEntry) 14.dp else 12.dp),
            color = Color.Transparent,
            border = BorderStroke(
                width = if (isFounderEntry) 1.5.dp else 0.dp,
                color = if (isFounderEntry) LightChampagneGold else Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp)
                .testTag(if (isFounderEntry) "founder_entry_effect_banner" else "vip_entry_effect_banner")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            if (isFounderEntry) {
                                listOf(Color(0xFF3A1F00), BurnishedGold, LightChampagneGold, BurnishedGold, Color(0xFF3A1F00))
                            } else {
                                listOf(Color(0xEE4A2B00), BurnishedGold, Color(0xEE4A2B00))
                            }
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = if (isFounderEntry) 9.dp else 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isFounderEntry) Icons.Default.EmojiEvents else Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = OnGoldDark,
                        modifier = Modifier.size(if (isFounderEntry) 19.dp else 16.dp)
                    )
                    Text(
                        text = entryText,
                        style = if (isFounderEntry) {
                            MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                        } else {
                            MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        },
                        color = OnGoldDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun LivePkBattleBar(
    room: VoiceRoom,
    nowMs: Long,
    canManageRoom: Boolean,
    onEndPk: () -> Unit
) {
    val remainingSec = ((room.pkEndsAtMs - nowMs) / 1000L).coerceAtLeast(0L)
    if (!room.pkActive && room.pkWinnerLabel.isBlank()) return

    val total = (room.pkScoreA + room.pkScoreB).coerceAtLeast(1L)
    val leftWeight = if (room.pkScoreA == 0L && room.pkScoreB == 0L) 0.5f
    else (room.pkScoreA.toFloat() / total.toFloat()).coerceIn(0.12f, 0.88f)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xEE181134),
        border = BorderStroke(1.dp, ImperialRose),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("live_pk_battle_bar")
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = if (room.pkActive) Icons.Default.SportsKabaddi else Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = BurnishedGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (room.pkActive) {
                            val mins = remainingSec / 60L
                            val secs = remainingSec % 60L
                            "LIVE PK BATTLE • ${mins}:${secs.toString().padStart(2, '0')}"
                        } else {
                            room.pkWinnerLabel
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = LightChampagneGold
                    )
                }
                if (canManageRoom && room.pkActive) {
                    Text(
                        text = "End PK",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = AlertCrimson,
                        modifier = Modifier
                            .clickable(onClick = onEndPk)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                Box(
                    modifier = Modifier
                        .weight(leftWeight)
                        .fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(Color(0xFF2563EB), StudioCyan))),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = " ${RumivoCatalogs.formatCoins(room.pkScoreA)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextIvory,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f - leftWeight)
                        .fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(ImperialRose, AlertCrimson))),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = "${RumivoCatalogs.formatCoins(room.pkScoreB)} ",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextIvory,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(3.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(room.ownerName.take(18), style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                Text(room.pkOpponentName.ifBlank { "Challenger" }.take(18), style = MaterialTheme.typography.labelSmall, color = ImperialRose)
            }
        }
    }
}

@Composable
fun StartPkBattleDialog(
    onDismiss: () -> Unit,
    onStartPk: (opponentName: String, durationMinutes: Int) -> Unit
) {
    var opponentName by remember { mutableStateOf("Royal Rival Squad") }
    var durationMinutes by remember { mutableIntStateOf(3) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalNavyBg,
        title = { Text("Start Live PK Battle", color = BurnishedGold, style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Launch a timed Gift PK Battle inside this voice room. Every gift sent boosts your team's live bar!",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSilverBlue
                )
                OutlinedTextField(
                    value = opponentName,
                    onValueChange = { opponentName = it.take(40) },
                    label = { Text("Opponent Name / Team") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Duration", style = MaterialTheme.typography.labelMedium, color = LightChampagneGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 3, 5).forEach { mins ->
                        FilterChip(
                            selected = durationMinutes == mins,
                            onClick = { durationMinutes = mins },
                            label = { Text("$mins min") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BurnishedGold,
                                selectedLabelColor = OnGoldDark
                            )
                        )
                    }
                }
                GoldGradientButton(
                    text = "Launch PK Battle ⚔️",
                    onClick = {
                        onStartPk(opponentName, durationMinutes)
                        onDismiss()
                    },
                    testTag = "launch_pk_battle_button"
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSilverBlue) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportContentDialog(
    targetType: String,
    targetName: String,
    onDismiss: () -> Unit,
    onSubmitReport: (reason: String, details: String) -> Unit
) {
    var selectedReason by remember { mutableStateOf("HARASSMENT") }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalNavyBg,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Flag, contentDescription = null, tint = AlertCrimson)
                Text("Report $targetType", color = BurnishedGold, style = MaterialTheme.typography.headlineMedium)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Reporting: $targetName",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextIvory
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RumivoCatalogs.reportReasons.forEach { (code, label) ->
                        FilterChip(
                            selected = selectedReason == code,
                            onClick = { selectedReason = code },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AlertCrimson,
                                selectedLabelColor = TextIvory,
                                containerColor = RoyalBlueElevated,
                                labelColor = TextSilverBlue
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(250) },
                    label = { Text("Additional details (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmitReport(selectedReason, details)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson, contentColor = TextIvory)
            ) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSilverBlue) }
        }
    )
}

@Composable
fun RoomAdminSeatActionsDialog(
    room: VoiceRoom,
    onDismiss: () -> Unit,
    onKickSeat: (Int) -> Unit,
    onToggleLockSeat: (Int) -> Unit,
    onBlockUser: (String, String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalNavyBg,
        title = { Text("Room Moderation & Seats", color = BurnishedGold, style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Kick speakers, lock/unlock mics, or block disruptive members.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSilverBlue
                )
                val occupied = room.seats.filter { it.occupantUid.isNotBlank() }
                if (occupied.isEmpty()) {
                    Text("No seated speakers right now.", style = MaterialTheme.typography.bodySmall, color = TextIvory)
                } else {
                    occupied.forEach { slot: SeatSlot ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RoyalBlueElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Mic #${slot.seatIndex + 1} • ${slot.occupantName}", style = MaterialTheme.typography.labelLarge, color = TextIvory)
                                    Text("ID: ${slot.occupantDigitalId}", style = MaterialTheme.typography.labelSmall, color = TextSilverBlue)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { onKickSeat(slot.seatIndex) },
                                        border = BorderStroke(1.dp, BurnishedGold),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Default.PersonRemove, contentDescription = "Kick", tint = BurnishedGold, modifier = Modifier.size(16.dp))
                                    }
                                    OutlinedButton(
                                        onClick = { onBlockUser(slot.occupantUid, slot.occupantName) },
                                        border = BorderStroke(1.dp, AlertCrimson),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Default.Block, contentDescription = "Block", tint = AlertCrimson, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { onToggleLockSeat(0) },
                    border = BorderStroke(1.dp, DeepAntiqueGold),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    val locked0 = room.seats.firstOrNull()?.locked == true
                    Text(if (locked0) "Unlock Host Seat #1" else "Lock Host Seat #1", color = BurnishedGold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = LiveEmerald) }
        }
    )
}
