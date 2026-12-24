package com.example.ui.room

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GiftItem
import com.example.data.RumivoCatalogs
import com.example.data.UserAccount
import com.example.data.VoiceRoom
import com.example.ui.components.GoldGradientButton
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.DeepAntiqueGold
import com.example.ui.theme.ImperialRose
import com.example.ui.theme.LightChampagneGold
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.RoyalBlueElevated
import com.example.ui.theme.RoyalNavyBg
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextSilverBlue

@Composable
fun GiftBoxDialog(
    user: UserAccount?,
    room: VoiceRoom,
    onDismiss: () -> Unit,
    onSendGift: (GiftItem, String) -> Unit,
    onOpenRecharge: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Luxury Gifts (50-50M), 1 = CP Gifts
    val catalog = if (selectedTab == 0) RumivoCatalogs.standardGifts else RumivoCatalogs.cpGifts
    var selectedGift by remember(selectedTab) { mutableStateOf(catalog.first()) }
    val recipientName = if (selectedTab == 1 && user?.cpPartnerName?.isNotBlank() == true) {
        user.cpPartnerName
    } else {
        room.ownerName
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalNavyBg,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Royal Gift Box", color = BurnishedGold, style = MaterialTheme.typography.headlineMedium)
                Text(
                    "🪙 ${RumivoCatalogs.formatCoins(user?.coins ?: 0L)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = LightChampagneGold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Luxury (50–50M)") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BurnishedGold, selectedLabelColor = OnGoldDark)
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("💖 CP Gifts") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ImperialRose, selectedLabelColor = TextIvory)
                    )
                }

                if (selectedTab == 1 && user?.cpPartnerUid.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x33FF5C8D),
                        border = BorderStroke(1.dp, ImperialRose)
                    ) {
                        Text(
                            "CP Gifts require an active Couple (CP) bond. Send a CP Proposal in Inbox or CP Space first!",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextIvory,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                catalog.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { gift ->
                            val isSelected = selectedGift.id == gift.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) Color(0x44F5C542) else RoyalBlueElevated,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (gift.isMegaLuxury) BurnishedGold else if (isSelected) LightChampagneGold else Color.Transparent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedGift = gift }
                                    .testTag("gift_item_${gift.id}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Text(gift.emoji, fontSize = 26.sp)
                                    Spacer(Modifier.height(3.dp))
                                    Text(gift.name, style = MaterialTheme.typography.labelMedium, color = TextIvory, textAlign = TextAlign.Center)
                                    Text(
                                        "🪙 ${RumivoCatalogs.formatCoins(gift.coins)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = BurnishedGold
                                    )
                                    if (gift.isMegaLuxury) {
                                        Text("6s Global Banner", style = MaterialTheme.typography.labelSmall, color = StudioCyan, fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                val userCoins = user?.coins ?: 0L
                val needsMoreCoins = userCoins < selectedGift.coins
                val missingCpBond = selectedTab == 1 && user?.cpPartnerUid.isNullOrBlank()

                Text(
                    "To: $recipientName • Fuels 5-Tier Rocket Pool (15M/75M/99M/130M/150M)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSilverBlue
                )

                if (needsMoreCoins) {
                    Text(
                        text = "Need ${RumivoCatalogs.formatCoins(selectedGift.coins - userCoins)} more coins — tap ₹ Recharge Coins below.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ImperialRose
                    )
                }

                GoldGradientButton(
                    text = when {
                        missingCpBond -> "Active CP Bond Required"
                        needsMoreCoins -> "Insufficient Coins — Recharge"
                        else -> "Send ${selectedGift.emoji} ${selectedGift.name} (${RumivoCatalogs.formatCoins(selectedGift.coins)})"
                    },
                    onClick = {
                        if (needsMoreCoins) onOpenRecharge()
                        else onSendGift(selectedGift, recipientName)
                    },
                    enabled = !missingCpBond,
                    testTag = "confirm_send_gift_button"
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onOpenRecharge) { Text("₹ Recharge Coins", color = BurnishedGold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = TextSilverBlue) }
        }
    )
}

@Composable
fun MegaGiftFullScreenOverlay(
    gift: GiftItem?
) {
    AnimatedVisibility(
        visible = gift != null,
        enter = fadeIn() + scaleIn(initialScale = 0.85f),
        exit = fadeOut() + scaleOut(targetScale = 1.08f)
    ) {
        if (gift != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC04091A))
                    .testTag("mega_gift_animation_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .padding(24.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xEE142A6B), Color(0xEE070E26)))
                        )
                        .border(2.5.dp, Brush.linearGradient(listOf(LightChampagneGold, BurnishedGold, DeepAntiqueGold)), RoundedCornerShape(28.dp))
                        .padding(20.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_mega_gift_palace_1796280667564),
                        contentDescription = "Mega Luxury Gift Animation",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(gift.emoji, fontSize = 44.sp)
                    Text(
                        text = gift.name.uppercase(),
                        style = MaterialTheme.typography.displayMedium,
                        color = BurnishedGold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "🪙 ${RumivoCatalogs.formatCoins(gift.coins)} COINS MEGA LUXURY GIFT",
                        style = MaterialTheme.typography.titleSmall,
                        color = LightChampagneGold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Broadcasting across EVERY active RUMIVO room for 6 seconds!",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioCyan,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
