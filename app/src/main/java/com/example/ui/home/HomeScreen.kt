package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.RumivoCatalogs
import com.example.data.UserAccount
import com.example.data.VoiceRoom
import com.example.ui.UiState
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.RoyalGlassCard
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeRoomsScreen(
    user: UserAccount?,
    roomsState: UiState<List<VoiceRoom>>,
    onEnterRoom: (VoiceRoom) -> Unit,
    onCreateRoom: (title: String, seatCount: Int, publicRoom: Boolean, pin: String) -> Unit,
    onUpdateLanguageAndCountry: (language: String, country: String) -> Unit = { _, _ -> },
    onOpenRecharge: () -> Unit,
    onOpenDiscover: () -> Unit = {},
    onOpenLeaderboard: () -> Unit = {},
    onOpenBackpack: () -> Unit = {}
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showRegionDialog by remember { mutableStateOf(false) }
    var lockedRoomPrompt by remember { mutableStateOf<VoiceRoom?>(null) }
    var enteredPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    fun attemptJoin(room: VoiceRoom) {
        val isOwnerOrAdmin = user != null && (room.ownerUid == user.userId || user.userId in room.adminUids || user.isFounder())
        if (room.passwordPin.isNotBlank() && !isOwnerOrAdmin) {
            lockedRoomPrompt = room
            enteredPin = ""
            pinError = null
        } else {
            onEnterRoom(room)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_rooms_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with Brand, Language Auto-Transfer Pill, Coins & Create Room button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.rumivo_brand_logo),
                        contentDescription = "RUMIVO App Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, BurnishedGold, RoundedCornerShape(12.dp))
                    )
                    Column {
                        Text(
                            text = "RUMIVO",
                            style = MaterialTheme.typography.displayMedium,
                            color = BurnishedGold
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RoyalBlueElevated,
                            border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .clickable { showRegionDialog = true }
                                .testTag("home_country_language_button")
                        ) {
                            Text(
                                text = "🌐 ${user?.accountLanguage ?: "English"} • ${user?.country ?: "India"} ▾",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0x33F5C542),
                        border = BorderStroke(1.dp, BurnishedGold),
                        modifier = Modifier
                            .clickable(onClick = onOpenRecharge)
                            .testTag("home_coins_pill")
                    ) {
                        Text(
                            text = "🪙 ${RumivoCatalogs.formatCoins(user?.coins ?: 0L)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = LightChampagneGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = BurnishedGold,
                        modifier = Modifier
                            .size(44.dp)
                            .clickable { showCreateDialog = true }
                            .testTag("create_room_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Add, contentDescription = "Create Voice Room", tint = OnGoldDark)
                        }
                    }
                }
            }
        }

        // Quick-Action Strip: Discover / Follow, Royal Rankings, Daily Check-In & Backpack
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RoyalBlueElevated,
                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenDiscover() }
                        .testTag("home_discover_button")
                ) {
                    Text(
                        text = "🔍 Discover",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioCyan,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RoyalBlueElevated,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenLeaderboard() }
                        .testTag("home_rankings_button")
                ) {
                    Text(
                        text = "🏆 Rankings",
                        style = MaterialTheme.typography.labelMedium,
                        color = BurnishedGold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RoyalBlueElevated,
                    border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenBackpack() }
                        .testTag("home_checkin_button")
                ) {
                    Text(
                        text = "🎁 Daily Bag",
                        style = MaterialTheme.typography.labelMedium,
                        color = LiveEmerald,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                    )
                }
            }
        }

        when (roomsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = BurnishedGold)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Unable to load voice rooms", style = MaterialTheme.typography.titleMedium, color = AlertCrimson)
                        Spacer(Modifier.height(4.dp))
                        Text(roomsState.message, style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                    }
                }
            }
            is UiState.Success -> {
                val allRooms = roomsState.data
                val officialBoard = allRooms.firstOrNull { it.officialBoard }
                val regularRooms = allRooms.filterNot { it.officialBoard }

                // Pinned 24/7 Official Board Hero Card
                if (officialBoard != null) {
                    item {
                        PinnedOfficialBoardCard(
                            room = officialBoard,
                            onEnter = { attemptJoin(officialBoard) }
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "VOICE PARTY ROOMS",
                            style = MaterialTheme.typography.titleSmall,
                            color = LightChampagneGold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = "Live only when Host/Admin inside",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSilverBlue
                        )
                    }
                }

                if (regularRooms.isEmpty()) {
                    item {
                        RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "No regular party rooms yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextIvory
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Tap + above to launch your own 10, 15, or 21-seat Royal Voice Room. Your room goes Live automatically when you or an assigned Admin enters.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSilverBlue
                            )
                            Spacer(Modifier.height(10.dp))
                            GoldGradientButton(
                                text = "Create & Open My Voice Room",
                                onClick = { showCreateDialog = true },
                                testTag = "empty_create_room_button"
                            )
                        }
                    }
                } else {
                    items(regularRooms, key = { it.id }) { room ->
                        VoiceRoomListCard(
                            room = room,
                            isOwnerOrAdmin = user != null && (room.ownerUid == user.userId || user.userId in room.adminUids || user.isFounder()),
                            onClick = { attemptJoin(room) }
                        )
                    }
                }
            }
        }
    }

    // Create Room Modal
    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var seatCount by remember { mutableIntStateOf(10) }
        var publicRoom by remember { mutableStateOf(true) }
        var passwordPin by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = RoyalNavyBg,
            title = { Text("Create Voice Party Room", color = BurnishedGold, style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(60) },
                        label = { Text("Room Name") },
                        placeholder = { Text("Royal Sapphire Lounge") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_room_title_input")
                    )
                    Text("Seat Layout (Resizable Anytime)", style = MaterialTheme.typography.labelMedium, color = LightChampagneGold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 21).forEach { count ->
                            FilterChip(
                                selected = seatCount == count,
                                onClick = { seatCount = count },
                                label = { Text("$count Seats") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BurnishedGold,
                                    selectedLabelColor = OnGoldDark
                                )
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (publicRoom) "Public Mode (Visible to All)" else "Unpublic Mode (Hidden)",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextIvory
                            )
                            Text(
                                "Switchable anytime in Room Settings & Super Admin",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSilverBlue
                            )
                        }
                        Switch(checked = publicRoom, onCheckedChange = { publicRoom = it })
                    }
                    OutlinedTextField(
                        value = passwordPin,
                        onValueChange = { passwordPin = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text("Optional Room Password Lock (PIN)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCreateDialog = false
                        onCreateRoom(title, seatCount, publicRoom, passwordPin)
                    },
                    modifier = Modifier.testTag("confirm_create_room_button")
                ) {
                    Text("Launch Room", color = BurnishedGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = TextSilverBlue)
                }
            }
        )
    }

    // Password Lock Entry Prompt
    val locked = lockedRoomPrompt
    if (locked != null) {
        AlertDialog(
            onDismissRequest = { lockedRoomPrompt = null },
            containerColor = RoyalNavyBg,
            title = { Text("Locked Room — Enter PIN", color = BurnishedGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter password PIN for ${locked.title}", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                    OutlinedTextField(
                        value = enteredPin,
                        onValueChange = { enteredPin = it.take(12) },
                        label = { Text("Room Password") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pinError != null) {
                        Text(pinError ?: "", color = AlertCrimson, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (enteredPin == locked.passwordPin) {
                        lockedRoomPrompt = null
                        onEnterRoom(locked)
                    } else {
                        pinError = "Incorrect room password."
                    }
                }) {
                    Text("Unlock & Enter", color = BurnishedGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { lockedRoomPrompt = null }) {
                    Text("Cancel", color = TextSilverBlue)
                }
            }
        )
    }

    // In-App Quick Country & Language Picker Dialog
    if (showRegionDialog) {
        var lang by remember(user?.accountLanguage) { mutableStateOf(user?.accountLanguage ?: "English") }
        var country by remember(user?.country) { mutableStateOf(user?.country ?: "India") }
        AlertDialog(
            onDismissRequest = { showRegionDialog = false },
            containerColor = RoyalNavyBg,
            title = { Text("Choose Country & Language", color = BurnishedGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Country:",
                        style = MaterialTheme.typography.labelMedium,
                        color = LightChampagneGold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RumivoCatalogs.countries.forEach { c ->
                            FilterChip(
                                selected = country == c,
                                onClick = { country = c },
                                label = { Text(c, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BurnishedGold,
                                    selectedLabelColor = OnGoldDark
                                )
                            )
                        }
                    }
                    Text(
                        "Account Language (Auto-Translate):",
                        style = MaterialTheme.typography.labelMedium,
                        color = LightChampagneGold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RumivoCatalogs.languages.forEach { option ->
                            FilterChip(
                                selected = lang == option.name,
                                onClick = { lang = option.name },
                                label = { Text("${option.name} (${option.nativeLabel})", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LiveEmerald,
                                    selectedLabelColor = OnGoldDark
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showRegionDialog = false
                    onUpdateLanguageAndCountry(lang, country)
                }) {
                    Text("Save", color = BurnishedGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRegionDialog = false }) {
                    Text("Cancel", color = TextSilverBlue)
                }
            }
        )
    }
}

@Composable
private fun PinnedOfficialBoardCard(
    room: VoiceRoom,
    onEnter: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(
                width = 2.dp,
                brush = Brush.horizontalGradient(listOf(DeepAntiqueGold, BurnishedGold, LightChampagneGold, BurnishedGold)),
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onEnter)
            .testTag("official_board_card")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_official_board_bg_1796280664290),
            contentDescription = "RUMIVO 24/7 Official Board background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x66070E26), Color(0xCC070E26), Color(0xEE04091A))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = LiveEmerald
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.GraphicEq, contentDescription = null, tint = OnGoldDark, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PINNED • LIVE 24/7", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = OnGoldDark)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xCC122252),
                    border = BorderStroke(1.dp, BurnishedGold)
                ) {
                    Text(
                        text = "Room Lv.${room.roomLevel} • 🎧 ${room.listenerCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LightChampagneGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.rumivo_brand_logo),
                    contentDescription = "RUMIVO Official Board Emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.5.dp, BurnishedGold, RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = BurnishedGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Official Welcome Stage • Lv.100 VIP Seats • Studio AI Audio & Auto-Language Transfer",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextIvory,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceRoomListCard(
    room: VoiceRoom,
    isOwnerOrAdmin: Boolean,
    onClick: () -> Unit
) {
    val isLive = room.isRoomCurrentlyLive()
    RoyalGlassCard(
        goldBorder = isLive,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("room_card_${room.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (room.coverUrl.isNotBlank()) {
                AsyncImage(
                    model = room.coverUrl,
                    contentDescription = "Room DP",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.2.dp, BurnishedGold, RoundedCornerShape(12.dp))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isLive) Color(0x3322E58B) else Color(0x336B81B0),
                        border = BorderStroke(1.dp, if (isLive) LiveEmerald else Color(0xFF5A6D94))
                    ) {
                        Text(
                            text = if (isLive) "● LIVE" else "OFFLINE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLive) LiveEmerald else TextSilverBlue,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RoyalBlueElevated
                    ) {
                        Text(
                            text = "Lv.${room.roomLevel} • ${room.seatCount} Seats",
                            style = MaterialTheme.typography.labelSmall,
                            color = LightChampagneGold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (room.coupleModeEnabled) {
                        Icon(Icons.Default.Favorite, contentDescription = "Couple Mode", tint = ImperialRose, modifier = Modifier.size(14.dp))
                    }
                    if (room.passwordPin.isNotBlank()) {
                        Icon(Icons.Default.Lock, contentDescription = "Password Locked", tint = BurnishedGold, modifier = Modifier.size(14.dp))
                    }
                    if (!room.publicRoom) {
                        Icon(Icons.Default.VisibilityOff, contentDescription = "Unpublic Room", tint = AlertCrimson, modifier = Modifier.size(14.dp))
                    } else {
                        Icon(Icons.Default.Public, contentDescription = "Public Room", tint = StudioCyan, modifier = Modifier.size(14.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Host: ${room.ownerName} (${room.ownerDigitalId}) • Admins: ${room.adminUids.size}/${room.maxAdminSlots()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSilverBlue
                )
                if (!isLive && isOwnerOrAdmin) {
                    Text(
                        text = "Tap to enter as Host/Admin and activate LIVE mode",
                        style = MaterialTheme.typography.labelSmall,
                        color = BurnishedGold
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Headphones, contentDescription = "Listeners", tint = BurnishedGold, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("${room.listenerCount}", style = MaterialTheme.typography.labelLarge, color = TextIvory)
                }
                if (room.rocketPoolCoins > 0) {
                    Text(
                        text = "🚀 ${RumivoCatalogs.formatCoins(room.rocketPoolCoins)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LightChampagneGold
                    )
                }
            }
        }
    }
}
