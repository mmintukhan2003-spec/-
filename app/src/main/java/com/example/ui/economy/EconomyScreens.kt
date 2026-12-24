package com.example.ui.economy

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CpProposal
import com.example.data.DirectoryProfile
import com.example.data.FrameProduct
import com.example.data.PlatformConfig
import com.example.data.RechargePackage
import com.example.data.RechargeRequest
import com.example.data.RumivoCatalogs
import com.example.data.UserAccount
import androidx.compose.material3.OutlinedTextField
import com.example.payment.RazorpayPaymentBridge
import com.example.ui.RechargeCelebration
import com.example.ui.components.CopyActionChip
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.RoyalBackdrop
import com.example.ui.components.RoyalFramedAvatar
import com.example.ui.components.RoyalGlassCard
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
import com.example.ui.theme.RoyalNavyBg
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextSilverBlue

@Composable
fun RechargeScreen(
    user: UserAccount?,
    platformConfig: PlatformConfig,
    rechargeRequests: List<RechargeRequest> = emptyList(),
    onCompleteRecharge: (RechargePackage) -> Unit,
    onSubmitUtrRequest: (RechargePackage, String) -> Unit = { _, _ -> },
    onPaymentError: (String) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val activity = context as? Activity
    val razorpayReady = remember { RazorpayPaymentBridge.isConfigured() }
    val razorpayTestMode = remember { RazorpayPaymentBridge.isTestMode() }

    var pendingUpiPackage by remember { mutableStateOf<RechargePackage?>(null) }
    var utrInput by remember { mutableStateOf("") }
    var utrError by remember { mutableStateOf<String?>(null) }

    val cumulativeInr = user?.cumulativeRechargeInr ?: 0L
    val vipProgress = (cumulativeInr.toFloat() / 25_000f).coerceIn(0f, 1f)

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
                    .testTag("recharge_screen")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("recharge_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BurnishedGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "RUMIVO Coin Recharge",
                            style = MaterialTheme.typography.headlineMedium,
                            color = BurnishedGold
                        )
                        Text(
                            text = "100% Owner-Direct INR • Instant VIP & Privilege Unlocks",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSilverBlue
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        tint = BurnishedGold,
                        modifier = Modifier.size(26.dp)
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Wallet & Razorpay / Official UPI Banner
                    item {
                        RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Text("Current Coin Balance", style = MaterialTheme.typography.labelMedium, color = TextSilverBlue)
                                    Text(
                                        text = "🪙 ${RumivoCatalogs.formatCoins(user?.coins ?: 0L)}",
                                        style = MaterialTheme.typography.displayMedium,
                                        color = BurnishedGold
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (razorpayReady) Color(0x2222E58B) else Color(0x22F5C542),
                                    border = BorderStroke(1.dp, if (razorpayReady) LiveEmerald else BurnishedGold)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Shield,
                                            contentDescription = null,
                                            tint = if (razorpayReady) LiveEmerald else BurnishedGold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = when {
                                                razorpayReady && razorpayTestMode -> "Razorpay Test Active"
                                                razorpayReady -> "Razorpay Live Checkout"
                                                else -> "Official UPI Direct"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (razorpayReady) LiveEmerald else LightChampagneGold
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RoyalBlueElevated,
                                border = BorderStroke(1.dp, RoyalBlueBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Owner Merchant: ${platformConfig.ownerMerchantName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextIvory
                                        )
                                        Text(
                                            text = "UPI ID: ${platformConfig.ownerUpiId}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = BurnishedGold
                                        )
                                    }
                                    CopyActionChip(
                                        textToCopy = platformConfig.ownerUpiId,
                                        label = "Copy UPI",
                                        copiedMessage = "Owner UPI ${platformConfig.ownerUpiId} copied",
                                        testTag = "copy_owner_upi_button"
                                    )
                                }
                            }
                        }
                    }

                    // Cumulative Privilege Milestone Progress
                    item {
                        RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Cumulative Recharge Milestones", style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                                Text("₹$cumulativeInr / ₹25,000", style = MaterialTheme.typography.labelMedium, color = LightChampagneGold)
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { vipProgress },
                                color = BurnishedGold,
                                trackColor = RoyalBlueElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Spacer(Modifier.height(10.dp))
                            MilestoneRow("₹5,000", "Unlock VIP 6 + VIP 7", cumulativeInr >= 5_000L)
                            MilestoneRow("₹10,000", "Unlock Custom Name Frame", cumulativeInr >= 10_000L)
                            MilestoneRow("₹15,000", "Coin Spin + Glowing GAMER Tag", cumulativeInr >= 15_000L)
                            MilestoneRow("₹25,000", "VIP 12 Supreme + Animated GIF DP", cumulativeInr >= 25_000L)
                        }
                    }

                    // Recharge Packages
                    items(RumivoCatalogs.rechargePackages, key = { it.id }) { pkg ->
                        RoyalGlassCard(
                            goldBorder = pkg.badge.isNotBlank(),
                            onClick = {
                                if (razorpayReady && activity != null) {
                                    RazorpayPaymentBridge.startCheckout(
                                        activity = activity,
                                        pkg = pkg,
                                        user = user,
                                        merchantName = platformConfig.ownerMerchantName
                                    ).onFailure { err ->
                                        onPaymentError(err.localizedMessage ?: "Razorpay could not open. Using UPI fallback.")
                                        pendingUpiPackage = pkg
                                    }
                                } else {
                                    pendingUpiPackage = pkg
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recharge_pkg_${pkg.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "🪙 ${pkg.label}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = BurnishedGold
                                        )
                                        if (pkg.badge.isNotBlank()) {
                                            Surface(
                                                color = ImperialRose,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = pkg.badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextIvory,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (razorpayReady) {
                                            "Pay via Razorpay UPI / Cards / NetBanking"
                                        } else {
                                            "Pay directly to ${platformConfig.ownerUpiId}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSilverBlue
                                    )
                                }
                                Surface(
                                    color = BurnishedGold,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "₹${pkg.inrAmount}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = OnGoldDark,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (rechargeRequests.isNotEmpty()) {
                        item {
                            Text("MY UPI VERIFICATION REQUESTS", style = MaterialTheme.typography.labelMedium, color = LightChampagneGold)
                        }
                        items(rechargeRequests.take(10), key = { it.id }) { req ->
                            val statusColor = when (req.status) {
                                "APPROVED" -> LiveEmerald
                                "REJECTED" -> AlertCrimson
                                else -> BurnishedGold
                            }
                            RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("₹${req.inrAmount} • ${req.packageLabel}", style = MaterialTheme.typography.titleSmall, color = TextIvory)
                                        Text("UTR: ${req.utrNumber}", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = statusColor.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, statusColor)
                                    ) {
                                        Text(
                                            text = req.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

    // UPI Pay & Confirmation Dialog (used when Razorpay key isn't active or as fallback)
    val pkg = pendingUpiPackage
    if (pkg != null) {
        AlertDialog(
            onDismissRequest = { pendingUpiPackage = null },
            containerColor = RoyalNavyBg,
            title = {
                Text(
                    text = "Pay ₹${pkg.inrAmount} via UPI",
                    color = BurnishedGold,
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Send ₹${pkg.inrAmount} to the official merchant UPI below for ${pkg.label}, then tap Confirm Credit.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSilverBlue
                    )
                    Surface(
                        color = RoyalBlueElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BurnishedGold)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(platformConfig.ownerMerchantName, style = MaterialTheme.typography.labelMedium, color = TextIvory)
                                Text(platformConfig.ownerUpiId, style = MaterialTheme.typography.bodySmall, color = BurnishedGold)
                            }
                            CopyActionChip(
                                textToCopy = platformConfig.ownerUpiId,
                                label = "Copy",
                                copiedMessage = "UPI ID copied",
                                testTag = "copy_dialog_upi_button"
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val upiUri = Uri.Builder()
                                .scheme("upi")
                                .authority("pay")
                                .appendQueryParameter("pa", platformConfig.ownerUpiId)
                                .appendQueryParameter("pn", platformConfig.ownerMerchantName)
                                .appendQueryParameter("tn", "RUMIVO ${pkg.label} (${user?.digitalId ?: ""})")
                                .appendQueryParameter("am", pkg.inrAmount.toString())
                                .appendQueryParameter("cu", "INR")
                                .build()
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, upiUri))
                            } catch (_: ActivityNotFoundException) {
                                onPaymentError("No UPI app installed on device. Copy the UPI ID above to pay.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        border = BorderStroke(1.dp, StudioCyan),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open UPI App (GPay / PhonePe / Paytm)", color = StudioCyan)
                    }
                    OutlinedTextField(
                        value = utrInput,
                        onValueChange = {
                            utrInput = it.filter { ch -> ch.isLetterOrDigit() }.take(32)
                            utrError = null
                        },
                        label = { Text("12-Digit UTR / Transaction Ref ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("upi_utr_input")
                    )
                    if (utrError != null) {
                        Text(utrError ?: "", style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
                    }
                    GoldGradientButton(
                        text = "Submit UTR for Verification",
                        onClick = {
                            if (utrInput.trim().length < 6) {
                                utrError = "Enter your valid UPI UTR / Ref ID (min 6 chars)."
                            } else {
                                val chosen = pkg
                                val clean = utrInput.trim()
                                utrInput = ""
                                utrError = null
                                pendingUpiPackage = null
                                onSubmitUtrRequest(chosen, clean)
                            }
                        },
                        testTag = "submit_upi_utr_button"
                    )
                    TextButton(
                        onClick = {
                            val chosen = pkg
                            pendingUpiPackage = null
                            onCompleteRecharge(chosen)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("confirm_upi_credit_button")
                    ) {
                        Text("Test / Instant Sandbox Credit (${pkg.label})", color = TextSilverBlue, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pendingUpiPackage = null }) {
                    Text("Cancel", color = TextSilverBlue)
                }
            }
        )
    }
}

@Composable
private fun MilestoneRow(amount: String, perk: String, unlocked: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 3.dp)
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = if (unlocked) LiveEmerald else TextSilverBlue.copy(alpha = 0.4f),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "$amount — $perk",
            style = MaterialTheme.typography.bodySmall,
            color = if (unlocked) LiveEmerald else TextSilverBlue
        )
    }
}

@Composable
fun RechargeCelebrationDialog(
    celebration: RechargeCelebration,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalNavyBg,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = BurnishedGold)
                Text("Recharge Successful!", color = BurnishedGold, style = MaterialTheme.typography.headlineMedium)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "+${celebration.packageBought.label} credited to your RUMIVO wallet (₹${celebration.packageBought.inrAmount}).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextIvory
                )
                if (celebration.unlockedExtras.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x2222E58B),
                        border = BorderStroke(1.dp, LiveEmerald)
                    ) {
                        Text(
                            text = "Unlocked: ${celebration.unlockedExtras}",
                            style = MaterialTheme.typography.labelLarge,
                            color = LiveEmerald,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            GoldGradientButton(
                text = "Awesome!",
                onClick = onDismiss,
                testTag = "dismiss_recharge_celebration_button"
            )
        }
    )
}

@Composable
fun FrameMallScreen(
    user: UserAccount?,
    onBuyFrame: (FrameProduct, Boolean) -> Unit,
    onEquipFrame: (String) -> Unit,
    onOpenRecharge: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val userCoins = user?.coins ?: 0L
    val ownedFrames = user?.ownedFrames ?: emptyList()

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
                    .testTag("frame_mall_screen")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("frame_mall_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BurnishedGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Royal Frame Mall", style = MaterialTheme.typography.headlineMedium, color = BurnishedGold)
                        Text("7-Day & 30-Day Luxury Avatar Frames", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                    }
                    Surface(
                        color = Color(0x33F5C542),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BurnishedGold),
                        modifier = Modifier.clickable { onOpenRecharge() }
                    ) {
                        Text(
                            text = "🪙 ${RumivoCatalogs.formatCoins(userCoins)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = BurnishedGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(RumivoCatalogs.frameMallProducts, key = { it.id }) { product ->
                        val isOwned = product.id in ownedFrames
                        val isEquipped = user?.activeFrameId == product.id

                        RoyalGlassCard(goldBorder = isEquipped, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.linearGradient(listOf(product.accentColor.copy(alpha = 0.35f), product.secondaryColor.copy(alpha = 0.2f)))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(product.iconEmoji, fontSize = 26.sp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(product.tierName.uppercase(), style = MaterialTheme.typography.labelSmall, color = product.accentColor)
                                    Text(product.title, style = MaterialTheme.typography.titleMedium, color = TextIvory)
                                    Text(
                                        text = if (isEquipped) "Currently Equipped" else if (isOwned) "Owned in Wardrobe" else "Available in Mall",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isEquipped) LiveEmerald else TextSilverBlue
                                    )
                                }
                                Icon(Icons.Default.Storefront, contentDescription = null, tint = product.accentColor)
                            }

                            Spacer(Modifier.height(12.dp))

                            if (isOwned) {
                                GoldGradientButton(
                                    text = if (isEquipped) "Equipped" else "Equip ${product.title}",
                                    enabled = !isEquipped,
                                    onClick = { onEquipFrame(product.id) },
                                    testTag = "equip_frame_${product.id}"
                                )
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            if (userCoins >= product.price7Days) onBuyFrame(product, false) else onOpenRecharge()
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("buy_7d_${product.id}"),
                                        border = BorderStroke(1.dp, product.accentColor),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = "7 Days • ${RumivoCatalogs.formatCoins(product.price7Days)}",
                                            color = product.accentColor,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            if (userCoins >= product.price30Days) onBuyFrame(product, true) else onOpenRecharge()
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("buy_30d_${product.id}"),
                                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = OnGoldDark),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = "30 Days • ${RumivoCatalogs.formatCoins(product.price30Days)}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CpSpaceScreen(
    user: UserAccount?,
    directory: List<DirectoryProfile>,
    cpProposals: List<CpProposal>,
    onSendCpProposal: (DirectoryProfile, String, Long) -> Unit,
    onRespondCpProposal: (CpProposal, Boolean) -> Unit,
    onBreakUpCp: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val ringOptions = remember {
        listOf(
            "Royal Promise Ring" to 500_000L,
            "Twin Sapphire Ring" to 1_000_000L,
            "Imperial Diamond Ring" to 5_000_000L
        )
    }
    var selectedRingIndex by remember { mutableIntStateOf(0) }
    val pendingForMe = remember(cpProposals, user) {
        cpProposals.filter { it.status == "PENDING" && it.receiverUid == user?.userId }
    }
    val candidates = remember(directory, user) {
        directory.filter { it.userId != user?.userId && it.cpPartnerUid.isBlank() }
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
                    .testTag("cp_space_screen")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("cp_space_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BurnishedGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Couple (CP) Space", style = MaterialTheme.typography.headlineMedium, color = ImperialRose)
                        Text("Proposals • Couple Level • 7-Day Breakup Archive", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                    }
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = ImperialRose, modifier = Modifier.size(26.dp))
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Active CP Status Card
                    item {
                        RoyalGlassCard(goldBorder = user?.cpPartnerUid?.isNotBlank() == true, modifier = Modifier.fillMaxWidth()) {
                            if (user?.cpPartnerUid?.isNotBlank() == true) {
                                Text("Active Couple Bond", style = MaterialTheme.typography.labelMedium, color = ImperialRose)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "${user.displayName} 💖 ${user.cpPartnerName}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = BurnishedGold
                                )
                                Text(
                                    text = "Couple Level ${user.cpLevel} • Send CP Gifts in Voice Rooms to level up!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSilverBlue
                                )
                                Spacer(Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = onBreakUpCp,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("breakup_cp_button"),
                                    border = BorderStroke(1.dp, AlertCrimson),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.HeartBroken, contentDescription = null, tint = AlertCrimson)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Break Up CP (Saves Level 7 Days)", color = AlertCrimson)
                                }
                            } else {
                                Text("No Active Couple Bond", style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                                Text(
                                    text = "Choose a luxury CP Ring below and propose to any single user. Unanswered proposals refund 100% after 24 hours.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSilverBlue
                                )
                            }
                        }
                    }

                    // Pending Incoming CP Proposals
                    if (pendingForMe.isNotEmpty()) {
                        item {
                            Text("INCOMING CP PROPOSALS", style = MaterialTheme.typography.labelMedium, color = ImperialRose)
                        }
                        items(pendingForMe, key = { it.id }) { proposal ->
                            RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                                Text("💖 ${proposal.senderName} (ID: ${proposal.senderDigitalId})", style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                                Text("Offered ${proposal.ringName} (${RumivoCatalogs.formatCoins(proposal.ringCostCoins)} Coins)", style = MaterialTheme.typography.bodySmall, color = TextIvory)
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { onRespondCpProposal(proposal, true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald, contentColor = OnGoldDark),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Text("Accept CP")
                                    }
                                    OutlinedButton(
                                        onClick = { onRespondCpProposal(proposal, false) },
                                        border = BorderStroke(1.dp, AlertCrimson),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Text("Decline (Refund)", color = AlertCrimson)
                                    }
                                }
                            }
                        }
                    }

                    // Ring Selector + Candidate Picker
                    if (user?.cpPartnerUid.isNullOrBlank()) {
                        item {
                            RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("1. Select Proposal Ring", style = MaterialTheme.typography.titleMedium, color = BurnishedGold)
                                Spacer(Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ringOptions.forEachIndexed { index, (ringName, cost) ->
                                        FilterChip(
                                            selected = selectedRingIndex == index,
                                            onClick = { selectedRingIndex = index },
                                            label = { Text("💍 $ringName (${RumivoCatalogs.formatCoins(cost)})", fontSize = 12.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ImperialRose,
                                                selectedLabelColor = TextIvory,
                                                containerColor = RoyalBlueElevated,
                                                labelColor = TextSilverBlue
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Text("2. Propose to Available Members", style = MaterialTheme.typography.labelMedium, color = LightChampagneGold)
                        }

                        if (candidates.isEmpty()) {
                            item {
                                RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "No other single members are currently listed in the directory.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSilverBlue,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        } else {
                            items(candidates, key = { it.userId }) { target ->
                                val (ringName, cost) = ringOptions[selectedRingIndex]
                                RoyalGlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        RoyalFramedAvatar(
                                            displayName = target.displayName,
                                            avatarUrl = target.avatarUrl,
                                            animatedGifUrl = target.animatedGifAvatarUrl,
                                            frameId = target.activeFrameId,
                                            customNameFrameText = target.customNameFrameText,
                                            vipLevel = target.vipLevel,
                                            size = 48.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(target.displayName, style = MaterialTheme.typography.titleMedium, color = TextIvory)
                                            Text("ID: ${target.digitalId} • ${target.country}", style = MaterialTheme.typography.bodySmall, color = TextSilverBlue)
                                            UserPrivilegeBadges(target.vipLevel, target.accountLevel, target.gamerTag)
                                        }
                                        Button(
                                            onClick = { onSendCpProposal(target, ringName, cost) },
                                            colors = ButtonDefaults.buttonColors(containerColor = ImperialRose, contentColor = TextIvory),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("Propose")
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
