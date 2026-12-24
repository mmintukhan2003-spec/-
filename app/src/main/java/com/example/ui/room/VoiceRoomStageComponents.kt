package com.example.ui.room

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.StudioAudioStatus
import com.example.data.SeatSlot
import com.example.ui.components.RoyalFramedAvatar
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.DeepAntiqueGold
import com.example.ui.theme.ImperialRose
import com.example.ui.theme.LightChampagneGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MoltenGoldHighlight
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.RoyalBlueBorder
import com.example.ui.theme.RoyalBlueElevated
import com.example.ui.theme.RoyalNavyBg
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextSilverBlue

/**
 * Instant On-Stage Seat Configuration Strip:
 * Allows Host/Room Admins to switch between 10, 15, or 21 seats and toggle Couple Dual-Seat Mode
 * directly on the stage in 1 tap. Non-managers see the live stage configuration indicator.
 */
@Composable
fun StageSeatLayoutBar(
    seatCount: Int,
    coupleModeEnabled: Boolean,
    canManageRoom: Boolean,
    onSelectSeatCount: (Int) -> Unit,
    onToggleCoupleMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stage_seat_layout_bar"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (canManageRoom) {
            listOf(10, 15, 21).forEach { count ->
                val selected = seatCount == count
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) BurnishedGold else RoyalBlueElevated.copy(alpha = 0.85f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) MoltenGoldHighlight else RoyalBlueBorder
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { if (!selected) onSelectSeatCount(count) }
                        .testTag("quick_seat_count_$count")
                ) {
                    Text(
                        text = "$count Seats",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                        ),
                        color = if (selected) OnGoldDark else LightChampagneGold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (coupleModeEnabled) ImperialRose else RoyalBlueElevated.copy(alpha = 0.85f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (coupleModeEnabled) MoltenGoldHighlight else ImperialRose.copy(alpha = 0.65f)
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onToggleCoupleMode(!coupleModeEnabled) }
                    .testTag("quick_couple_mode_toggle")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Toggle Couple Dual-Seat Mode",
                        tint = if (coupleModeEnabled) TextIvory else ImperialRose,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (coupleModeEnabled) "Couple ON" else "Couple Mode",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (coupleModeEnabled) TextIvory else LightChampagneGold
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = RoyalBlueElevated.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f))
            ) {
                Text(
                    text = if (coupleModeEnabled) "💖 $seatCount-Seat Couple Dual-Stage" else "🎙️ $seatCount-Seat Voice Stage",
                    style = MaterialTheme.typography.labelSmall,
                    color = LightChampagneGold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        }
    }
}

/**
 * Standard Voice Stage Grid supporting 10 (2x5), 15 (3x5), and 21 (Host Throne + 4x5) layouts.
 */
@Composable
fun StandardVoiceSeatGrid(
    seats: List<SeatSlot>,
    currentUserId: String,
    micAmplitude: Float,
    onTapSeat: (Int) -> Unit,
    modifier: Modifier = Modifier,
    founderUids: Set<String> = emptySet()
) {
    val hasTopHostThrone = seats.size == 21
    val topSeat = if (hasTopHostThrone) seats.firstOrNull() else null
    val gridSeats = if (hasTopHostThrone) seats.drop(1) else seats
    val rows = gridSeats.chunked(5)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .testTag("standard_seat_grid_${seats.size}")
    ) {
        if (topSeat != null) {
            SeatItemCell(
                seat = topSeat,
                isCurrentUser = topSeat.occupantUid == currentUserId,
                micAmplitude = if (topSeat.occupantUid == currentUserId) micAmplitude else 0f,
                isHostThrone = true,
                isFounder = topSeat.occupantUid in founderUids,
                onTap = { onTapSeat(topSeat.seatIndex) }
            )
        }

        rows.forEach { rowSeats ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                rowSeats.forEach { seat ->
                    SeatItemCell(
                        seat = seat,
                        isCurrentUser = seat.occupantUid == currentUserId,
                        micAmplitude = if (seat.occupantUid == currentUserId) micAmplitude else 0f,
                        isFounder = seat.occupantUid in founderUids,
                        onTap = { onTapSeat(seat.seatIndex) }
                    )
                }
            }
        }
    }
}

/**
 * Couple Dual-Seat Mode:
 * Supports 10 (5 pairs), 15 (1 Host Throne + 7 pairs), and 21 (1 Host Throne + 10 pairs) seats.
 * Each couple pair is linked by an animated glowing Rose-Gold Heart Bridge.
 */
@Composable
fun CoupleDualSeatGrid(
    seats: List<SeatSlot>,
    currentUserId: String,
    micAmplitude: Float,
    onTapSeat: (Int) -> Unit,
    modifier: Modifier = Modifier,
    founderUids: Set<String> = emptySet()
) {
    val hasOddHostThrone = seats.size % 2 == 1
    val hostSeat = if (hasOddHostThrone) seats.firstOrNull() else null
    val pairedSeats = if (hasOddHostThrone) seats.drop(1) else seats
    val pairs = pairedSeats.chunked(2)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .testTag("couple_dual_seat_grid_${seats.size}")
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ImperialRose.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, ImperialRose.copy(alpha = 0.55f))
        ) {
            Text(
                text = "💖 COUPLE DUAL-SEAT STAGE (${pairs.size} GLOWING BRIDGES)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = LightChampagneGold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        if (hostSeat != null) {
            SeatItemCell(
                seat = hostSeat,
                isCurrentUser = hostSeat.occupantUid == currentUserId,
                micAmplitude = if (hostSeat.occupantUid == currentUserId) micAmplitude else 0f,
                isHostThrone = true,
                isFounder = hostSeat.occupantUid in founderUids,
                onTap = { onTapSeat(hostSeat.seatIndex) }
            )
        }

        pairs.forEachIndexed { pairIndex, pair ->
            val leftSeat = pair[0]
            val rightSeat = pair.getOrNull(1)
            val bothOccupied = leftSeat.occupantUid.isNotBlank() && (rightSeat?.occupantUid?.isNotBlank() == true)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                ImperialRose.copy(alpha = if (bothOccupied) 0.28f else 0.14f),
                                BurnishedGold.copy(alpha = if (bothOccupied) 0.20f else 0.08f),
                                ImperialRose.copy(alpha = if (bothOccupied) 0.28f else 0.14f)
                            )
                        )
                    )
                    .border(
                        width = if (bothOccupied) 1.4.dp else 1.dp,
                        brush = Brush.horizontalGradient(
                            listOf(
                                ImperialRose.copy(alpha = if (bothOccupied) 0.9f else 0.5f),
                                BurnishedGold.copy(alpha = if (bothOccupied) 0.95f else 0.55f),
                                ImperialRose.copy(alpha = if (bothOccupied) 0.9f else 0.5f)
                            )
                        ),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .padding(vertical = 8.dp, horizontal = 12.dp)
                    .testTag("couple_pair_row_$pairIndex"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                SeatItemCell(
                    seat = leftSeat,
                    isCurrentUser = leftSeat.occupantUid == currentUserId,
                    micAmplitude = if (leftSeat.occupantUid == currentUserId) micAmplitude else 0f,
                    isFounder = leftSeat.occupantUid in founderUids,
                    onTap = { onTapSeat(leftSeat.seatIndex) }
                )

                if (rightSeat != null) {
                    GlowingHeartBridge(
                        isPairedActive = bothOccupied,
                        pairLabel = "CP #${pairIndex + 1}",
                        modifier = Modifier
                            .width(92.dp)
                            .height(50.dp)
                    )

                    SeatItemCell(
                        seat = rightSeat,
                        isCurrentUser = rightSeat.occupantUid == currentUserId,
                        micAmplitude = if (rightSeat.occupantUid == currentUserId) micAmplitude else 0f,
                        isFounder = rightSeat.occupantUid in founderUids,
                        onTap = { onTapSeat(rightSeat.seatIndex) }
                    )
                }
            }
        }
    }
}

/**
 * Animated Glowing Rose-Gold Heart Bridge connecting paired couple dual-seats.
 * Renders a layered luminescent arch, twin gliding light sparks, and a pulsing heart medallion.
 */
@Composable
fun GlowingHeartBridge(
    isPairedActive: Boolean,
    pairLabel: String,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "glowing_heart_bridge")
    val pulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = if (isPairedActive) 1.18f else 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPairedActive) 750 else 1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heart_pulse"
    )
    val glowAlpha by infinite.animateFloat(
        initialValue = if (isPairedActive) 0.65f else 0.35f,
        targetValue = if (isPairedActive) 1.0f else 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bridge_glow_alpha"
    )
    val sparkProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPairedActive) 1400 else 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spark_progress"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .semantics {
                contentDescription = if (isPairedActive) "Active glowing heart bridge for $pairLabel"
                else "Glowing couple heart bridge for $pairLabel"
            }
            .testTag("glowing_heart_bridge")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val midY = h * 0.56f
                val ctrlY = h * 0.08f
                val lowerCtrlY = h * 0.96f

                val upperArc = Path().apply {
                    moveTo(0f, midY)
                    quadraticTo(w * 0.5f, ctrlY, w, midY)
                }
                val lowerArc = Path().apply {
                    moveTo(0f, midY)
                    quadraticTo(w * 0.5f, lowerCtrlY, w, midY)
                }

                // Soft outer radiant bloom
                drawPath(
                    path = upperArc,
                    brush = Brush.horizontalGradient(
                        listOf(
                            BurnishedGold.copy(alpha = 0.25f),
                            ImperialRose.copy(alpha = glowAlpha * 0.55f),
                            BurnishedGold.copy(alpha = 0.25f)
                        )
                    ),
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )

                // Crisp inner rose-gold filament
                drawPath(
                    path = upperArc,
                    brush = Brush.horizontalGradient(
                        listOf(BurnishedGold, MoltenGoldHighlight, ImperialRose, MoltenGoldHighlight, BurnishedGold)
                    ),
                    alpha = glowAlpha,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )

                // Delicate lower golden resonance filament
                drawPath(
                    path = lowerArc,
                    brush = Brush.horizontalGradient(
                        listOf(DeepAntiqueGold.copy(alpha = 0.3f), BurnishedGold.copy(alpha = glowAlpha * 0.7f), DeepAntiqueGold.copy(alpha = 0.3f))
                    ),
                    style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                )

                // Traveling twin sparks moving from each seat toward the center heart
                val t = sparkProgress * 0.5f
                val leftSparkX = w * t
                val leftSparkY = (1 - t) * (1 - t) * midY + 2 * (1 - t) * t * ctrlY + t * t * midY
                val rightT = 1f - t
                val rightSparkX = w * rightT
                val rightSparkY = (1 - rightT) * (1 - rightT) * midY + 2 * (1 - rightT) * rightT * ctrlY + rightT * rightT * midY

                drawCircle(
                    color = MoltenGoldHighlight.copy(alpha = glowAlpha),
                    radius = if (isPairedActive) 3.dp.toPx() else 2.2.dp.toPx(),
                    center = Offset(leftSparkX, leftSparkY)
                )
                drawCircle(
                    color = MoltenGoldHighlight.copy(alpha = glowAlpha),
                    radius = if (isPairedActive) 3.dp.toPx() else 2.2.dp.toPx(),
                    center = Offset(rightSparkX, rightSparkY)
                )

                // Center radial heart halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ImperialRose.copy(alpha = glowAlpha * 0.55f),
                            BurnishedGold.copy(alpha = glowAlpha * 0.25f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.45f),
                        radius = h * 0.55f * pulse
                    ),
                    radius = h * 0.55f * pulse,
                    center = Offset(w * 0.5f, h * 0.45f)
                )
            }

            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = if (isPairedActive) ImperialRose else ImperialRose.copy(alpha = glowAlpha),
                modifier = Modifier
                    .size(20.dp)
                    .scale(pulse)
            )
        }

        Text(
            text = if (isPairedActive) "✦ LINKED ✦" else pairLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = if (isPairedActive) MoltenGoldHighlight else LightChampagneGold.copy(alpha = 0.8f),
            maxLines = 1
        )
    }
}

/**
 * Real-Time AI Voice Translation Live HUD Strip:
 * Surfaces active speech listening waveform, ongoing Gemini AI translation status,
 * or transparent inline translation errors.
 */
@Composable
fun LiveVoiceTranslationBanner(
    targetLanguage: String,
    audioStatus: StudioAudioStatus,
    translatingCount: Int,
    translationError: String?,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showBanner = audioStatus.speechListening || translatingCount > 0 || !translationError.isNullOrBlank()
    AnimatedVisibility(visible = showBanner, modifier = modifier.fillMaxWidth()) {
        when {
            !translationError.isNullOrBlank() -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AlertCrimson.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, AlertCrimson),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .testTag("ai_translation_error_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = "Translation error", tint = AlertCrimson, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "AI Translation: $translationError",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextIvory,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismissError,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss translation error", tint = TextIvory, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            audioStatus.speechListening -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StudioCyan.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, StudioCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .testTag("ai_voice_listening_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(Icons.Default.GraphicEq, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Listening in $targetLanguage… AI will auto-translate your voice for every listener!",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextIvory,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            translatingCount > 0 -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LiveEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .testTag("ai_translating_live_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        CircularProgressIndicator(
                            color = LiveEmerald,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                        Icon(Icons.Default.Translate, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(15.dp))
                        Text(
                            text = "AI translating $translatingCount live message${if (translatingCount > 1) "s" else ""} into $targetLanguage…",
                            style = MaterialTheme.typography.labelSmall,
                            color = LiveEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SeatItemCell(
    seat: SeatSlot,
    isCurrentUser: Boolean,
    micAmplitude: Float,
    isHostThrone: Boolean = false,
    isFounder: Boolean = false,
    onTap: () -> Unit
) {
    val occupied = seat.occupantUid.isNotBlank()
    val cellWidth = if (isHostThrone) 74.dp else 58.dp
    val avatarSize = if (isHostThrone) 52.dp else 44.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(cellWidth)
            .clickable(onClick = onTap)
            .testTag("voice_seat_${seat.seatIndex}")
    ) {
        if (isFounder && occupied) {
            Text(
                text = "👑 OWNER",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.ExtraBold),
                color = LightChampagneGold,
                maxLines = 1
            )
        } else if (isHostThrone) {
            Text(
                text = "👑 HOST",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                color = BurnishedGold,
                maxLines = 1
            )
        }
        if (occupied) {
            RoyalFramedAvatar(
                displayName = seat.occupantName,
                avatarUrl = "",
                frameId = seat.occupantFrameId,
                customNameFrameText = seat.occupantCustomNameFrame,
                vipLevel = seat.occupantVipLevel,
                size = avatarSize,
                micWaveAmplitude = micAmplitude
            )
            Text(
                text = if (isCurrentUser) "You" else seat.occupantName.take(7),
                style = MaterialTheme.typography.labelSmall,
                color = if (isCurrentUser) BurnishedGold else TextIvory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Box(
                modifier = Modifier
                    .size(if (isHostThrone) 54.dp else 48.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isHostThrone -> BurnishedGold.copy(alpha = 0.24f)
                            seat.vipOnlySeat -> BurnishedGold.copy(alpha = 0.22f)
                            else -> RoyalBlueElevated.copy(alpha = 0.65f)
                        }
                    )
                    .border(
                        width = if (isHostThrone || seat.vipOnlySeat) 1.5.dp else 1.dp,
                        color = if (isHostThrone || seat.vipOnlySeat) BurnishedGold else RoyalBlueBorder,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (seat.vipOnlySeat) Icons.Default.Lock else Icons.Default.Mic,
                    contentDescription = "Seat ${seat.seatIndex + 1}",
                    tint = if (isHostThrone || seat.vipOnlySeat) BurnishedGold else TextSilverBlue,
                    modifier = Modifier.size(if (isHostThrone) 22.dp else 18.dp)
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = when {
                    isHostThrone -> "Throne #1"
                    seat.vipOnlySeat -> "VIP/100"
                    else -> "Seat ${seat.seatIndex + 1}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isHostThrone || seat.vipOnlySeat) LightChampagneGold else TextSilverBlue,
                maxLines = 1
            )
        }
    }
}
