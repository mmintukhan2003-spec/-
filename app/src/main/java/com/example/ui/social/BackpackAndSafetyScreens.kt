package com.example.ui.social

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BlockedUserRecord
import com.example.data.EntryEffectOption
import com.example.data.RumivoCatalogs
import com.example.data.UserAccount
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.RoyalBackdrop
import com.example.ui.components.RoyalGlassCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.LightChampagneGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.RoyalBlueElevated
import com.example.ui.theme.RoyalNavyBg
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextSilverBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackpackCheckInScreen(
    user: UserAccount?,
    onClaimCheckIn: (String) -> Unit,
    onEquipFrame: (String) -> Unit,
    onEquipEntryEffect: (EntryEffectOption) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val todayKey = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
    val alreadyClaimedToday = user?.lastCheckInDate == todayKey
    val currentStreak = user?.checkInStreak ?: 0
    val vipLevel = user?.effectiveVipLevel() ?: 0

    RoyalBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .testTag("backpack_checkin_screen")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("backpack_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BurnishedGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Backpack & Daily Rewards", style = MaterialTheme.typography.headlineMedium, color = BurnishedGold)
                        Text("7-Day Check-In • Frames • Entry Effects • PK Cards", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                    }
                    Icon(Icons.Default.Backpack, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(26.dp))
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 7-Day Daily Check-In Card
                    item {
                        RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.CalendarToday, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(18.dp))
                                    Text("7-Day Check-In Streak", style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                                }
                                Text("Streak: Day $currentStreak / 7", style = MaterialTheme.typography.labelMedium, color = LiveEmerald)
                            }
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RumivoCatalogs.dailyCheckInRewards.forEach { reward ->
                                    val claimed = reward.day <= currentStreak
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (claimed) Color(0x3322E58B) else RoyalBlueElevated,
                                        border = BorderStroke(1.dp, if (claimed) LiveEmerald else BurnishedGold.copy(alpha = 0.4f))
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text("D${reward.day}", style = MaterialTheme.typography.labelSmall, color = if (claimed) LiveEmerald else TextSilverBlue)
                                            Text(RumivoCatalogs.formatCoins(reward.coins), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = BurnishedGold)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            GoldGradientButton(
                                text = if (alreadyClaimedToday) "Already Claimed Today ✓" else "Claim Today's Bonus",
                                enabled = !alreadyClaimedToday,
                                onClick = { onClaimCheckIn(todayKey) },
                                testTag = "claim_daily_checkin_button"
                            )
                        }
                    }

                    // PK Cards Inventory Summary
                    item {
                        RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("BATTLE INVENTORY", style = MaterialTheme.typography.labelSmall, color = TextSilverBlue)
                            Text("⚔️ ${user?.pkCards ?: 0} PK Battle Cards", style = MaterialTheme.typography.titleLarge, color = StudioCyan)
                            Text("Earned from Day-7 check-in streaks and catching Tier 3–5 Rockets.", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                        }
                    }

                    // Entry Effects Selector
                    item {
                        Text("ROOM ENTRY EFFECTS", style = MaterialTheme.typography.labelMedium, color = LightChampagneGold)
                    }
                    items(RumivoCatalogs.entryEffects, key = { it.id }) { effect ->
                        val unlocked = vipLevel >= effect.minVipLevel
                        val equipped = user?.entryEffectId == effect.id
                        RoyalGlassCard(goldBorder = equipped, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Text(effect.emoji, fontSize = 24.sp)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(effect.name, style = MaterialTheme.typography.titleSmall, color = TextIvory)
                                        Text(
                                            if (unlocked) effect.tagline else "Unlocks at VIP ${effect.minVipLevel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (unlocked) TextSilverBlue else BurnishedGold
                                        )
                                    }
                                }
                                Button(
                                    onClick = { onEquipEntryEffect(effect) },
                                    enabled = unlocked && !equipped,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (equipped) LiveEmerald else BurnishedGold,
                                        contentColor = OnGoldDark
                                    ),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(if (equipped) "Active" else if (unlocked) "Equip" else "VIP ${effect.minVipLevel}", fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Owned Frames
                    item {
                        Text("OWNED AVATAR FRAMES (${user?.ownedFrames?.size ?: 0})", style = MaterialTheme.typography.labelMedium, color = LightChampagneGold)
                    }
                    items(user?.ownedFrames ?: emptyList(), key = { it }) { frameId ->
                        val equipped = user?.activeFrameId == frameId
                        RoyalGlassCard(goldBorder = equipped, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = RumivoCatalogs.frameDisplayName(frameId, user?.customNameFrameText ?: ""),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextIvory
                                )
                                OutlinedButton(
                                    onClick = { onEquipFrame(frameId) },
                                    enabled = !equipped,
                                    border = BorderStroke(1.dp, if (equipped) LiveEmerald else BurnishedGold),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(if (equipped) "Equipped" else "Equip", color = if (equipped) LiveEmerald else BurnishedGold)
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
fun SafetyAndLegalScreen(
    blockedUsers: List<BlockedUserRecord>,
    onUnblockUser: (String, String) -> Unit,
    onDeleteAccount: () -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showPolicyDialog by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onNotify(if (granted) "Notification alerts enabled!" else "Notification permission denied.")
    }

    RoyalBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .testTag("safety_legal_screen")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("safety_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BurnishedGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Safety, Privacy & Legal", style = MaterialTheme.typography.headlineMedium, color = BurnishedGold)
                        Text("Moderation, Blocked List, Policies & Account Control", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                    }
                    Icon(Icons.Default.Shield, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(26.dp))
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Notification Alerts Control
                    item {
                        RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Notification Alerts", style = MaterialTheme.typography.titleMedium, color = TextIvory)
                                    Text("Allow alerts for messages, CP proposals & gift receipts.", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            onNotify("Notifications are enabled on this Android version.")
                                        }
                                    },
                                    border = BorderStroke(1.dp, StudioCyan),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Enable", color = StudioCyan)
                                }
                            }
                        }
                    }

                    // Privacy Policy & Terms of Service
                    item {
                        RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("LEGAL & POLICIES", style = MaterialTheme.typography.labelSmall, color = LightChampagneGold)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { showPolicyDialog = "PRIVACY" },
                                    border = BorderStroke(1.dp, BurnishedGold),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.Policy, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Privacy Policy", color = BurnishedGold, fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { showPolicyDialog = "TERMS" },
                                    border = BorderStroke(1.dp, BurnishedGold),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("Terms of Service", color = BurnishedGold, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Blocked Users List
                    item {
                        Text("BLOCKED USERS (${blockedUsers.size})", style = MaterialTheme.typography.labelMedium, color = LightChampagneGold)
                    }
                    if (blockedUsers.isEmpty()) {
                        item {
                            RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("You haven't blocked any users.", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                            }
                        }
                    } else {
                        items(blockedUsers, key = { it.blockedUid }) { record ->
                            RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Block, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(18.dp))
                                        Text(record.blockedName, style = MaterialTheme.typography.titleSmall, color = TextIvory)
                                    }
                                    TextButton(onClick = { onUnblockUser(record.blockedUid, record.blockedName) }) {
                                        Text("Unblock", color = LiveEmerald)
                                    }
                                }
                            }
                        }
                    }

                    // Danger Zone: Permanent Account Deletion (Google Play Mandatory)
                    item {
                        Spacer(Modifier.height(6.dp))
                        RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("ACCOUNT DELETION", style = MaterialTheme.typography.labelSmall, color = AlertCrimson)
                            Text(
                                "Permanently delete your RUMIVO profile, private contact record, and directory listing. This cannot be undone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSilverBlue
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { showDeleteConfirm = true },
                                colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson, contentColor = TextIvory),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_account_button")
                            ) {
                                Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Delete My Account Permanently")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = RoyalNavyBg,
            title = { Text("Delete Account?", color = AlertCrimson, style = MaterialTheme.typography.headlineMedium) },
            text = {
                Text(
                    "Your RUMIVO Digital ID, profile, coins, and saved preferences will be permanently erased and you will be signed out.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextIvory
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson, contentColor = TextIvory)
                ) {
                    Text("Confirm Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel", color = TextSilverBlue) }
            }
        )
    }

    val policy = showPolicyDialog
    if (policy != null) {
        AlertDialog(
            onDismissRequest = { showPolicyDialog = null },
            containerColor = RoyalNavyBg,
            title = {
                Text(
                    text = if (policy == "PRIVACY") "RUMIVO Privacy Policy" else "RUMIVO Terms of Service",
                    color = BurnishedGold,
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Text(
                    text = if (policy == "PRIVACY") {
                        "RUMIVO collects only the data needed to run your voice party account: your Google/Phone sign-in identity, display name, country, language preference, optional profile media picked through the Android Photo Picker, and in-app social records (rooms, messages, follows, safety reports). Private contact info is strictly owner-isolated and never sold. You may permanently delete your account anytime from Safety, Privacy & Legal."
                    } else {
                        "By using RUMIVO, you agree to keep voice rooms and Moments respectful. Harassment, hate speech, spam, scams, impersonation, and illegal content are strictly prohibited and may result in account suspension. Virtual coins, gifts, and avatar frames are digital in-app items with no cash withdrawal value. Users may report or block abusive accounts anytime."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextIvory
                )
            },
            confirmButton = {
                TextButton(onClick = { showPolicyDialog = null }) { Text("Close", color = BurnishedGold) }
            }
        )
    }
}
