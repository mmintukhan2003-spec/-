package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AntiqueBronzeGold
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.DeepAntiqueGold
import com.example.ui.theme.DeepBronzeSurface
import com.example.ui.theme.ImperialSapphireGoldBg
import com.example.ui.theme.LightChampagneGold
import com.example.ui.theme.MoltenGoldHighlight
import com.example.ui.theme.ObsidianGoldSurface
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.RoyalNavyBg
import com.example.ui.theme.RumivoTheme
import com.example.ui.theme.SovereignGoldCore
import com.example.ui.theme.WarmGoldSurface

/**
 * Four visual tiers across VIP Levels 1–12, escalating in metallic richness,
 * crown iconography, and animated gold shimmer.
 */
enum class VipBadgeTier(
    val tierName: String,
    val levelRange: IntRange
) {
    INITIATE("Gilded Initiate", 1..3),
    NOBLE("Burnished Noble", 4..6),
    IMPERIAL("Imperial Gold", 7..9),
    SOVEREIGN("Sovereign Crown", 10..12)
}

enum class VipBadgeSize {
    Compact,
    Showcase
}

fun vipTierForLevel(vipLevel: Int): VipBadgeTier = when (vipLevel.coerceIn(1, 12)) {
    in 1..3 -> VipBadgeTier.INITIATE
    in 4..6 -> VipBadgeTier.NOBLE
    in 7..9 -> VipBadgeTier.IMPERIAL
    else -> VipBadgeTier.SOVEREIGN
}

private data class VipBadgePalette(
    val backgroundColors: List<Color>,
    val borderColors: List<Color>,
    val textColor: Color,
    val accentColor: Color,
    val crownFillColor: Color,
    val jewelColor: Color,
    val borderWidth: Dp,
    val hasShimmer: Boolean
)

private fun paletteForVipLevel(level: Int): VipBadgePalette = when (vipTierForLevel(level)) {
    VipBadgeTier.INITIATE -> VipBadgePalette(
        backgroundColors = listOf(DeepBronzeSurface, WarmGoldSurface, DeepBronzeSurface),
        borderColors = listOf(AntiqueBronzeGold, BurnishedGold.copy(alpha = 0.7f), AntiqueBronzeGold),
        textColor = LightChampagneGold,
        accentColor = AntiqueBronzeGold,
        crownFillColor = AntiqueBronzeGold,
        jewelColor = LightChampagneGold,
        borderWidth = 1.dp,
        hasShimmer = false
    )

    VipBadgeTier.NOBLE -> VipBadgePalette(
        backgroundColors = listOf(WarmGoldSurface, DeepAntiqueGold.copy(alpha = 0.45f), WarmGoldSurface),
        borderColors = listOf(DeepAntiqueGold, BurnishedGold, LightChampagneGold, DeepAntiqueGold),
        textColor = MoltenGoldHighlight,
        accentColor = BurnishedGold,
        crownFillColor = BurnishedGold,
        jewelColor = MoltenGoldHighlight,
        borderWidth = 1.25.dp,
        hasShimmer = false
    )

    VipBadgeTier.IMPERIAL -> VipBadgePalette(
        backgroundColors = listOf(RoyalNavyBg, ImperialSapphireGoldBg, WarmGoldSurface),
        borderColors = listOf(DeepAntiqueGold, BurnishedGold, MoltenGoldHighlight, BurnishedGold),
        textColor = MoltenGoldHighlight,
        accentColor = SovereignGoldCore,
        crownFillColor = SovereignGoldCore,
        jewelColor = MoltenGoldHighlight,
        borderWidth = 1.5.dp,
        hasShimmer = true
    )

    VipBadgeTier.SOVEREIGN -> VipBadgePalette(
        backgroundColors = if (level >= 12) {
            listOf(DeepAntiqueGold, SovereignGoldCore, MoltenGoldHighlight, BurnishedGold, DeepAntiqueGold)
        } else {
            listOf(ObsidianGoldSurface, DeepAntiqueGold, BurnishedGold, DeepAntiqueGold)
        },
        borderColors = listOf(MoltenGoldHighlight, SovereignGoldCore, LightChampagneGold, DeepAntiqueGold),
        textColor = if (level >= 12) OnGoldDark else MoltenGoldHighlight,
        accentColor = if (level >= 12) OnGoldDark else MoltenGoldHighlight,
        crownFillColor = if (level >= 12) OnGoldDark else MoltenGoldHighlight,
        jewelColor = if (level >= 12) RoyalNavyBg else SovereignGoldCore,
        borderWidth = if (level >= 12) 1.75.dp else 1.5.dp,
        hasShimmer = true
    )
}

/**
 * Gold-themed Tiered VIP Badge for Levels 1–12, built for RUMIVO user profile cards,
 * voice room badges, and privilege showcases.
 *
 * Renders nothing when [vipLevel] <= 0 and clamps values above 12 to VIP 12.
 */
@Composable
fun TieredVipBadge(
    vipLevel: Int,
    modifier: Modifier = Modifier,
    size: VipBadgeSize = VipBadgeSize.Compact,
    showTierTitle: Boolean = false
) {
    if (vipLevel <= 0) return

    val clampedLevel = vipLevel.coerceIn(1, 12)
    val tier = vipTierForLevel(clampedLevel)
    val palette = paletteForVipLevel(clampedLevel)
    val isShowcase = size == VipBadgeSize.Showcase
    val shape = RoundedCornerShape(if (isShowcase) 12.dp else 8.dp)

    val shimmerProgress = if (palette.hasShimmer) {
        val infiniteTransition = rememberInfiniteTransition(label = "vip_shimmer_$clampedLevel")
        val progress by infiniteTransition.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (clampedLevel == 12) 2000 else 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "vip_shimmer_offset"
        )
        progress
    } else {
        -2f
    }

    val horizontalPadding = if (isShowcase) 11.dp else 6.dp
    val verticalPadding = if (isShowcase) 5.dp else 2.5.dp
    val emblemWidth = if (isShowcase) 22.dp else 14.dp
    val emblemHeight = if (isShowcase) 16.dp else 10.dp

    Box(
        modifier = modifier
            .semantics {
                contentDescription = "VIP Level $clampedLevel, ${tier.tierName} tier"
            }
            .testTag("vip_badge_level_$clampedLevel")
            .clip(shape)
            .background(Brush.horizontalGradient(palette.backgroundColors))
            .drawWithContent {
                drawContent()
                if (palette.hasShimmer) {
                    val bandWidth = this.size.width * 0.38f
                    val startX = shimmerProgress * this.size.width
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                MoltenGoldHighlight.copy(alpha = if (clampedLevel == 12) 0.42f else 0.24f),
                                Color.Transparent
                            ),
                            start = Offset(startX, 0f),
                            end = Offset(startX + bandWidth, this.size.height)
                        )
                    )
                }
            }
            .border(
                width = palette.borderWidth,
                brush = Brush.linearGradient(palette.borderColors),
                shape = shape
            )
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isShowcase) 6.dp else 4.dp)
        ) {
            VipCrownEmblem(
                tier = tier,
                isSupreme = clampedLevel == 12,
                crownColor = palette.crownFillColor,
                jewelColor = palette.jewelColor,
                modifier = Modifier.size(width = emblemWidth, height = emblemHeight)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "VIP $clampedLevel",
                    style = if (isShowcase) {
                        MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                    } else {
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                    },
                    color = palette.textColor,
                    maxLines = 1
                )

                if (clampedLevel == 12) {
                    Text(
                        text = "✦",
                        style = if (isShowcase) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelSmall,
                        color = palette.jewelColor,
                        maxLines = 1
                    )
                }

                if (showTierTitle) {
                    Text(
                        text = "• ${tier.tierName}",
                        style = if (isShowcase) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = palette.textColor.copy(alpha = 0.88f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Custom Canvas emblem whose silhouette escalates across the 4 VIP tiers:
 * - Tier I (1–3): Clean 3-point coronet
 * - Tier II (4–6): Jeweled royal crown
 * - Tier III (7–9): Winged imperial crown
 * - Tier IV (10–12): Sovereign winged crown with celestial apex diamond
 */
@Composable
private fun VipCrownEmblem(
    tier: VipBadgeTier,
    isSupreme: Boolean,
    crownColor: Color,
    jewelColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val hasWings = tier == VipBadgeTier.IMPERIAL || tier == VipBadgeTier.SOVEREIGN

        if (hasWings) {
            val wingStroke = Stroke(
                width = (h * 0.11f).coerceAtLeast(1.2f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            // Left gilded wing
            val leftWing = Path().apply {
                moveTo(w * 0.24f, h * 0.72f)
                lineTo(w * 0.04f, h * 0.36f)
                lineTo(w * 0.20f, h * 0.48f)
            }
            // Right gilded wing
            val rightWing = Path().apply {
                moveTo(w * 0.76f, h * 0.72f)
                lineTo(w * 0.96f, h * 0.36f)
                lineTo(w * 0.80f, h * 0.48f)
            }
            drawPath(leftWing, color = crownColor.copy(alpha = 0.9f), style = wingStroke)
            drawPath(rightWing, color = crownColor.copy(alpha = 0.9f), style = wingStroke)
        }

        val leftX = if (hasWings) w * 0.24f else w * 0.12f
        val rightX = if (hasWings) w * 0.76f else w * 0.88f
        val midX = w * 0.50f
        val baseTopY = h * 0.80f
        val valleyY = h * 0.54f
        val apexY = if (tier == VipBadgeTier.SOVEREIGN) h * 0.14f else h * 0.22f
        val sidePeakY = h * 0.34f

        val crownPath = Path().apply {
            moveTo(leftX, baseTopY)
            lineTo(leftX, sidePeakY)
            lineTo((leftX + midX) * 0.52f, valleyY)
            lineTo(midX, apexY)
            lineTo((rightX + midX) * 0.48f, valleyY)
            lineTo(rightX, sidePeakY)
            lineTo(rightX, baseTopY)
            close()
        }
        drawPath(path = crownPath, color = crownColor)

        // Base rim bar
        drawLine(
            color = crownColor,
            start = Offset(leftX, h * 0.90f),
            end = Offset(rightX, h * 0.90f),
            strokeWidth = (h * 0.12f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round
        )

        // Tier II+ center jewel
        if (tier != VipBadgeTier.INITIATE) {
            drawCircle(
                color = jewelColor,
                radius = (h * 0.11f).coerceAtLeast(1.3f),
                center = Offset(midX, h * 0.64f)
            )
        }

        // Tier IV sovereign apex sparkle diamond
        if (tier == VipBadgeTier.SOVEREIGN) {
            val r = (h * (if (isSupreme) 0.12f else 0.09f)).coerceAtLeast(1.2f)
            val diamond = Path().apply {
                moveTo(midX, apexY - r * 0.9f)
                lineTo(midX + r * 0.75f, apexY)
                lineTo(midX, apexY + r * 0.9f)
                lineTo(midX - r * 0.75f, apexY)
                close()
            }
            drawPath(path = diamond, color = jewelColor)
        }
    }
}

/**
 * Horizontal preview strip of VIP 1–12 tiered badges for profile privilege cards,
 * visually highlighting the user's current unlocked VIP tier.
 */
@Composable
fun VipTierShowcaseStrip(
    currentVipLevel: Int,
    modifier: Modifier = Modifier
) {
    val allLevels = (1..12).toList()
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vip_tier_showcase_strip"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(allLevels, key = { it }) { level ->
            val isCurrent = level == currentVipLevel
            val isUnlocked = level <= currentVipLevel
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .then(
                        if (isCurrent) {
                            Modifier.border(1.dp, MoltenGoldHighlight, RoundedCornerShape(10.dp))
                        } else {
                            Modifier
                        }
                    )
                    .padding(if (isCurrent) 2.dp else 0.dp)
            ) {
                TieredVipBadge(
                    vipLevel = level,
                    size = VipBadgeSize.Compact,
                    modifier = if (isUnlocked || currentVipLevel == 0) Modifier else Modifier.alpha(0.55f)
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF070E26)
@Composable
private fun VipBadgeTiersPreview() {
    RumivoTheme {
        Column(
            modifier = Modifier
                .background(RoyalNavyBg)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(1, 3, 5, 8, 10, 12).forEach { lvl ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TieredVipBadge(vipLevel = lvl, size = VipBadgeSize.Compact)
                    Spacer(Modifier.width(4.dp))
                    TieredVipBadge(vipLevel = lvl, size = VipBadgeSize.Showcase, showTierTitle = true)
                }
            }
            Spacer(Modifier.height(4.dp))
            VipTierShowcaseStrip(currentVipLevel = 8)
        }
    }
}
