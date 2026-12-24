package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Agency
import com.example.data.DirectoryProfile
import com.example.data.HostRequest
import com.example.data.PlatformConfig
import com.example.data.PlatformTreasury
import com.example.data.RechargeRequest
import com.example.data.RumivoCatalogs
import com.example.data.SafetyReport
import com.example.data.UserAccount
import com.example.data.VoiceRoom
import com.example.ui.components.CopyActionChip
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.RoyalBackdrop
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.UserPrivilegeBadges
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ImperialRose
import com.example.ui.theme.LightChampagneGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.RoyalBlueBorder
import com.example.ui.theme.RoyalBlueElevated
import com.example.ui.theme.RoyalNavyBg
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextSilverBlue

/**
 * PANEL 1 — Master Super Admin & Custom Frame Generator Panel:
 * Strictly protected by Owner-ID verification (mmintukhan2003@gmail.com) + Master PIN (2026).
 * Includes:
 * - Custom Name Frame Generator
 * - 1-tap VIP 1–12 / GAMER / Lv.100 / Special Frame / Ban-Unban by Digital ID
 * - Live 100% INR Earnings Ledger & 25% Company Rocket Vault Tracker
 * - Public / Unpublic Switch for every room
 * - Owner UPI Merchant & Official 24/7 Board configuration
 * - Agency Approval & Host Request Resolution Queue
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuperAdminPanelScreen(
    isOwnerAdmin: Boolean,
    treasury: PlatformTreasury,
    platformConfig: PlatformConfig,
    rooms: List<VoiceRoom>,
    directory: List<DirectoryProfile>,
    agencies: List<Agency>,
    hostRequests: List<HostRequest>,
    onUpdateUserByDigitalId: (
        digitalId: String,
        vipLevel: Int?,
        gamerTag: Boolean?,
        grantLv100: Boolean?,
        customNameFrameText: String?,
        specialFrameId: String?,
        banned: Boolean?
    ) -> Unit,
    onToggleRoomPublic: (VoiceRoom, Boolean) -> Unit,
    onUpdatePlatformConfig: (upiId: String, merchantName: String, boardTitle: String) -> Unit,
    onApproveAgency: (agencyId: String, approve: Boolean) -> Unit,
    onResolveHostRequest: (requestId: String, approve: Boolean) -> Unit,
    rechargeRequests: List<RechargeRequest> = emptyList(),
    safetyReports: List<SafetyReport> = emptyList(),
    onResolveRechargeRequest: (RechargeRequest, Boolean) -> Unit = { _, _ -> },
    onResolveReport: (String, Boolean) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var pinInput by remember { mutableStateOf("") }
    var pinUnlocked by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }
    var activeTab by remember { mutableIntStateOf(0) }

    // Target User & Custom Frame Generator state
    var targetDigitalId by remember { mutableStateOf(directory.firstOrNull()?.digitalId ?: "") }
    var customFrameNameText by remember { mutableStateOf("") }
    var selectedVipLevel by remember { mutableIntStateOf(12) }
    var adminFormError by remember { mutableStateOf<String?>(null) }

    // Config state
    var upiIdInput by remember(platformConfig.ownerUpiId) { mutableStateOf(platformConfig.ownerUpiId) }
    var merchantInput by remember(platformConfig.ownerMerchantName) { mutableStateOf(platformConfig.ownerMerchantName) }
    var boardTitleInput by remember(platformConfig.officialBoardTitle) { mutableStateOf(platformConfig.officialBoardTitle) }
    var configFormError by remember { mutableStateOf<String?>(null) }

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
                    .testTag("super_admin_panel_screen")
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("super_admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BurnishedGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Master Super Admin Panel",
                            style = MaterialTheme.typography.headlineMedium,
                            color = BurnishedGold
                        )
                        Text(
                            text = "Owner Vault • Custom Frame Generator • Platform Controls",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSilverBlue
                        )
                    }
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(28.dp))
                }

                // Security Gate: Owner Account + Master PIN
                if (!isOwnerAdmin) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(48.dp))
                                Text("OWNER-ID PROTECTION ACTIVE", style = MaterialTheme.typography.titleLarge, color = AlertCrimson)
                                Text(
                                    text = "Panel 1 (Master Super Admin & Treasury Vault) is strictly locked by Firestore Security Rules and Owner-ID verification to the official RUMIVO Owner account.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSilverBlue
                                )
                                OutlinedButton(onClick = onBack, border = BorderStroke(1.dp, BurnishedGold)) {
                                    Text("Return to Profile", color = BurnishedGold)
                                }
                            }
                        }
                    }
                    return@Column
                }

                if (!pinUnlocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(44.dp))
                                Text("Owner Security PIN Gate", style = MaterialTheme.typography.titleLarge, color = BurnishedGold)
                                Text(
                                    text = "Verified Owner Account authenticated. Enter Master Security PIN to unlock Treasury, Custom Frame Generator, and Room Controls (Default Owner PIN: 2026).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSilverBlue
                                )
                                OutlinedTextField(
                                    value = pinInput,
                                    onValueChange = {
                                        pinInput = it.filter { ch -> ch.isDigit() }.take(6)
                                        pinError = null
                                    },
                                    label = { Text("Master PIN") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("super_admin_pin_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BurnishedGold,
                                        unfocusedBorderColor = RoyalBlueBorder,
                                        focusedTextColor = TextIvory,
                                        unfocusedTextColor = TextIvory
                                    )
                                )
                                if (pinError != null) {
                                    Text(pinError ?: "", style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
                                }
                                GoldGradientButton(
                                    text = "Unlock Master Super Admin Vault",
                                    onClick = {
                                        if (pinInput == "2026") {
                                            pinUnlocked = true
                                        } else {
                                            pinError = "Invalid PIN. Owner default PIN is 2026."
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "super_admin_unlock_button"
                                )
                            }
                        }
                    }
                    return@Column
                }

                // Unlocked Super Admin Tabs
                val tabs = listOf("Vault", "Frames", "Rooms", "Agency", "Mod/UTR")
                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = RoyalNavyBg,
                    contentColor = BurnishedGold,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                            color = BurnishedGold
                        )
                    }
                ) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            text = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (activeTab == idx) BurnishedGold else TextSilverBlue
                                )
                            }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (activeTab) {
                        // TAB 0: 100% INR Earnings Ledger, 25% Rocket Vault & Owner UPI/Board Config
                        0 -> {
                            item {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    RoyalGlassCard(goldBorder = true, modifier = Modifier.weight(1f)) {
                                        Text("100% OWNER INR", style = MaterialTheme.typography.labelSmall, color = TextSilverBlue)
                                        Text(
                                            text = "₹${treasury.totalInrRevenue}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = LiveEmerald
                                        )
                                        Text(
                                            text = "${treasury.totalRechargesCount} Direct UPI Orders",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LightChampagneGold
                                        )
                                    }
                                    RoyalGlassCard(goldBorder = true, modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.RocketLaunch, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("25% ROCKET VAULT", style = MaterialTheme.typography.labelSmall, color = TextSilverBlue)
                                        }
                                        Text(
                                            text = "${RumivoCatalogs.formatCoins(treasury.companyRocketVaultCoins)}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = BurnishedGold
                                        )
                                        Text("Company Treasury Coins", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                                    }
                                }
                            }

                            item {
                                RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("Owner UPI Merchant & 24/7 Official Board", style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                                    Spacer(Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = upiIdInput,
                                        onValueChange = {
                                            upiIdInput = it.take(80)
                                            configFormError = null
                                        },
                                        label = { Text("Owner UPI ID (e.g. name@okaxis / @ybl)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = merchantInput,
                                        onValueChange = {
                                            merchantInput = it.take(80)
                                            configFormError = null
                                        },
                                        label = { Text("Merchant / Bank Account Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = boardTitleInput,
                                        onValueChange = {
                                            boardTitleInput = it.take(60)
                                            configFormError = null
                                        },
                                        label = { Text("24/7 Official Board Title") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (configFormError != null) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = configFormError ?: "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AlertCrimson
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    GoldGradientButton(
                                        text = "Save Official Platform Settings",
                                        onClick = {
                                            val cleanUpi = upiIdInput.trim()
                                            val cleanMerchant = merchantInput.trim()
                                            val cleanTitle = boardTitleInput.trim()
                                            when {
                                                !cleanUpi.contains("@") || cleanUpi.contains(" ") || cleanUpi.length < 5 -> {
                                                    configFormError = "Enter a valid UPI ID (e.g. yourname@okicici or 9876543210@ybl)."
                                                }
                                                cleanMerchant.isBlank() -> {
                                                    configFormError = "Enter your Merchant or Bank Account Display Name."
                                                }
                                                cleanTitle.isBlank() -> {
                                                    configFormError = "Enter the 24/7 Official Board title."
                                                }
                                                else -> {
                                                    configFormError = null
                                                    onUpdatePlatformConfig(cleanUpi, cleanMerchant, cleanTitle)
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "save_platform_config_button"
                                    )
                                }
                            }
                        }

                        // TAB 1: Custom Name Frame Generator & 1-Tap VIP / GAMER / Lv.100 / Ban Controls
                        1 -> {
                            item {
                                RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                                    Text("Target User by Digital ID", style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = targetDigitalId,
                                        onValueChange = { targetDigitalId = it.trim().uppercase().take(20) },
                                        label = { Text("User Digital ID (e.g. RM-102938)") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_target_digital_id_input")
                                    )
                                    if (directory.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text("Quick-Pick Registered Members:", style = MaterialTheme.typography.labelSmall, color = TextSilverBlue)
                                        Spacer(Modifier.height(4.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            directory.take(8).forEach { member ->
                                                FilterChip(
                                                    selected = targetDigitalId == member.digitalId,
                                                    onClick = { targetDigitalId = member.digitalId },
                                                    label = { Text("${member.displayName} (${member.digitalId})", fontSize = 11.sp) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = BurnishedGold,
                                                        selectedLabelColor = OnGoldDark,
                                                        containerColor = RoyalBlueElevated,
                                                        labelColor = TextIvory
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Custom Name Frame Generator
                            item {
                                RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("Custom Name Frame Generator", style = MaterialTheme.typography.titleMedium, color = LightChampagneGold)
                                    Text(
                                        "Generate and instantly equip a bespoke glowing Royal Gold Name Frame displaying the user's custom name.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSilverBlue
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = customFrameNameText,
                                        onValueChange = {
                                            customFrameNameText = it.take(30)
                                            adminFormError = null
                                        },
                                        label = { Text("Custom Name Text (e.g. KING ARYAN)") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("custom_frame_name_input")
                                    )
                                    if (adminFormError != null) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(adminFormError ?: "", style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    GoldGradientButton(
                                        text = "Generate & Assign Custom Name Frame",
                                        onClick = {
                                            when {
                                                targetDigitalId.isBlank() -> adminFormError = "Select or enter a target User Digital ID above first."
                                                customFrameNameText.isBlank() -> adminFormError = "Enter custom name text for the frame."
                                                else -> {
                                                    adminFormError = null
                                                    onUpdateUserByDigitalId(
                                                        targetDigitalId, null, null, null,
                                                        customFrameNameText.trim(), "custom_name", null
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "assign_custom_frame_button"
                                    )
                                }
                            }

                            // 1-Tap VIP 1-12, GAMER, Lv.100, Special Frames & Ban/Unban
                            item {
                                RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("1-Tap Privileges & Moderation", style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                                    Spacer(Modifier.height(8.dp))
                                    Text("Select VIP Tier (0 = Revoke, VIP 1 = Strict 7-Day Cap, VIP 12 = Animated GIF DP):", style = MaterialTheme.typography.labelSmall, color = TextSilverBlue)
                                    Spacer(Modifier.height(6.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        (0..12).forEach { lvl ->
                                            FilterChip(
                                                selected = selectedVipLevel == lvl,
                                                onClick = { selectedVipLevel = lvl },
                                                label = { Text(if (lvl == 0) "Revoke VIP" else "VIP $lvl", fontSize = 11.sp) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = BurnishedGold,
                                                    selectedLabelColor = OnGoldDark,
                                                    containerColor = RoyalBlueElevated,
                                                    labelColor = TextIvory
                                                )
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    GoldGradientButton(
                                        text = if (selectedVipLevel == 0) "Revoke VIP on ${targetDigitalId.ifBlank { "ID" }}" else "Assign VIP $selectedVipLevel to ${targetDigitalId.ifBlank { "ID" }}",
                                        onClick = {
                                            if (targetDigitalId.isBlank()) {
                                                adminFormError = "Select or enter a target User Digital ID above first."
                                            } else {
                                                adminFormError = null
                                                onUpdateUserByDigitalId(targetDigitalId, selectedVipLevel, null, null, null, null, null)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "assign_vip_button"
                                    )

                                    Spacer(Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                if (targetDigitalId.isNotBlank()) {
                                                    onUpdateUserByDigitalId(targetDigitalId, null, true, null, null, null, null)
                                                }
                                            },
                                            border = BorderStroke(1.dp, LiveEmerald),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Grant GAMER", color = LiveEmerald, fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                if (targetDigitalId.isNotBlank()) {
                                                    onUpdateUserByDigitalId(targetDigitalId, null, false, null, null, null, null)
                                                }
                                            },
                                            border = BorderStroke(1.dp, TextSilverBlue),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Revoke GAMER", color = TextSilverBlue, fontSize = 12.sp)
                                        }
                                    }

                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = {
                                                if (targetDigitalId.isNotBlank()) {
                                                    onUpdateUserByDigitalId(targetDigitalId, null, null, true, null, "frame_lv100", null)
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = ImperialRose),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Grant Lv.100", color = TextIvory, fontSize = 12.sp)
                                        }
                                        Button(
                                            onClick = {
                                                if (targetDigitalId.isNotBlank()) {
                                                    onUpdateUserByDigitalId(targetDigitalId, null, null, null, null, "frame_golden_rocket", null)
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B468B)),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Rocket Frame", color = BurnishedGold, fontSize = 12.sp)
                                        }
                                    }

                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                if (targetDigitalId.isNotBlank()) {
                                                    onUpdateUserByDigitalId(targetDigitalId, null, null, null, null, null, true)
                                                }
                                            },
                                            border = BorderStroke(1.dp, AlertCrimson),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Ban Account", color = AlertCrimson, fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                if (targetDigitalId.isNotBlank()) {
                                                    onUpdateUserByDigitalId(targetDigitalId, null, null, null, null, null, false)
                                                }
                                            },
                                            border = BorderStroke(1.dp, LiveEmerald),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Unban Account", color = LiveEmerald, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }

                        // TAB 2: All Rooms Public / Unpublic Visibility Controls
                        2 -> {
                            item {
                                Text(
                                    text = "PUBLIC / UNPUBLIC ROOM SWITCH (Unpublic hides rooms from regular users)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LightChampagneGold
                                )
                            }
                            items(rooms, key = { it.id }) { room ->
                                RoyalGlassCard(goldBorder = room.officialBoard, modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = room.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (room.officialBoard) BurnishedGold else TextIvory,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Lv.${room.roomLevel} • ${room.seatCount} Seats • Admins: ${room.adminUids.size}/${room.maxAdminSlots()} • ${if (room.isRoomCurrentlyLive()) "LIVE" else "OFFLINE"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSilverBlue
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = if (room.publicRoom) Icons.Default.Public else Icons.Default.VisibilityOff,
                                                    contentDescription = null,
                                                    tint = if (room.publicRoom) LiveEmerald else AlertCrimson,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (room.publicRoom) "PUBLIC MODE" else "UNPUBLIC (HIDDEN)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (room.publicRoom) LiveEmerald else AlertCrimson
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = room.publicRoom,
                                            onCheckedChange = { makePublic -> onToggleRoomPublic(room, makePublic) },
                                            modifier = Modifier.testTag("admin_public_switch_${room.id}")
                                        )
                                    }
                                }
                            }
                        }

                        // TAB 3: Agencies & Host Requests Approval Queue
                        3 -> {
                            item {
                                Text("AGENCY APPROVALS", style = MaterialTheme.typography.labelMedium, color = BurnishedGold)
                            }
                            if (agencies.isEmpty()) {
                                item {
                                    RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text("No agencies registered yet.", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                                    }
                                }
                            } else {
                                items(agencies, key = { it.id }) { agency ->
                                    RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(agency.agencyName, style = MaterialTheme.typography.titleMedium, color = TextIvory)
                                                Text(
                                                    text = "Owner: ${agency.ownerName} • Hosts: ${agency.hostRecords.size}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSilverBlue
                                                )
                                                Text(
                                                    text = if (agency.approved) "STATUS: APPROVED" else "STATUS: PENDING APPROVAL",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (agency.approved) LiveEmerald else BurnishedGold
                                                )
                                            }
                                            Button(
                                                onClick = { onApproveAgency(agency.id, !agency.approved) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (agency.approved) AlertCrimson else LiveEmerald
                                                )
                                            ) {
                                                Text(
                                                    text = if (agency.approved) "Suspend" else "Approve",
                                                    color = OnGoldDark,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Spacer(Modifier.height(6.dp))
                                Text("HOST REQUESTS (CUSTOM FRAMES & PROMOTIONS)", style = MaterialTheme.typography.labelMedium, color = LightChampagneGold)
                            }
                            if (hostRequests.isEmpty()) {
                                item {
                                    RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text("No host requests pending.", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                                    }
                                }
                            } else {
                                items(hostRequests, key = { it.id }) { req ->
                                    RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = "${req.requestType} — ${req.hostName} (${req.hostDigitalId})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = BurnishedGold
                                        )
                                        Text(req.details, style = MaterialTheme.typography.bodySmall, color = TextIvory)
                                        Text(
                                            text = "Status: ${req.status}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when (req.status) {
                                                "APPROVED" -> LiveEmerald
                                                "REJECTED" -> AlertCrimson
                                                else -> LightChampagneGold
                                            }
                                        )
                                        if (req.status == "PENDING") {
                                            Spacer(Modifier.height(8.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { onResolveHostRequest(req.id, true) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text("Approve", color = OnGoldDark)
                                                }
                                                OutlinedButton(
                                                    onClick = { onResolveHostRequest(req.id, false) },
                                                    border = BorderStroke(1.dp, AlertCrimson),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text("Reject", color = AlertCrimson)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        // TAB 4: Safety Moderation Reports & Manual UPI UTR Recharge Verification
                        4 -> {
                            item {
                                Text("UPI UTR RECHARGE VERIFICATION", style = MaterialTheme.typography.labelMedium, color = BurnishedGold)
                            }
                            if (rechargeRequests.isEmpty()) {
                                item {
                                    RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text("No UPI UTR requests submitted yet.", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                                    }
                                }
                            } else {
                                items(rechargeRequests, key = { it.id }) { req ->
                                    RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text("${req.userName} (${req.digitalId}) • ₹${req.inrAmount} → ${req.packageLabel}", style = MaterialTheme.typography.titleSmall, color = BurnishedGold)
                                        Text("UTR: ${req.utrNumber} • Status: ${req.status}", style = MaterialTheme.typography.bodySmall, color = TextIvory)
                                        if (req.status == "PENDING") {
                                            Spacer(Modifier.height(8.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { onResolveRechargeRequest(req, true) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald),
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Text("Approve & Credit", color = OnGoldDark, fontSize = 12.sp)
                                                }
                                                OutlinedButton(
                                                    onClick = { onResolveRechargeRequest(req, false) },
                                                    border = BorderStroke(1.dp, AlertCrimson),
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Text("Reject", color = AlertCrimson, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Spacer(Modifier.height(8.dp))
                                Text("SAFETY REPORTS QUEUE", style = MaterialTheme.typography.labelMedium, color = AlertCrimson)
                            }
                            if (safetyReports.isEmpty()) {
                                item {
                                    RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text("No user safety reports pending.", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                                    }
                                }
                            } else {
                                items(safetyReports, key = { it.id }) { rep ->
                                    RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text("${rep.targetType}: ${rep.targetName}", style = MaterialTheme.typography.titleSmall, color = AlertCrimson)
                                        Text("Reason: ${rep.reason} • By ${rep.reporterName}", style = MaterialTheme.typography.labelSmall, color = LightChampagneGold)
                                        if (rep.details.isNotBlank()) {
                                            Text(rep.details, style = MaterialTheme.typography.bodySmall, color = TextIvory)
                                        }
                                        Text("Status: ${rep.status}", style = MaterialTheme.typography.labelSmall, color = TextSilverBlue)
                                        if (rep.status == "PENDING") {
                                            Spacer(Modifier.height(8.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { onResolveReport(rep.id, true) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald),
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Text("Resolve", color = OnGoldDark)
                                                }
                                                OutlinedButton(
                                                    onClick = { onResolveReport(rep.id, false) },
                                                    border = BorderStroke(1.dp, TextSilverBlue),
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Text("Dismiss", color = TextSilverBlue)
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
        }
    }
}

/**
 * PANEL 2 — In-App Host & Agency Management Panel:
 * - Agency Owner Dashboard: Create agency, view linked hosts, approve new Hosts by Digital ID,
 *   monitor active hours, duty shifts, and gift coin targets.
 * - Host Center Dashboard: Track daily/monthly gift earnings, Room Level progress, and send
 *   direct requests for custom frames or room promotions to the Master Super Admin.
 */
@Composable
fun HostAgencyPanelScreen(
    user: UserAccount?,
    rooms: List<VoiceRoom>,
    agencies: List<Agency>,
    hostRequests: List<HostRequest>,
    onCreateAgency: (name: String) -> Unit,
    onApproveHostIntoAgency: (agency: Agency, digitalId: String, shift: String, targetCoins: Long) -> Unit,
    onSubmitHostRequest: (requestType: String, details: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var activeTab by remember { mutableIntStateOf(0) }
    var agencyNameInput by remember { mutableStateOf("") }
    var hostDigitalIdInput by remember { mutableStateOf("") }
    var hostShiftInput by remember { mutableStateOf("Prime 8PM-11PM") }
    var hostTargetInput by remember { mutableStateOf("10000000") }

    var requestType by remember { mutableStateOf("CUSTOM_FRAME") }
    var requestDetails by remember { mutableStateOf("") }
    var agencyFormError by remember { mutableStateOf<String?>(null) }
    var hostRequestError by remember { mutableStateOf<String?>(null) }

    val myAgency = remember(agencies, user) {
        agencies.firstOrNull { it.ownerUid == user?.userId }
    }
    val myRooms = remember(rooms, user) {
        rooms.filter { it.ownerUid == user?.userId }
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
                    .testTag("host_agency_panel_screen")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("agency_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BurnishedGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Host & Agency Management", style = MaterialTheme.typography.headlineMedium, color = BurnishedGold)
                        Text("Agency Owner Dashboard & Host Center", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                    }
                    Icon(Icons.Default.BusinessCenter, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(26.dp))
                }

                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = RoyalNavyBg,
                    contentColor = BurnishedGold,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                            color = BurnishedGold
                        )
                    }
                ) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("Agency Owner Dashboard", color = if (activeTab == 0) BurnishedGold else TextSilverBlue) }
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("Host Center", color = if (activeTab == 1) BurnishedGold else TextSilverBlue) }
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (activeTab == 0) {
                        // AGENCY OWNER DASHBOARD
                        if (myAgency == null) {
                            item {
                                RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                                    Text("Register Your RUMIVO Agency", style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                                    Text(
                                        "Create an official Agency to recruit Hosts by Digital ID, assign duty shifts, and track gift coin targets.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSilverBlue
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = agencyNameInput,
                                        onValueChange = {
                                            agencyNameInput = it.take(40)
                                            agencyFormError = null
                                        },
                                        label = { Text("Agency Name (e.g. Royal Crown Talent)") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("create_agency_name_input")
                                    )
                                    if (agencyFormError != null) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(agencyFormError ?: "", style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    GoldGradientButton(
                                        text = "Submit Agency for Super Admin Approval",
                                        onClick = {
                                            if (agencyNameInput.isBlank()) {
                                                agencyFormError = "Please enter an Agency Name before submitting."
                                            } else {
                                                agencyFormError = null
                                                onCreateAgency(agencyNameInput.trim())
                                                agencyNameInput = ""
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "submit_agency_button"
                                    )
                                }
                            }
                        } else {
                            item {
                                RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(myAgency.agencyName, style = MaterialTheme.typography.titleLarge, color = BurnishedGold)
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    "ID: ${myAgency.id.take(10)} • Hosts: ${myAgency.hostRecords.size}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSilverBlue
                                                )
                                                CopyActionChip(
                                                    textToCopy = myAgency.id,
                                                    label = "Copy ID",
                                                    copiedMessage = "Agency ID copied",
                                                    testTag = "copy_agency_id_button"
                                                )
                                            }
                                        }
                                        Surface(
                                            color = if (myAgency.approved) Color(0x2222E58B) else Color(0x33F5C542),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, if (myAgency.approved) LiveEmerald else BurnishedGold)
                                        ) {
                                            Text(
                                                text = if (myAgency.approved) "APPROVED" else "PENDING",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (myAgency.approved) LiveEmerald else BurnishedGold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("Approve New Host by Digital ID", style = MaterialTheme.typography.titleMedium, color = LightChampagneGold)
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = hostDigitalIdInput,
                                        onValueChange = {
                                            hostDigitalIdInput = it.trim().uppercase().take(20)
                                            agencyFormError = null
                                        },
                                        label = { Text("Host Digital ID (e.g. RM-123456)") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("agency_host_id_input")
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = hostShiftInput,
                                        onValueChange = { hostShiftInput = it.take(40) },
                                        label = { Text("Duty Shift (e.g. Evening 8PM-11PM)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = hostTargetInput,
                                        onValueChange = { hostTargetInput = it.filter { ch -> ch.isDigit() }.take(12) },
                                        label = { Text("Gift Coin Target (e.g. 10000000)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (agencyFormError != null) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(agencyFormError ?: "", style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    GoldGradientButton(
                                        text = "Approve & Link Host",
                                        onClick = {
                                            if (hostDigitalIdInput.isBlank()) {
                                                agencyFormError = "Please enter the Host's Digital ID (e.g. RM-123456)."
                                            } else {
                                                agencyFormError = null
                                                val target = hostTargetInput.toLongOrNull() ?: 10_000_000L
                                                onApproveHostIntoAgency(myAgency, hostDigitalIdInput, hostShiftInput.ifBlank { "Prime 8PM-11PM" }, target)
                                                hostDigitalIdInput = ""
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "approve_host_button"
                                    )
                                }
                            }

                            item {
                                Text("LINKED AGENCY HOSTS & SHIFT TARGETS", style = MaterialTheme.typography.labelMedium, color = BurnishedGold)
                            }
                            if (myAgency.hostRecords.isEmpty()) {
                                item {
                                    RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text("No hosts linked yet. Enter a user's Digital ID above to onboard them.", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                                    }
                                }
                            } else {
                                items(myAgency.hostRecords, key = { it.hostUid }) { record ->
                                    val progress = if (record.giftCoinTarget > 0L) {
                                        (record.giftCoinsAchieved.toFloat() / record.giftCoinTarget.toFloat()).coerceIn(0f, 1f)
                                    } else 0f
                                    RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("${record.hostName} (${record.hostDigitalId})", style = MaterialTheme.typography.titleSmall, color = TextIvory)
                                            Text("${record.activeHours}h Active", style = MaterialTheme.typography.labelMedium, color = LiveEmerald)
                                        }
                                        Text("Shift: ${record.dutyShift}", style = MaterialTheme.typography.bodySmall, color = StudioCyan)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Gift Target: ${RumivoCatalogs.formatCoins(record.giftCoinsAchieved)} / ${RumivoCatalogs.formatCoins(record.giftCoinTarget)} Coins",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LightChampagneGold
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = BurnishedGold,
                                            trackColor = RoyalBlueElevated
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // HOST CENTER DASHBOARD
                        item {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                RoyalGlassCard(goldBorder = true, modifier = Modifier.weight(1f)) {
                                    Text("DAILY GIFT EARNINGS", style = MaterialTheme.typography.labelSmall, color = TextSilverBlue)
                                    Text(
                                        text = RumivoCatalogs.formatCoins(user?.dailyGiftEarnings ?: 0L),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = BurnishedGold
                                    )
                                    Text("Coins Today", style = MaterialTheme.typography.labelSmall, color = LightChampagneGold)
                                }
                                RoyalGlassCard(goldBorder = true, modifier = Modifier.weight(1f)) {
                                    Text("MONTHLY EARNINGS", style = MaterialTheme.typography.labelSmall, color = TextSilverBlue)
                                    Text(
                                        text = RumivoCatalogs.formatCoins(user?.monthlyGiftEarnings ?: 0L),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = LiveEmerald
                                    )
                                    Text("Active Hours: ${user?.activeShiftHours ?: 0}h", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                                }
                            }
                        }

                        // Room Level Progress
                        item {
                            RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Your Room Level Progress", style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                                Spacer(Modifier.height(6.dp))
                                if (myRooms.isEmpty()) {
                                    Text(
                                        "Create a Voice Room from the Home tab to level it up and unlock grander Royal Blue & Gold Room Frames (Lv.120+ unlocks 10 Admin slots).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSilverBlue
                                    )
                                } else {
                                    myRooms.forEach { room ->
                                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(room.title, style = MaterialTheme.typography.titleSmall, color = TextIvory)
                                                Text("Lv.${room.roomLevel} • Admins ${room.adminUids.size}/${room.maxAdminSlots()}", style = MaterialTheme.typography.labelSmall, color = BurnishedGold)
                                            }
                                            Text(room.roomFrameTierTitle(), style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                                            Spacer(Modifier.height(4.dp))
                                            LinearProgressIndicator(
                                                progress = { (room.roomLevel.toFloat() / 120f).coerceIn(0.05f, 1f) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp)),
                                                color = BurnishedGold,
                                                trackColor = RoyalBlueElevated
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Direct Request to Master Super Admin
                        item {
                            RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                                Text("Send Request to Master Super Admin", style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                                Text(
                                    "Request a Custom Name Frame or Featured Room Promotion directly from RUMIVO Official.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSilverBlue
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("CUSTOM_FRAME" to "Custom Frame", "ROOM_PROMOTION" to "Room Promo").forEach { (type, label) ->
                                        FilterChip(
                                            selected = requestType == type,
                                            onClick = { requestType = type },
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = BurnishedGold,
                                                selectedLabelColor = OnGoldDark,
                                                containerColor = RoyalBlueElevated,
                                                labelColor = TextIvory
                                            )
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = requestDetails,
                                    onValueChange = {
                                        requestDetails = it.take(300)
                                        hostRequestError = null
                                    },
                                    label = { Text("Request Details (Frame Name / Room ID & Time)") },
                                    minLines = 2,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("host_request_details_input")
                                )
                                if (hostRequestError != null) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(hostRequestError ?: "", style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
                                }
                                Spacer(Modifier.height(10.dp))
                                GoldGradientButton(
                                    text = "Send Directly to Super Admin",
                                    onClick = {
                                        if (requestDetails.isBlank()) {
                                            hostRequestError = "Please describe your Custom Frame or Room Promotion request."
                                        } else {
                                            hostRequestError = null
                                            onSubmitHostRequest(requestType, requestDetails.trim())
                                            requestDetails = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "submit_host_request_button"
                                )
                            }
                        }

                        if (hostRequests.isNotEmpty()) {
                            item {
                                Text("YOUR SUBMITTED REQUESTS", style = MaterialTheme.typography.labelMedium, color = LightChampagneGold)
                            }
                            items(hostRequests, key = { it.id }) { req ->
                                RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(req.requestType, style = MaterialTheme.typography.labelLarge, color = BurnishedGold)
                                        Text(
                                            text = req.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when (req.status) {
                                                "APPROVED" -> LiveEmerald
                                                "REJECTED" -> AlertCrimson
                                                else -> LightChampagneGold
                                            }
                                        )
                                    }
                                    Text(req.details, style = MaterialTheme.typography.bodySmall, color = TextIvory)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
