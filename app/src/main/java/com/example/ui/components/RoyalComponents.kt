package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.GlobalBroadcast
import com.example.data.RumivoCatalogs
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
import kotlinx.coroutines.delay

@Composable
fun RoyalBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E1D49), RoyalNavyBg, RoyalNavyDeep)
                )
            )
    ) {
        content()
    }
}

@Composable
fun RoyalGlassCard(
    modifier: Modifier = Modifier,
    goldBorder: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderBrush = if (goldBorder) {
        Brush.linearGradient(listOf(LightChampagneGold, BurnishedGold, DeepAntiqueGold))
    } else {
        Brush.linearGradient(listOf(RoyalBlueBorder, Color(0x44F5C542)))
    }
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        color = RoyalBlueGlass,
        border = BorderStroke(if (goldBorder) 1.5.dp else 1.dp, borderBrush)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            content = content
        )
    }
}

@Composable
fun GoldGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String = "gold_button"
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color(0x443B4E7A)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (enabled) Brush.horizontalGradient(listOf(DeepAntiqueGold, BurnishedGold, LightChampagneGold))
                    else Brush.horizontalGradient(listOf(Color(0xFF2B3B63), Color(0xFF2B3B63))),
                    RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) OnGoldDark else Color(0xFF8EA1C8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Framed Royal Avatar with support for:
 * - Dynamic Frame Mall / Rocket / Lv.100 frames
 * - Custom Name Frame banner (₹10,000+ rechargers)
 * - VIP 12 exclusive Animated GIF DP shimmer aura
 * - Live Mic Amplitude concentric golden waves
 */
@Composable
fun RoyalFramedAvatar(
    displayName: String,
    avatarUrl: String,
    animatedGifUrl: String = "",
    frameId: String = "starter_welcome",
    customNameFrameText: String = "",
    vipLevel: Int = 0,
    size: Dp = 64.dp,
    micWaveAmplitude: Float = 0f,
    modifier: Modifier = Modifier
) {
    val frameColor = RumivoCatalogs.frameColorForId(frameId)
    val infinite = rememberInfiniteTransition(label = "avatar_aura")
    val pulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size + 14.dp)) {
            if (micWaveAmplitude > 0.05f || (vipLevel >= 12 && animatedGifUrl.isNotBlank())) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseR = size.toPx() / 2f
                    val waveScale = if (micWaveAmplitude > 0.05f) 1f + micWaveAmplitude * 0.28f else pulse
                    drawCircle(
                        color = frameColor.copy(alpha = 0.35f),
                        radius = baseR * waveScale,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    if (micWaveAmplitude > 0.15f) {
                        drawCircle(
                            color = LightChampagneGold.copy(alpha = 0.22f),
                            radius = baseR * (waveScale + 0.12f),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(RoyalBlueElevated, RoyalNavyBg))
                    )
                    .border(
                        width = if (frameId.isNotBlank()) 3.dp else 1.5.dp,
                        brush = Brush.sweepGradient(
                            listOf(frameColor, LightChampagneGold, frameColor, DeepAntiqueGold, frameColor)
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                val effectiveImage = if (vipLevel >= 12 && animatedGifUrl.isNotBlank()) animatedGifUrl else avatarUrl
                if (effectiveImage.isNotBlank()) {
                    AsyncImage(
                        model = effectiveImage,
                        contentDescription = "$displayName avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Text(
                        text = displayName.trim().take(1).uppercase().ifBlank { "R" },
                        style = MaterialTheme.typography.headlineMedium,
                        color = BurnishedGold
                    )
                }
            }

            if (vipLevel >= 12 && animatedGifUrl.isNotBlank()) {
                Surface(
                    color = BurnishedGold,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = "GIF",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnGoldDark,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }

        if (frameId == "custom_name" && customNameFrameText.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xEE182B66),
                border = BorderStroke(1.dp, BurnishedGold),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = "✦ $customNameFrameText ✦",
                    style = MaterialTheme.typography.labelSmall,
                    color = LightChampagneGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun UserPrivilegeBadges(
    vipLevel: Int,
    accountLevel: Int,
    hasGamerTag: Boolean,
    modifier: Modifier = Modifier,
    isFounder: Boolean = false
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        if (isFounder) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = BurnishedGold,
                border = BorderStroke(1.dp, LightChampagneGold)
            ) {
                Text(
                    text = "👑 OWNER",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = OnGoldDark,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }
        if (vipLevel > 0) {
            TieredVipBadge(
                vipLevel = vipLevel,
                size = VipBadgeSize.Compact
            )
        }
        if (accountLevel >= 100) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFF4A1838),
                border = BorderStroke(1.dp, ImperialRose)
            ) {
                Text(
                    text = "Lv.100",
                    style = MaterialTheme.typography.labelSmall,
                    color = LightChampagneGold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = RoyalBlueElevated
            ) {
                Text(
                    text = "Lv.$accountLevel",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioCyan,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
        if (hasGamerTag) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFF0A3A2B),
                border = BorderStroke(1.dp, LiveEmerald)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = "GAMER tag",
                        tint = LiveEmerald,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "GAMER",
                        style = MaterialTheme.typography.labelSmall,
                        color = LiveEmerald
                    )
                }
            }
        }
    }
}

/**
 * All-Room Global Broadcast Banner floating across the TOP of every active room/board for 6 seconds
 * whenever a Mega Gift (5M+ Coins) is sent anywhere in RUMIVO.
 */
@Composable
fun GlobalMegaGiftBanner(
    broadcast: GlobalBroadcast?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = broadcast != null,
        enter = slideInHorizontally(initialOffsetX = { it }),
        exit = slideOutHorizontally(targetOffsetX = { -it }),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("global_broadcast_banner")
    ) {
        if (broadcast != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(DeepAntiqueGold, BurnishedGold, LightChampagneGold, BurnishedGold)
                        )
                    )
                    .border(1.5.dp, TextIvory.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Global mega gift announcement",
                        tint = OnGoldDark,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "RUMIVO GLOBAL MEGA GIFT",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = OnGoldDark,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "${broadcast.senderName} sent ${broadcast.giftName} (${RumivoCatalogs.formatCoins(broadcast.giftCoins)} Coins) to ${broadcast.receiverName} in ${broadcast.roomTitle}!",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = OnGoldDark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Reusable 1-tap Royal Copy button that writes text to the Android system clipboard
 * and shows both an inline Emerald checkmark state and a Toast confirmation.
 */
@Composable
fun CopyActionChip(
    textToCopy: String,
    label: String = "Copy",
    copiedMessage: String = "Copied to clipboard",
    accentColor: Color = BurnishedGold,
    testTag: String = "copy_action_chip",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    val activeColor = if (copied) LiveEmerald else accentColor
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = activeColor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, activeColor.copy(alpha = 0.75f)),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = textToCopy.isNotBlank()) {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("RUMIVO", textToCopy))
                copied = true
                Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
            }
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                contentDescription = label,
                tint = activeColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = if (copied) "Copied" else label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = activeColor,
                maxLines = 1
            )
        }
    }
}

