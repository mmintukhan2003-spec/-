package com.example.ui.messages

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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Send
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CpProposal
import com.example.data.DirectoryProfile
import com.example.data.InboxMessage
import com.example.data.RumivoCatalogs
import com.example.data.UserAccount
import com.example.ui.components.CopyActionChip
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.RoyalGlassCard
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

@Composable
fun MessagesInboxScreen(
    user: UserAccount?,
    inboxMessages: List<InboxMessage>,
    cpProposals: List<CpProposal>,
    directory: List<DirectoryProfile>,
    onRespondCpProposal: (CpProposal, Boolean) -> Unit,
    onSendPrivateMessage: (recipientUid: String, title: String, body: String) -> Unit,
    onSendCpProposal: (target: DirectoryProfile, ringName: String, costCoins: Long) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showComposeDialog by remember { mutableStateOf(false) }

    val filteredInbox = remember(inboxMessages, selectedFilter) {
        when (selectedFilter) {
            "CP" -> inboxMessages.filter { it.category == "CP_PROPOSAL" }
            "RECEIPTS" -> inboxMessages.filter { it.category == "SYSTEM_RECEIPT" }
            "PRIVATE" -> inboxMessages.filter { it.category == "PRIVATE" }
            else -> inboxMessages
        }
    }

    val pendingProposals = cpProposals.filter { it.status == "PENDING" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("messages_inbox_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("MESSAGES & INBOX", style = MaterialTheme.typography.headlineLarge, color = BurnishedGold)
                    Text("Private Chats • CP Proposal Cards • System Receipts", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                    val myId = user?.digitalId.orEmpty()
                    if (myId.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("My ID: $myId", style = MaterialTheme.typography.labelSmall, color = LightChampagneGold)
                            CopyActionChip(
                                textToCopy = myId,
                                label = "Copy ID",
                                copiedMessage = "Digital ID $myId copied",
                                testTag = "copy_messages_digital_id"
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BurnishedGold
                ) {
                    TextButton(
                        onClick = { showComposeDialog = true },
                        modifier = Modifier.testTag("compose_inbox_button")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "New message", tint = OnGoldDark, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New", color = OnGoldDark)
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL" to "All", "CP" to "CP Cards", "PRIVATE" to "Private", "RECEIPTS" to "Receipts").forEach { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BurnishedGold,
                            selectedLabelColor = OnGoldDark
                        )
                    )
                }
            }
        }

        // Interactive CP Proposal Cards (Inbox Approval + 24h 100% Auto-Refund)
        if (pendingProposals.isNotEmpty() && (selectedFilter == "ALL" || selectedFilter == "CP")) {
            item {
                Text("INTERACTIVE CP PROPOSAL CARDS", style = MaterialTheme.typography.labelLarge, color = ImperialRose)
            }
            items(pendingProposals, key = { "cp_${it.id}" }) { proposal ->
                val isReceiver = user?.userId == proposal.receiverUid
                val remainingHrs = ((proposal.expiresAtMs - System.currentTimeMillis()).coerceAtLeast(0L) / 3_600_000L)
                RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth().testTag("cp_card_${proposal.id}")) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Favorite, contentDescription = null, tint = ImperialRose, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isReceiver) "${proposal.senderName} proposed CP!" else "Sent CP Proposal to ${proposal.receiverName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = LightChampagneGold
                            )
                            Text(
                                text = "💍 ${proposal.ringName} (${RumivoCatalogs.formatCoins(proposal.ringCostCoins)} Coins)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextIvory
                            )
                            Text(
                                text = "Auto-refund in ${remainingHrs}h if not accepted (100% coins returned)",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioCyan
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (isReceiver) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GoldGradientButton(
                                text = "Accept CP",
                                onClick = { onRespondCpProposal(proposal, true) },
                                modifier = Modifier.weight(1f),
                                testTag = "accept_cp_${proposal.id}"
                            )
                            OutlinedButton(
                                onClick = { onRespondCpProposal(proposal, false) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("decline_cp_${proposal.id}"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, AlertCrimson)
                            ) {
                                Text("Decline (100% Refund)", color = AlertCrimson, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    } else {
                        Button(
                            onClick = { onRespondCpProposal(proposal, false) },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlueElevated),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Cancel Proposal & Auto-Refund 100%", color = LightChampagneGold)
                        }
                    }
                }
            }
        }

        if (filteredInbox.isEmpty()) {
            item {
                RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Inbox is quiet", style = MaterialTheme.typography.titleMedium, color = TextIvory)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "System INR recharge receipts, Rocket rewards, private messages, and CP proposal cards appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSilverBlue
                    )
                }
            }
        } else {
            items(filteredInbox, key = { it.id }) { msg ->
                val icon = when (msg.category) {
                    "CP_PROPOSAL" -> Icons.Default.Favorite
                    "SYSTEM_RECEIPT" -> Icons.Default.ReceiptLong
                    else -> Icons.Default.Mail
                }
                val accent = when (msg.category) {
                    "CP_PROPOSAL" -> ImperialRose
                    "SYSTEM_RECEIPT" -> BurnishedGold
                    else -> StudioCyan
                }
                RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(icon, contentDescription = msg.category, tint = accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(msg.title, style = MaterialTheme.typography.titleSmall, color = TextIvory, modifier = Modifier.weight(1f))
                                if (msg.amountInr > 0) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = Color(0x3322E58B)) {
                                        Text(
                                            "₹${msg.amountInr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LiveEmerald,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(msg.body, style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                            if (msg.coinsDelta != 0L) {
                                Spacer(Modifier.height(4.dp))
                                val sign = if (msg.coinsDelta > 0) "+" else ""
                                Text(
                                    "$sign${RumivoCatalogs.formatCoins(msg.coinsDelta)} Coins",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (msg.coinsDelta > 0) LiveEmerald else LightChampagneGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComposeDialog) {
        val otherUsers = directory.filter { it.userId != user?.userId }
        var targetIdInput by remember { mutableStateOf(otherUsers.firstOrNull()?.digitalId ?: "") }
        var bodyInput by remember { mutableStateOf("") }
        var asCpProposal by remember { mutableStateOf(false) }
        var composeError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showComposeDialog = false },
            containerColor = RoyalNavyBg,
            title = { Text("Send Message or CP Proposal", color = BurnishedGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = targetIdInput,
                        onValueChange = {
                            targetIdInput = it.trim().uppercase().take(24)
                            composeError = null
                        },
                        label = { Text("Recipient Digital ID (e.g., RM-123456)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (otherUsers.isNotEmpty()) {
                        Text("Quick pick:", style = MaterialTheme.typography.labelSmall, color = TextSilverBlue)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            otherUsers.take(3).forEach { profile ->
                                FilterChip(
                                    selected = targetIdInput == profile.digitalId,
                                    onClick = {
                                        targetIdInput = profile.digitalId
                                        composeError = null
                                    },
                                    label = { Text(profile.displayName.take(10)) }
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !asCpProposal,
                            onClick = {
                                asCpProposal = false
                                composeError = null
                            },
                            label = { Text("Private DM") }
                        )
                        FilterChip(
                            selected = asCpProposal,
                            onClick = {
                                asCpProposal = true
                                composeError = null
                            },
                            label = { Text("💍 CP Proposal (500K)") }
                        )
                    }
                    if (!asCpProposal) {
                        OutlinedTextField(
                            value = bodyInput,
                            onValueChange = {
                                bodyInput = it.take(400)
                                composeError = null
                            },
                            label = { Text("Message") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            "Sends an interactive CP Card to receiver's Inbox. If declined or ignored for 24 hours, 100% of 500K Coins auto-refunds!",
                            style = MaterialTheme.typography.bodySmall,
                            color = ImperialRose
                        )
                    }
                    if (composeError != null) {
                        Text(
                            text = composeError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertCrimson
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmedId = targetIdInput.trim()
                    if (trimmedId.isBlank()) {
                        composeError = "Please enter a recipient Digital ID."
                        return@TextButton
                    }
                    val target = directory.firstOrNull { it.digitalId.equals(trimmedId, ignoreCase = true) }
                    if (target == null) {
                        composeError = "No RUMIVO member found with Digital ID '$trimmedId'."
                        return@TextButton
                    }
                    if (target.userId == user?.userId) {
                        composeError = "You cannot send this to your own Digital ID."
                        return@TextButton
                    }
                    if (asCpProposal) {
                        onSendCpProposal(target, "Royal Promise Ring", 500_000L)
                        showComposeDialog = false
                    } else if (bodyInput.isBlank()) {
                        composeError = "Please enter a message before sending."
                    } else {
                        onSendPrivateMessage(target.userId, "Message from ${user?.displayName ?: "Member"}", bodyInput.trim())
                        showComposeDialog = false
                    }
                }) {
                    Text("Send", color = BurnishedGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showComposeDialog = false }) {
                    Text("Cancel", color = TextSilverBlue)
                }
            }
        )
    }
}
