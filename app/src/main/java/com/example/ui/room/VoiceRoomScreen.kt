package com.example.ui.room

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HeadsetOff
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.StudioAudioStatus
import com.example.audio.ZegoConnectionState
import com.example.audio.ZegoLiveStatus
import com.example.data.DirectoryProfile
import com.example.data.GiftItem
import com.example.data.RoomMessage
import com.example.data.RumivoCatalogs
import com.example.data.SeatSlot
import com.example.data.SoundboardEffect
import com.example.data.UserAccount
import com.example.data.VoiceRoom
import com.example.ui.components.CopyActionChip
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.RoyalFramedAvatar
import com.example.ui.components.UserPrivilegeBadges
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.DeepAntiqueGold
import com.example.ui.theme.ImperialRose
import com.example.ui.theme.LightChampagneGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.RoyalBlueBorder
import com.example.ui.theme.RoyalBlueElevated
import com.example.ui.theme.RoyalBlueGlass
import com.example.ui.theme.RoyalNavyBg
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextSilverBlue
import kotlinx.coroutines.delay

@Composable
fun VoiceRoomScreen(
    room: VoiceRoom,
    user: UserAccount?,
    isOwnerAdmin: Boolean,
    messages: List<RoomMessage>,
    translatedMessages: Map<String, String>,
    translatingIds: Set<String> = emptySet(),
    translationError: String? = null,
    audioStatus: StudioAudioStatus,
    zegoLiveStatus: ZegoLiveStatus = ZegoLiveStatus(),
    directory: List<DirectoryProfile>,
    showWelcomeBanner: Boolean,
    activeMegaGift: GiftItem?,
    onDismissWelcomeBanner: () -> Unit,
    onDismissTranslationError: () -> Unit = {},
    onReplayTranslatedVoice: (String) -> Unit = {},
    onQuickResizeSeats: (Int) -> Unit = {},
    onQuickToggleCoupleMode: (Boolean) -> Unit = {},
    onLeaveRoom: () -> Unit,
    onTapSeat: (Int) -> Unit,
    onToggleMic: () -> Boolean,
    onToggleDeafen: () -> Unit,
    onSpeakAndTranslate: () -> Unit,
    onSendChat: (text: String, imageUri: String) -> Unit,
    onSendGift: (GiftItem, String) -> Unit,
    onCatchRocket: () -> Unit,
    onPlaySoundboard: (SoundboardEffect) -> Unit,
    onToggleMicQueue: () -> Unit,
    onUpdateRoomSettings: (Int, Boolean, Boolean, String, String, String, String, Boolean) -> Unit,
    onUpdateRoomIdentity: (String, String) -> Unit = { _, _ -> },
    onManageAdmin: (String, Boolean) -> Unit,
    onOpenRecharge: () -> Unit,
    blockedUids: Set<String> = emptySet(),
    onStartPkBattle: (String, Int) -> Unit = { _, _ -> },
    onEndPkBattle: () -> Unit = {},
    onKickSeat: (Int) -> Unit = {},
    onToggleLockSeat: (Int) -> Unit = {},
    onBlockUser: (String, String) -> Unit = { _, _ -> },
    onReportRoom: (String, String) -> Unit = { _, _ -> },
    onToggleAmbientMusic: (Boolean) -> Unit = {}
) {
    BackHandler { onLeaveRoom() }

    val context = LocalContext.current
    var chatText by remember { mutableStateOf("") }
    var showQuickEmoji by remember { mutableStateOf(false) }
    var showGiftSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showSoundboardSheet by remember { mutableStateOf(false) }
    var showMicQueueSheet by remember { mutableStateOf(false) }
    var showYoutubeSheet by remember { mutableStateOf(false) }
    var showPkDialog by remember { mutableStateOf(false) }
    var showModerationDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    var pendingVoiceCaptureAfterPermission by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (pendingVoiceCaptureAfterPermission) {
                pendingVoiceCaptureAfterPermission = false
                onSpeakAndTranslate()
            } else {
                onToggleMic()
            }
        }
    }

    val vipPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onSendChat("", uri.toString())
        }
    }

    // Live countdown ticker for 20-second Rocket Catch Window, PK Battle Timer, and VIP Entry Banner
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(room.rocketActiveUntilMs, room.pkEndsAtMs, room.activeEntryUntilMs, room.pkActive) {
        val targetEnd = maxOf(room.rocketActiveUntilMs, if (room.pkActive) room.pkEndsAtMs else 0L, room.activeEntryUntilMs)
        while (System.currentTimeMillis() < targetEnd + 1000L) {
            nowMs = System.currentTimeMillis()
            delay(500L)
        }
        nowMs = System.currentTimeMillis()
    }

    val themeOption = RumivoCatalogs.roomThemes.firstOrNull { it.id == room.themeId }
        ?: RumivoCatalogs.roomThemes.first()
    val canManageRoom = user != null && (room.ownerUid == user.userId || user.userId in room.adminUids || isOwnerAdmin)
    val founderUids = remember(directory, user, isOwnerAdmin) {
        buildSet {
            directory.filter { it.isFounder() }.forEach { add(it.userId) }
            if (user != null && (user.isFounder() || isOwnerAdmin)) add(user.userId)
        }
    }
    val frameBorderWidth = when {
        room.roomLevel >= 120 -> 3.dp
        room.roomLevel >= 60 -> 2.5.dp
        room.roomLevel >= 20 -> 2.dp
        else -> 1.5.dp
    }
    val frameBrush = when {
        room.roomLevel >= 120 -> Brush.sweepGradient(listOf(LightChampagneGold, BurnishedGold, ImperialRose, BurnishedGold, LightChampagneGold))
        room.roomLevel >= 60 -> Brush.linearGradient(listOf(BurnishedGold, LightChampagneGold, DeepAntiqueGold))
        room.roomLevel >= 20 -> Brush.linearGradient(listOf(StudioCyan, BurnishedGold))
        else -> Brush.linearGradient(listOf(RoyalBlueBorder, BurnishedGold))
    }

    val seats = remember(room.seats, room.seatCount, room.officialBoard) {
        val byIndex = room.seats.associateBy { it.seatIndex }
        (0 until room.seatCount).map { idx ->
            byIndex[idx] ?: SeatSlot(seatIndex = idx, vipOnlySeat = room.officialBoard && idx < 2)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(themeOption.primaryColor)
            .border(frameBorderWidth, frameBrush, androidx.compose.ui.graphics.RectangleShape)
            .testTag("voice_room_screen")
    ) {
        // Luxury Room Backdrop
        Image(
            painter = painterResource(
                id = if (room.officialBoard) R.drawable.img_official_board_bg_1796280664290
                else R.drawable.img_royal_room_stage_1796280668957
            ),
            contentDescription = "Voice room stage background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = 0.35f
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            themeOption.primaryColor.copy(alpha = 0.72f),
                            RoyalNavyBg.copy(alpha = 0.85f),
                            RoyalNavyDeep.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // Top Room Header & Room Level Frame Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(
                        onClick = onLeaveRoom,
                        modifier = Modifier.testTag("leave_room_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Leave room", tint = BurnishedGold)
                    }
                    if (room.coverUrl.isNotBlank()) {
                        AsyncImage(
                            model = room.coverUrl,
                            contentDescription = "Room DP",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, BurnishedGold, RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = room.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = BurnishedGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (room.passwordPin.isNotBlank()) {
                                Icon(Icons.Default.Lock, contentDescription = "Locked", tint = BurnishedGold, modifier = Modifier.size(13.dp))
                            }
                        }
                        Text(
                            text = "Lv.${room.roomLevel} ${room.roomFrameTierTitle()} • ${if (room.publicRoom) "PUBLIC" else "UNPUBLIC"} • Admins: ${room.adminUids.size}/${room.maxAdminSlots()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSilverBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { showReportDialog = true },
                        modifier = Modifier.testTag("report_room_button")
                    ) {
                        Icon(Icons.Default.Flag, contentDescription = "Report room", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                    }
                    CopyActionChip(
                        textToCopy = "RUMIVO Voice Room: ${room.title} | Room ID: ${room.id} | Host ID: ${room.ownerDigitalId}",
                        label = "Copy",
                        copiedMessage = "Room invite & ID copied",
                        testTag = "copy_room_invite_button"
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xCC122354),
                        border = BorderStroke(1.dp, BurnishedGold)
                    ) {
                        Text(
                            text = "🎧 ${room.listenerCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = LightChampagneGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // First-Time Official Board Auto-Entry Welcome Banner
            AnimatedVisibility(visible = showWelcomeBanner && room.officialBoard) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xEE2B2000),
                    border = BorderStroke(1.5.dp, BurnishedGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable(onClick = onDismissWelcomeBanner)
                        .testTag("official_board_welcome_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.rumivo_brand_logo),
                            contentDescription = "RUMIVO Official Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.5.dp, BurnishedGold, RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Welcome to RUMIVO Official Board (24/7 Live)!",
                                style = MaterialTheme.typography.labelLarge,
                                color = BurnishedGold
                            )
                            Text(
                                "Digital ID ${user?.digitalId ?: ""} active • 50,000 Welcome Coins + 3-Day Starter Frame credited • Auto-translating to ${user?.accountLanguage ?: "English"}!",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextIvory
                            )
                        }
                    }
                }
            }

            // Studio Audio DSP + Auto Language Transfer HUD + Music Mini-Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x3338BDF8),
                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.6f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.GraphicEq, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Studio DSP: NS•EC•AGC",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioCyan
                        )
                    }
                }
                val zegoBadgeColor = when (zegoLiveStatus.state) {
                    ZegoConnectionState.CONNECTED -> LiveEmerald
                    ZegoConnectionState.CONNECTING -> BurnishedGold
                    ZegoConnectionState.ERROR -> AlertCrimson
                    else -> TextSilverBlue
                }
                val zegoBadgeLabel = when (zegoLiveStatus.state) {
                    ZegoConnectionState.CONNECTED -> {
                        val activeSpeakers = zegoLiveStatus.remoteStreamCount + if (zegoLiveStatus.publishing) 1 else 0
                        "Zego Live ($activeSpeakers)"
                    }
                    ZegoConnectionState.CONNECTING -> "Zego Sync..."
                    ZegoConnectionState.ERROR -> "Zego Err ${zegoLiveStatus.lastErrorCode}"
                    ZegoConnectionState.NOT_CONFIGURED -> "Zego Secrets"
                    ZegoConnectionState.IDLE -> "Zego Ready"
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = zegoBadgeColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, zegoBadgeColor.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = zegoBadgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = zegoBadgeColor,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x3322E58B),
                    border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "🌐 ${user?.accountLanguage ?: "English"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LiveEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (room.musicPlaying && room.youtubeTitle.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x33F5C542),
                        modifier = Modifier.clickable { showYoutubeSheet = true }
                    ) {
                        Text(
                            text = "🎵 ${room.youtubeTitle.take(12)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = LightChampagneGold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Animated VIP / Lv.100 Arrival Entry Effect Banner
            VipEntryEffectBanner(
                entryText = room.activeEntryText,
                activeUntilMs = room.activeEntryUntilMs,
                nowMs = nowMs
            )

            // Live 1v1 Gift PK Battle Split Bar
            LivePkBattleBar(
                room = room,
                nowMs = nowMs,
                canManageRoom = canManageRoom,
                onEndPk = onEndPkBattle
            )

            // 5-Tier Rocket Event Bar (15M, 75M, 99M, 130M, 150M) & 20-Second Catch Window
            RocketMilestoneBar(
                room = room,
                nowMs = nowMs,
                alreadyCaught = user != null && user.userId in room.rocketCaughtUids,
                onCatchRocket = onCatchRocket
            )

            Spacer(Modifier.height(5.dp))

            // Instant On-Stage Configurable Seat Switcher (10 / 15 / 21) & Couple Dual-Seat Mode Toggle
            StageSeatLayoutBar(
                seatCount = room.seatCount,
                coupleModeEnabled = room.coupleModeEnabled,
                canManageRoom = canManageRoom,
                onSelectSeatCount = onQuickResizeSeats,
                onToggleCoupleMode = onQuickToggleCoupleMode
            )

            Spacer(Modifier.height(5.dp))

            // Middle Stage: Flexible Seats (10/15/21 or Couple Dual-Seats) + Right-Side Personal Sound Mute (Deafen) Rail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.50f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(end = 56.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (room.coupleModeEnabled) {
                        CoupleDualSeatGrid(
                            seats = seats,
                            currentUserId = user?.userId ?: "",
                            micAmplitude = if (audioStatus.micActive) audioStatus.amplitudeLevel else 0f,
                            onTapSeat = onTapSeat,
                            founderUids = founderUids
                        )
                    } else {
                        StandardVoiceSeatGrid(
                            seats = seats,
                            currentUserId = user?.userId ?: "",
                            micAmplitude = if (audioStatus.micActive) audioStatus.amplitudeLevel else 0f,
                            onTapSeat = onTapSeat,
                            founderUids = founderUids
                        )
                    }
                }

                // Right-Side Floating Controls Rail with Personal Sound Mute (Deafen) prominently mounted
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(48.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Right-Side Personal Sound Mute (Deafen) button
                    RightRailIconButton(
                        icon = if (audioStatus.deafened) Icons.Default.HeadsetOff else Icons.Default.Headphones,
                        contentDescription = if (audioStatus.deafened) "Un-deafen Room Audio" else "Personal Sound Mute (Deafen)",
                        tint = if (audioStatus.deafened) AlertCrimson else LiveEmerald,
                        active = audioStatus.deafened,
                        testTag = "deafen_button",
                        onClick = onToggleDeafen
                    )
                    RightRailIconButton(
                        icon = Icons.Default.MusicNote,
                        contentDescription = "Ambient Lounge Music",
                        tint = BurnishedGold,
                        active = audioStatus.musicActive || room.musicPlaying,
                        testTag = "youtube_music_button",
                        onClick = { onToggleAmbientMusic(!audioStatus.musicActive) }
                    )
                    RightRailIconButton(
                        icon = Icons.Default.SurroundSound,
                        contentDescription = "Room Soundboard",
                        tint = StudioCyan,
                        active = false,
                        testTag = "soundboard_button",
                        onClick = { showSoundboardSheet = true }
                    )
                    if (canManageRoom) {
                        RightRailIconButton(
                            icon = Icons.Default.SportsKabaddi,
                            contentDescription = "Start Live PK Battle",
                            tint = ImperialRose,
                            active = room.pkActive,
                            testTag = "pk_battle_button",
                            onClick = { if (room.pkActive) onEndPkBattle() else showPkDialog = true }
                        )
                        RightRailIconButton(
                            icon = Icons.Default.Shield,
                            contentDescription = "Moderate Speakers",
                            tint = LightChampagneGold,
                            active = false,
                            testTag = "room_moderation_button",
                            onClick = { showModerationDialog = true }
                        )
                        RightRailIconButton(
                            icon = Icons.Default.Settings,
                            contentDescription = "Room Settings",
                            tint = BurnishedGold,
                            active = false,
                            testTag = "room_settings_button",
                            onClick = { showSettingsSheet = true }
                        )
                    } else {
                        RightRailIconButton(
                            icon = Icons.Default.QueueMusic,
                            contentDescription = "Mic Queue",
                            tint = LightChampagneGold,
                            active = room.micQueueUids.isNotEmpty(),
                            testTag = "mic_queue_button",
                            onClick = { showMicQueueSheet = true }
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Live Real-Time AI Voice Translation Status Banner (listening / translating / error)
            LiveVoiceTranslationBanner(
                targetLanguage = user?.accountLanguage ?: "English",
                audioStatus = audioStatus,
                translatingCount = translatingIds.size,
                translationError = translationError,
                onDismissError = onDismissTranslationError
            )

            // Auto-Translated Room Chat Feed
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.42f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x88060D22))
                    .border(1.dp, RoyalBlueBorder.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .testTag("room_chat_list"),
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Text(
                            text = "Speak or chat in any language — RUMIVO AI automatically delivers every message in each listener's bound Account Language (${user?.accountLanguage ?: "English"}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSilverBlue
                        )
                    }
                } else {
                    val visibleMessages = messages.filterNot { it.senderUid in blockedUids }
                    items(visibleMessages, key = { it.id }) { msg ->
                        val translated = translatedMessages[msg.id]
                        val isTranslatingNow = msg.id in translatingIds
                        val targetLang = user?.accountLanguage?.ifBlank { "English" } ?: "English"
                        val displayBody = translated ?: msg.originalText
                        val wasTranslated = translated != null && !msg.sourceLanguage.equals(targetLang, ignoreCase = true)

                        val isFounderMsg = msg.senderUid in founderUids

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isFounderMsg -> Color(0x44F5C542)
                                msg.voiceTranscript -> Color(0x44193575)
                                else -> Color(0x6610204C)
                            },
                            border = when {
                                isFounderMsg -> BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.85f))
                                msg.voiceTranscript -> BorderStroke(1.dp, StudioCyan.copy(alpha = 0.35f))
                                else -> null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (msg.voiceTranscript) {
                                        Text("🎙️", fontSize = 11.sp)
                                    }
                                    Text(
                                        text = msg.senderName,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isFounderMsg) FontWeight.ExtraBold else FontWeight.Medium
                                        ),
                                        color = if (isFounderMsg) LightChampagneGold else BurnishedGold
                                    )
                                    UserPrivilegeBadges(
                                        vipLevel = msg.senderVipLevel,
                                        accountLevel = msg.senderAccountLevel,
                                        hasGamerTag = msg.senderGamerTag,
                                        isFounder = isFounderMsg
                                    )
                                    Spacer(Modifier.weight(1f))
                                    if (msg.voiceTranscript) {
                                        IconButton(
                                            onClick = { onReplayTranslatedVoice(displayBody) },
                                            modifier = Modifier
                                                .size(28.dp)
                                                .testTag("replay_voice_${msg.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.VolumeUp,
                                                contentDescription = "Replay translated voice",
                                                tint = StudioCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = displayBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextIvory
                                )
                                if (isTranslatingNow) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(top = 3.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = LiveEmerald,
                                            strokeWidth = 1.5.dp,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = "AI translating from ${msg.sourceLanguage} → $targetLang…",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LiveEmerald
                                        )
                                    }
                                } else if (wasTranslated) {
                                    Text(
                                        text = "AI Voice Transfer (${msg.sourceLanguage} → $targetLang): \"${msg.originalText}\"",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioCyan
                                    )
                                }
                                if (msg.imageUri.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    AsyncImage(
                                        model = msg.imageUri,
                                        contentDescription = "VIP shared chat photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(130.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Emoji Drawer (adjacent to chat input)
            AnimatedVisibility(visible = showQuickEmoji) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(RumivoCatalogs.quickEmojis) { emoji ->
                        Surface(
                            shape = CircleShape,
                            color = RoyalBlueElevated,
                            modifier = Modifier
                                .size(40.dp)
                                .clickable {
                                    onSendChat(emoji, "")
                                    showQuickEmoji = false
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, fontSize = 18.sp)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Bottom Room Control Bar: Chat + Adjacent Quick Emoji + VIP Photo + Mic + Voice Transfer + Gift Box
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = chatText,
                    onValueChange = { chatText = it.take(300) },
                    placeholder = { Text("Chat (${user?.accountLanguage ?: "EN"})", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("room_chat_input"),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BurnishedGold,
                        unfocusedBorderColor = RoyalBlueBorder,
                        focusedContainerColor = RoyalBlueGlass,
                        unfocusedContainerColor = RoyalBlueGlass,
                        focusedTextColor = TextIvory,
                        unfocusedTextColor = TextIvory
                    ),
                    trailingIcon = {
                        if (chatText.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    onSendChat(chatText, "")
                                    chatText = ""
                                },
                                modifier = Modifier.testTag("send_chat_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send chat", tint = BurnishedGold)
                            }
                        }
                    }
                )

                // Adjacent Quick Emoji Button
                Surface(
                    shape = CircleShape,
                    color = if (showQuickEmoji) BurnishedGold else RoyalBlueElevated,
                    modifier = Modifier
                        .size(44.dp)
                        .clickable { showQuickEmoji = !showQuickEmoji }
                        .testTag("quick_emoji_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.EmojiEmotions,
                            contentDescription = "Quick Emoji",
                            tint = if (showQuickEmoji) OnGoldDark else LightChampagneGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // VIP-Only Chat Photo Sharing Button
                val isVip = (user?.effectiveVipLevel() ?: 0) >= 1
                Surface(
                    shape = CircleShape,
                    color = if (isVip) RoyalBlueElevated else Color(0x4428385E),
                    border = BorderStroke(1.dp, if (isVip) BurnishedGold else RoyalBlueBorder),
                    modifier = Modifier
                        .size(44.dp)
                        .clickable {
                            if (isVip) {
                                vipPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            } else {
                                onSendChat("", "VIP_LOCK_CHECK") // triggers clear VIP-only message
                            }
                        }
                        .testTag("vip_chat_photo_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (isVip) Icons.Default.Image else Icons.Default.Lock,
                            contentDescription = "VIP-Only Chat Photo Sharing",
                            tint = if (isVip) BurnishedGold else TextSilverBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Live Studio Mic Toggle (requests RECORD_AUDIO runtime permission)
                Surface(
                    shape = CircleShape,
                    color = if (audioStatus.micActive) LiveEmerald else RoyalBlueElevated,
                    modifier = Modifier
                        .size(44.dp)
                        .clickable {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                onToggleMic()
                            } else {
                                pendingVoiceCaptureAfterPermission = false
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                        .testTag("room_mic_toggle_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (audioStatus.micActive) Icons.Default.Mic else Icons.Default.MicOff,
                            contentDescription = "Toggle Studio Mic",
                            tint = if (audioStatus.micActive) OnGoldDark else TextIvory,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Speak & Auto-Translate Voice Button
                Surface(
                    shape = CircleShape,
                    color = if (audioStatus.speechListening) StudioCyan else RoyalBlueElevated,
                    modifier = Modifier
                        .size(44.dp)
                        .clickable {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                onSpeakAndTranslate()
                            } else {
                                pendingVoiceCaptureAfterPermission = true
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                        .testTag("speak_translate_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.RecordVoiceOver,
                            contentDescription = "Speak for Automatic Real-Time Translation",
                            tint = if (audioStatus.speechListening) OnGoldDark else StudioCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Gift Box Launcher
                Surface(
                    shape = CircleShape,
                    color = BurnishedGold,
                    modifier = Modifier
                        .size(46.dp)
                        .clickable { showGiftSheet = true }
                        .testTag("open_gift_box_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.CardGiftcard,
                            contentDescription = "Open Tiered Gift Box",
                            tint = OnGoldDark,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        // Full-Screen Mega Luxury Gift Animation Overlay
        MegaGiftFullScreenOverlay(gift = activeMegaGift)
    }

    // Modals & Sheets
    if (showGiftSheet) {
        GiftBoxDialog(
            user = user,
            room = room,
            onDismiss = { showGiftSheet = false },
            onSendGift = { gift, recipient ->
                onSendGift(gift, recipient)
                showGiftSheet = false
            },
            onOpenRecharge = {
                showGiftSheet = false
                onOpenRecharge()
            }
        )
    }

    if (showSettingsSheet) {
        RoomSettingsDialog(
            room = room,
            directory = directory,
            onDismiss = { showSettingsSheet = false },
            onSave = { seatsCount, coupleMode, pub, themeId, pin ->
                onUpdateRoomSettings(
                    seatsCount, coupleMode, pub, themeId, pin,
                    room.youtubeTitle, room.youtubeUrl, room.musicPlaying
                )
                showSettingsSheet = false
            },
            onUpdateIdentity = onUpdateRoomIdentity,
            onManageAdmin = onManageAdmin
        )
    }

    if (showSoundboardSheet) {
        SoundboardDialog(
            onDismiss = { showSoundboardSheet = false },
            onPlayEffect = { effect ->
                onPlaySoundboard(effect)
                showSoundboardSheet = false
            }
        )
    }

    if (showMicQueueSheet) {
        MicQueueDialog(
            room = room,
            currentUserId = user?.userId ?: "",
            directory = directory,
            onDismiss = { showMicQueueSheet = false },
            onToggleQueue = onToggleMicQueue
        )
    }

    if (showYoutubeSheet) {
        YoutubeMusicDialog(
            room = room,
            onDismiss = { showYoutubeSheet = false },
            onUpdateMusic = { title, url, playing ->
                onUpdateRoomSettings(
                    room.seatCount, room.coupleModeEnabled, room.publicRoom, room.themeId,
                    room.passwordPin, title, url, playing
                )
            }
        )
    }

    if (showPkDialog) {
        StartPkBattleDialog(
            onDismiss = { showPkDialog = false },
            onStartPk = onStartPkBattle
        )
    }

    if (showModerationDialog) {
        RoomAdminSeatActionsDialog(
            room = room,
            onDismiss = { showModerationDialog = false },
            onKickSeat = onKickSeat,
            onToggleLockSeat = onToggleLockSeat,
            onBlockUser = onBlockUser
        )
    }

    if (showReportDialog) {
        ReportContentDialog(
            targetType = "ROOM",
            targetName = room.title,
            onDismiss = { showReportDialog = false },
            onSubmitReport = onReportRoom
        )
    }
}

@Composable
private fun RocketMilestoneBar(
    room: VoiceRoom,
    nowMs: Long,
    alreadyCaught: Boolean,
    onCatchRocket: () -> Unit
) {
    val activeRemainingSec = ((room.rocketActiveUntilMs - nowMs) / 1000L).coerceAtLeast(0L)
    val nextMilestone = RumivoCatalogs.rocketMilestones.firstOrNull { it > room.rocketPoolCoins }
        ?: RumivoCatalogs.rocketMilestones.last()
    val progress = (room.rocketPoolCoins.toFloat() / nextMilestone.toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (activeRemainingSec > 0) Color(0xEE4A1D00) else Color(0x88101E48),
        border = BorderStroke(1.dp, if (activeRemainingSec > 0) BurnishedGold else RoyalBlueBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rocket_milestone_bar")
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.RocketLaunch, contentDescription = "5-Tier Rocket", tint = BurnishedGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "5-Tier Rocket: ${RumivoCatalogs.formatCoins(room.rocketPoolCoins)} / ${RumivoCatalogs.formatCoins(nextMilestone)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = LightChampagneGold
                    )
                }
                Text(
                    text = "15M•75M•99M•130M•150M",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSilverBlue
                )
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(5.dp),
                color = BurnishedGold,
                trackColor = RoyalBlueElevated
            )
            if (activeRemainingSec > 0 && room.rocketTier > 0) {
                Spacer(Modifier.height(6.dp))
                GoldGradientButton(
                    text = if (alreadyCaught) "🚀 Tier ${room.rocketTier} Caught! (${activeRemainingSec}s left)"
                    else "🚀 CATCH TIER ${room.rocketTier} ROCKET (${activeRemainingSec}s) — Win 3d Frames + 1K–10K!",
                    onClick = onCatchRocket,
                    enabled = !alreadyCaught,
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                    testTag = "catch_rocket_button"
                )
            }
        }
    }
}

@Composable
private fun RightRailIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (active) tint.copy(alpha = 0.25f) else Color(0xCC0D1B45),
        border = BorderStroke(1.dp, if (active) tint else RoyalBlueBorder),
        modifier = Modifier
            .size(46.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(21.dp))
        }
    }
}
