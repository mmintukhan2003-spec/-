package com.example.ui.social

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DirectoryProfile
import com.example.data.FollowRecord
import com.example.data.RumivoCatalogs
import com.example.data.UserAccount
import com.example.data.VoiceRoom
import com.example.ui.components.RoyalBackdrop
import com.example.ui.components.RoyalFramedAvatar
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.UserPrivilegeBadges
import com.example.ui.room.ReportContentDialog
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
fun DiscoverSearchScreen(
    user: UserAccount?,
    directory: List<DirectoryProfile>,
    rooms: List<VoiceRoom>,
    following: List<FollowRecord>,
    blockedUids: Set<String>,
    onToggleFollow: (DirectoryProfile) -> Unit,
    onBlockUser: (String, String) -> Unit,
    onReportUser: (String, String, String, String) -> Unit,
    onEnterRoom: (VoiceRoom) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var query by remember { mutableStateOf("") }
    var activeTab by remember { mutableIntStateOf(0) }
    var reportTarget by remember { mutableStateOf<DirectoryProfile?>(null) }

    val followingUids = remember(following) { following.map { it.targetUid }.toSet() }
    val cleanQuery = query.trim().lowercase()

    val filteredUsers = remember(directory, cleanQuery, blockedUids, user) {
        directory
            .filter { it.userId != user?.userId && it.userId !in blockedUids }
            .filter {
                cleanQuery.isBlank() ||
                    it.displayName.lowercase().contains(cleanQuery) ||
                    it.digitalId.lowercase().contains(cleanQuery) ||
                    it.country.lowercase().contains(cleanQuery)
            }
    }

    val filteredRooms = remember(rooms, cleanQuery) {
        rooms.filter {
            cleanQuery.isBlank() ||
                it.title.lowercase().contains(cleanQuery) ||
                it.ownerName.lowercase().contains(cleanQuery) ||
                it.ownerDigitalId.lowercase().contains(cleanQuery)
        }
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
                    .testTag("discover_search_screen")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("discover_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BurnishedGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Discover & Follow", style = MaterialTheme.typography.headlineMedium, color = BurnishedGold)
                        Text("Search by Name, Digital ID, Country or Room", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(50) },
                    placeholder = { Text("Search name, RM-ID, country, or room...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = BurnishedGold) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("discover_search_input")
                )

                Spacer(Modifier.height(10.dp))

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
                        text = { Text("Members (${filteredUsers.size})", color = if (activeTab == 0) BurnishedGold else TextSilverBlue) }
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("Rooms (${filteredRooms.size})", color = if (activeTab == 1) BurnishedGold else TextSilverBlue) }
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activeTab == 0) {
                        if (filteredUsers.isEmpty()) {
                            item {
                                RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("No matching members found.", style = MaterialTheme.typography.bodyMedium, color = TextSilverBlue)
                                }
                            }
                        } else {
                            items(filteredUsers, key = { it.userId }) { profile ->
                                val isFollowing = profile.userId in followingUids
                                RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        RoyalFramedAvatar(
                                            displayName = profile.displayName,
                                            avatarUrl = profile.avatarUrl,
                                            animatedGifUrl = profile.animatedGifAvatarUrl,
                                            frameId = profile.activeFrameId,
                                            customNameFrameText = profile.customNameFrameText,
                                            vipLevel = profile.vipLevel,
                                            size = 48.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                profile.displayName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (profile.isFounder()) BurnishedGold else TextIvory,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text("ID: ${profile.digitalId} • ${profile.country}", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                                            UserPrivilegeBadges(profile.vipLevel, profile.accountLevel, profile.gamerTag, isFounder = profile.isFounder())
                                        }
                                        Button(
                                            onClick = { onToggleFollow(profile) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isFollowing) RoyalBlueElevated else BurnishedGold,
                                                contentColor = if (isFollowing) TextIvory else OnGoldDark
                                            ),
                                            modifier = Modifier.height(48.dp).testTag("follow_btn_${profile.userId}")
                                        ) {
                                            Icon(
                                                imageVector = if (isFollowing) Icons.Default.PersonRemove else Icons.Default.PersonAdd,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isFollowing) "Following" else "Follow", fontSize = 12.sp)
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { reportTarget = profile },
                                            border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.6f)),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Default.Flag, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Report", color = AlertCrimson, fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { onBlockUser(profile.userId, profile.displayName) },
                                            border = BorderStroke(1.dp, TextSilverBlue.copy(alpha = 0.5f)),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Default.Block, contentDescription = null, tint = TextSilverBlue, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Block", color = TextSilverBlue, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        if (filteredRooms.isEmpty()) {
                            item {
                                RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("No matching voice rooms found.", style = MaterialTheme.typography.bodyMedium, color = TextSilverBlue)
                                }
                            }
                        } else {
                            items(filteredRooms, key = { it.id }) { room ->
                                RoyalGlassCard(
                                    onClick = { onEnterRoom(room) },
                                    goldBorder = room.officialBoard,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(room.title, style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                                            Text("Host: ${room.ownerName} • Lv.${room.roomLevel} • ${room.seatCount} seats", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (room.isRoomCurrentlyLive()) Color(0x3322E58B) else RoyalBlueElevated
                                        ) {
                                            Text(
                                                text = if (room.isRoomCurrentlyLive()) "LIVE • 🎧 ${room.listenerCount}" else "Join",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (room.isRoomCurrentlyLive()) LiveEmerald else TextIvory,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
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

    val toReport = reportTarget
    if (toReport != null) {
        ReportContentDialog(
            targetType = "USER",
            targetName = "${toReport.displayName} (${toReport.digitalId})",
            onDismiss = { reportTarget = null },
            onSubmitReport = { reason, details ->
                onReportUser(toReport.userId, toReport.displayName, reason, details)
            }
        )
    }
}

@Composable
fun LeaderboardScreen(
    directory: List<DirectoryProfile>,
    rooms: List<VoiceRoom>,
    onEnterRoom: (VoiceRoom) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Top Gifters", "Top Hosts", "Top Rooms", "Top Couples")

    val topGifters = remember(directory) {
        directory.sortedWith(compareByDescending<DirectoryProfile> { it.giftCoinsSent }.thenByDescending { it.vipLevel }.thenByDescending { it.accountLevel }).take(25)
    }
    val topHosts = remember(directory) {
        directory.sortedWith(compareByDescending<DirectoryProfile> { it.monthlyGiftEarnings }.thenByDescending { it.dailyGiftEarnings }.thenByDescending { it.accountLevel }).take(25)
    }
    val topRooms = remember(rooms) {
        rooms.sortedWith(compareByDescending<VoiceRoom> { it.roomExp }.thenByDescending { it.roomLevel }).take(25)
    }
    val topCouples = remember(directory) {
        directory.filter { it.cpPartnerUid.isNotBlank() }.sortedByDescending { it.cpLevel }.take(25)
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
                    .testTag("leaderboard_screen")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("leaderboard_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BurnishedGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Royal Rankings", style = MaterialTheme.typography.headlineMedium, color = BurnishedGold)
                        Text("Live Hall of Fame • Gifters, Hosts, Rooms & CP", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                    }
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(28.dp))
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
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            text = { Text(title, fontSize = 11.sp, color = if (activeTab == idx) BurnishedGold else TextSilverBlue) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (activeTab) {
                        0 -> itemsIndexed(topGifters, key = { _, p -> p.userId }) { idx, p ->
                            RankRow(
                                rank = idx + 1,
                                title = if (p.isFounder()) "👑 ${p.displayName} • OWNER" else p.displayName,
                                subtitle = "VIP ${p.vipLevel} • Lv.${p.accountLevel} • ${p.country}",
                                metric = "🪙 ${RumivoCatalogs.formatCoins(p.giftCoinsSent)}",
                                metricColor = BurnishedGold
                            )
                        }
                        1 -> itemsIndexed(topHosts, key = { _, p -> p.userId }) { idx, p ->
                            RankRow(
                                rank = idx + 1,
                                title = if (p.isFounder()) "👑 ${p.displayName} • OWNER" else p.displayName,
                                subtitle = "ID: ${p.digitalId} • ${p.country}",
                                metric = "💎 ${RumivoCatalogs.formatCoins(p.monthlyGiftEarnings)}",
                                metricColor = StudioCyan
                            )
                        }
                        2 -> itemsIndexed(topRooms, key = { _, r -> r.id }) { idx, r ->
                            RankRow(
                                rank = idx + 1,
                                title = r.title,
                                subtitle = "Host: ${r.ownerName} • Lv.${r.roomLevel}",
                                metric = "✨ ${RumivoCatalogs.formatCoins(r.roomExp)} EXP",
                                metricColor = LiveEmerald,
                                onClick = { onEnterRoom(r) }
                            )
                        }
                        else -> {
                            if (topCouples.isEmpty()) {
                                item {
                                    RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text("No active couples ranked yet. Form a CP bond in CP Space!", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                                    }
                                }
                            } else {
                                itemsIndexed(topCouples, key = { _, p -> p.userId }) { idx, p ->
                                    RankRow(
                                        rank = idx + 1,
                                        title = "${p.displayName} 💖 ${p.cpPartnerName}",
                                        subtitle = "Couple Space Bond",
                                        metric = "CP Lv.${p.cpLevel}",
                                        metricColor = ImperialRose
                                    )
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
private fun RankRow(
    rank: Int,
    title: String,
    subtitle: String,
    metric: String,
    metricColor: Color,
    onClick: (() -> Unit)? = null
) {
    val badgeColor = when (rank) {
        1 -> BurnishedGold
        2 -> Color(0xFFD1D5DB)
        3 -> Color(0xFFCD7F32)
        else -> RoyalBlueElevated
    }
    RoyalGlassCard(
        goldBorder = rank <= 3,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (rank == 1) "👑" else "#$rank",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (rank <= 3) OnGoldDark else TextIvory
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextIvory, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSilverBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                text = metric,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = metricColor
            )
        }
    }
}
