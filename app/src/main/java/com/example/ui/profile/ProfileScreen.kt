package com.example.ui.profile

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RumivoCatalogs
import com.example.data.UserAccount
import com.example.ui.components.CopyActionChip
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.RoyalFramedAvatar
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.TieredVipBadge
import com.example.ui.components.UserPrivilegeBadges
import com.example.ui.components.VipBadgeSize
import com.example.ui.components.VipTierShowcaseStrip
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
fun ProfileMeScreen(
    user: UserAccount?,
    onOpenRecharge: () -> Unit,
    onOpenFrameMall: () -> Unit,
    onOpenCpSpace: () -> Unit,
    onOpenHostAgencyPanel: () -> Unit,
    onOpenSuperAdminPanel: () -> Unit,
    onOpenBackpack: () -> Unit = {},
    onOpenStudio: () -> Unit = {},
    onOpenSafetyLegal: () -> Unit = {},
    onUpdateLanguageAndCountry: (language: String, country: String) -> Unit,
    onUpdateDisplayName: (newName: String) -> Unit = {},
    onUpdateAvatar: (uri: String, isAnimatedGif: Boolean) -> Unit,
    onEquipFrame: (String) -> Unit,
    onPlayCoinGame: () -> Unit,
    onSignOut: () -> Unit
) {
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var showOwnedFramesDialog by remember { mutableStateOf(false) }
    var pickingGifDp by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onUpdateAvatar(uri.toString(), pickingGifDp)
        }
    }

    val isFounder = user?.isFounder() == true
    val vipLevel = user?.effectiveVipLevel() ?: 0
    val vip1RemainingDays = if (vipLevel == 1 && (user?.vipExpiresAtMs ?: 0L) > System.currentTimeMillis()) {
        (((user?.vipExpiresAtMs ?: 0L) - System.currentTimeMillis()) / 86_400_000L).coerceIn(1L, 7L)
    } else 0L

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_me_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header Card
        item {
            RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoyalFramedAvatar(
                        displayName = user?.displayName ?: "Royal Guest",
                        avatarUrl = user?.avatarUrl ?: "",
                        animatedGifUrl = user?.animatedGifAvatarUrl ?: "",
                        frameId = user?.activeFrameId ?: "starter_welcome",
                        customNameFrameText = user?.customNameFrameText ?: "",
                        vipLevel = vipLevel,
                        size = 72.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = user?.displayName ?: "Loading...",
                                style = MaterialTheme.typography.headlineMedium,
                                color = BurnishedGold,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            IconButton(
                                onClick = { showEditNameDialog = true },
                                modifier = Modifier.testTag("edit_display_name_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit display name",
                                    tint = LightChampagneGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (isFounder) {
                            Text(
                                text = "👑 Official App Owner",
                                style = MaterialTheme.typography.labelSmall,
                                color = LightChampagneGold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Digital ID: ${user?.digitalId ?: "RM-......"}",
                                style = MaterialTheme.typography.labelLarge,
                                color = LightChampagneGold
                            )
                            val myDigitalId = user?.digitalId.orEmpty()
                            if (myDigitalId.isNotBlank()) {
                                CopyActionChip(
                                    textToCopy = myDigitalId,
                                    label = "Copy ID",
                                    copiedMessage = "Digital ID $myDigitalId copied",
                                    testTag = "copy_profile_digital_id"
                                )
                            }
                        }
                        Text(
                            text = "${user?.country ?: "India"} • Language: ${user?.accountLanguage ?: "English"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioCyan
                        )
                        Spacer(Modifier.height(6.dp))
                        UserPrivilegeBadges(
                            vipLevel = vipLevel,
                            accountLevel = user?.accountLevel ?: 1,
                            hasGamerTag = user?.hasActiveGamerTag() ?: false,
                            isFounder = isFounder
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Avatar, VIP 12 Animated GIF DP & Language quick actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            pickingGifDp = false
                            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).testTag("pick_avatar_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Avatar", color = TextIvory, fontSize = 11.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            if (vipLevel >= 12) {
                                pickingGifDp = true
                                mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            } else {
                                onUpdateAvatar("", true) // triggers clear VIP 12 lock notice
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("vip12_gif_dp_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (vipLevel >= 12) LiveEmerald else ImperialRose)
                    ) {
                        Icon(
                            if (vipLevel >= 12) Icons.Default.Gif else Icons.Default.Lock,
                            contentDescription = "VIP 12 Animated GIF DP",
                            tint = if (vipLevel >= 12) LiveEmerald else ImperialRose,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (vipLevel >= 12) "GIF DP" else "VIP 12 GIF", color = TextIvory, fontSize = 11.sp)
                    }

                    OutlinedButton(
                        onClick = { showLanguageDialog = true },
                        modifier = Modifier.weight(1f).testTag("change_language_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StudioCyan)
                    ) {
                        Icon(Icons.Default.Language, contentDescription = "Language", tint = StudioCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Lang", color = TextIvory, fontSize = 11.sp)
                    }
                }
            }
        }

        // Wallet & Owner-Direct INR Recharge Banner
        item {
            RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("COIN WALLET", style = MaterialTheme.typography.labelSmall, color = TextSilverBlue)
                        Text(
                            text = "🪙 ${RumivoCatalogs.formatCoins(user?.coins ?: 0L)} Coins",
                            style = MaterialTheme.typography.headlineLarge,
                            color = BurnishedGold
                        )
                        Text(
                            text = "Cumulative Recharge: ₹${user?.cumulativeRechargeInr ?: 0L} • PK Cards: ${user?.pkCards ?: 0}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSilverBlue
                        )
                    }
                    GoldGradientButton(
                        text = "₹ Recharge",
                        onClick = onOpenRecharge,
                        modifier = Modifier.width(126.dp),
                        testTag = "profile_recharge_button"
                    )
                }
            }
        }

        // VIP 1-12, Level 100 & Recharge Milestone Progress Card
        item {
            RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ROYAL PRIVILEGES & MILESTONES", style = MaterialTheme.typography.titleSmall, color = BurnishedGold)
                    if (vipLevel > 0) {
                        TieredVipBadge(
                            vipLevel = vipLevel,
                            size = VipBadgeSize.Showcase,
                            showTierTitle = true
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))

                Text(
                    text = when {
                        vipLevel == 1 -> "VIP 1 Active — Expires strictly in ${vip1RemainingDays}d (Max 7 days)"
                        vipLevel in 2..11 -> "VIP $vipLevel Active — Reach VIP 12 to unlock Animated GIF Profile Picture"
                        vipLevel >= 12 -> "VIP 12 Supreme — Animated GIF Profile Picture UNLOCKED!"
                        else -> "VIP 0 — Recharge to unlock VIP 1–12 (VIP 1 expires strictly after 7 days)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = LightChampagneGold
                )
                Spacer(Modifier.height(8.dp))
                VipTierShowcaseStrip(currentVipLevel = vipLevel)

                Spacer(Modifier.height(8.dp))
                val lvProgress = ((user?.accountLevel ?: 1).toFloat() / 100f).coerceIn(0f, 1f)
                Text(
                    text = if (user?.hasLevel100Privilege() == true) {
                        "Lv.100 Legend UNLOCKED: Lv.100 Frame + Tag + Official Board VIP Seat Access!"
                    } else {
                        "Account Level ${user?.accountLevel ?: 1}/100 (Lv.100 unlocks Legend Frame, Tag & Official Board VIP Seats)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextIvory
                )
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { lvProgress },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = BurnishedGold,
                    trackColor = RoyalBlueElevated
                )
                val giftXpInCurrentLv = (user?.giftCoinsSent ?: 0L) % 250_000L
                val giftXpProgress = (giftXpInCurrentLv.toFloat() / 250_000f).coerceIn(0f, 1f)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Gifting XP: ${RumivoCatalogs.formatCoins(giftXpInCurrentLv)} / 250K coins to Lv.${(user?.accountLevel ?: 1) + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioCyan
                )
                Spacer(Modifier.height(3.dp))
                LinearProgressIndicator(
                    progress = { giftXpProgress },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = StudioCyan,
                    trackColor = RoyalBlueElevated
                )

                Spacer(Modifier.height(10.dp))
                val inrTotal = user?.cumulativeRechargeInr ?: 0L
                Text(
                    text = "• ₹10,000 Custom Name Frame: ${if (user?.hasCustomNameFrameUnlocked() == true) "UNLOCKED (${user.customNameFrameText.ifBlank { user.displayName }})" else "₹$inrTotal / ₹10,000"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (user?.hasCustomNameFrameUnlocked() == true) LiveEmerald else TextSilverBlue
                )
                Text(
                    text = "• ₹15,000 + Coin Gameplay GAMER Tag: ${if (user?.hasActiveGamerTag() == true) "ACTIVE" else "₹$inrTotal / ₹15,000 (Zero tag for free play)"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (user?.hasActiveGamerTag() == true) LiveEmerald else TextSilverBlue
                )

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onPlayCoinGame,
                        modifier = Modifier.weight(1f).testTag("play_coin_game_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, LiveEmerald)
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Coin Spin (5K)", color = TextIvory, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { showOwnedFramesDialog = true },
                        modifier = Modifier.weight(1f).testTag("my_frames_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BurnishedGold)
                    ) {
                        Text("My Frames (${user?.ownedFrames?.size ?: 0})", color = LightChampagneGold, fontSize = 12.sp)
                    }
                }
            }
        }

        // Feature Navigation Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProfileMenuRow(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = "Owner-Direct INR (₹) Auto-Recharge",
                    subtitle = "₹100 = 1M • ₹130 = 2M • ₹180 = 35M BEST VALUE",
                    accent = BurnishedGold,
                    testTag = "menu_recharge",
                    onClick = onOpenRecharge
                )
                ProfileMenuRow(
                    icon = Icons.Default.Storefront,
                    title = "Coin Frame Store (Frame Mall)",
                    subtitle = "7-Day & 30-Day Starter, Love, Party Fire & Royal Luxury",
                    accent = StudioCyan,
                    testTag = "menu_frame_mall",
                    onClick = onOpenFrameMall
                )
                ProfileMenuRow(
                    icon = Icons.Default.Favorite,
                    title = "Exclusive CP (Couple) Space",
                    subtitle = if (user?.cpPartnerUid?.isNotBlank() == true) {
                        "Paired with ${user.cpPartnerName} • CP Level ${user.cpLevel}"
                    } else {
                        "Send Inbox CP Proposal • 24h Refund • 72h Level Recovery"
                    },
                    accent = ImperialRose,
                    testTag = "menu_cp_space",
                    onClick = onOpenCpSpace
                )
                ProfileMenuRow(
                    icon = Icons.Default.Backpack,
                    title = "Backpack & 7-Day Daily Check-In",
                    subtitle = "Streak Day ${user?.checkInStreak ?: 0}/7 • Entry Effects • PK Cards (${user?.pkCards ?: 0})",
                    accent = LiveEmerald,
                    testTag = "menu_backpack",
                    onClick = onOpenBackpack
                )
                ProfileMenuRow(
                    icon = Icons.Default.AutoAwesome,
                    title = "RUMIVO Studio (Chat, Voice, Docs & Game)",
                    subtitle = "Gemini Chat • Mic/TTS • File Analyzer • Scorer • Royal Match",
                    accent = BurnishedGold,
                    testTag = "menu_studio",
                    onClick = onOpenStudio
                )
                ProfileMenuRow(
                    icon = Icons.Default.BusinessCenter,
                    title = "Panel 2: Host & Agency Management Panel",
                    subtitle = "Agency Owner Dashboard & Host Earnings / Requests Center",
                    accent = LiveEmerald,
                    testTag = "menu_host_agency",
                    onClick = onOpenHostAgencyPanel
                )
                ProfileMenuRow(
                    icon = Icons.Default.AdminPanelSettings,
                    title = "Panel 1: Master Super Admin & Frame Generator",
                    subtitle = "Owner PIN/ID Protected • 100% INR Ledger • 25% Rocket Vault",
                    accent = LightChampagneGold,
                    testTag = "menu_super_admin",
                    onClick = onOpenSuperAdminPanel
                )
                ProfileMenuRow(
                    icon = Icons.Default.Share,
                    title = "Invite Friends & Share RUMIVO",
                    subtitle = "Share your Digital ID (${user?.digitalId ?: "RM-..."}) & app invite link",
                    accent = BurnishedGold,
                    testTag = "menu_share_app",
                    onClick = {
                        val inviteText = buildString {
                            append("👑 Join me on RUMIVO — Royal Voice Party & Live Rooms!\n")
                            if (!user?.digitalId.isNullOrBlank()) {
                                append("My Digital ID: ${user?.digitalId}\n")
                            }
                            append("Package: com.aistudio.rumivo.krmvqz")
                        }
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Join RUMIVO Voice Party!")
                            putExtra(Intent.EXTRA_TEXT, inviteText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share RUMIVO Invite"))
                    }
                )
                ProfileMenuRow(
                    icon = Icons.Default.Shield,
                    title = "Safety, Privacy Policy & Account Control",
                    subtitle = "Blocked Users • Alerts • Legal • Delete Account",
                    accent = StudioCyan,
                    testTag = "menu_safety_legal",
                    onClick = onOpenSafetyLegal
                )
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Default.Logout, contentDescription = "Sign Out", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out", color = AlertCrimson)
                }
            }
        }
    }

    // Unlimited Free Display Name Editor
    if (showEditNameDialog) {
        var nameInput by remember { mutableStateOf(user?.displayName.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            containerColor = RoyalNavyBg,
            title = { Text("Change Display Name", color = BurnishedGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "You can change your name and profile picture (DP) anytime — unlimited & free!",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSilverBlue
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(60) },
                        label = { Text("Your Display Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_name_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = nameInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onUpdateDisplayName(trimmed)
                            showEditNameDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_display_name_button")
                ) { Text("Save Name", color = BurnishedGold) }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) { Text("Cancel", color = TextSilverBlue) }
            }
        )
    }

    // Language & Country Picker
    if (showLanguageDialog) {
        var lang by remember { mutableStateOf(user?.accountLanguage ?: "English") }
        var country by remember { mutableStateOf(user?.country ?: "India") }
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = RoyalNavyBg,
            title = { Text("Account Language & Country", color = BurnishedGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Rooms auto-translate all voices & chat to your selected Account Language:", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RumivoCatalogs.languages.forEach { option ->
                            FilterChip(
                                selected = lang == option.name,
                                onClick = { lang = option.name },
                                label = { Text("${option.name} (${option.nativeLabel})", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BurnishedGold, selectedLabelColor = OnGoldDark)
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RumivoCatalogs.countries.forEach { c ->
                            FilterChip(
                                selected = country == c,
                                onClick = { country = c },
                                label = { Text(c, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showLanguageDialog = false
                    onUpdateLanguageAndCountry(lang, country)
                }) { Text("Save", color = BurnishedGold) }
            },
            dismissButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text("Cancel", color = TextSilverBlue) }
            }
        )
    }

    // Owned Frames Equip Dialog
    if (showOwnedFramesDialog) {
        AlertDialog(
            onDismissRequest = { showOwnedFramesDialog = false },
            containerColor = RoyalNavyBg,
            title = { Text("My Avatar & Custom Frames", color = BurnishedGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    (user?.ownedFrames ?: emptyList()).forEach { frameId ->
                        val equipped = user?.activeFrameId == frameId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (equipped) Color(0x33F5C542) else RoyalBlueElevated,
                            border = BorderStroke(1.dp, if (equipped) BurnishedGold else Color.Transparent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onEquipFrame(frameId)
                                    showOwnedFramesDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    RumivoCatalogs.frameDisplayName(frameId, user?.customNameFrameText ?: ""),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextIvory
                                )
                                Text(
                                    if (equipped) "EQUIPPED" else "Equip",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (equipped) LiveEmerald else BurnishedGold
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOwnedFramesDialog = false }) { Text("Done", color = BurnishedGold) }
            }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    RoyalGlassCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.18f),
                modifier = Modifier.size(44.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextIvory)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
            }
        }
    }
}
