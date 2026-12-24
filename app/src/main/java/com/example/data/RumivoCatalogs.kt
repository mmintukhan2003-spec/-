package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.DeepAntiqueGold
import com.example.ui.theme.ImperialRose
import com.example.ui.theme.LightChampagneGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.RoyalBlueElevated
import com.example.ui.theme.StudioCyan

data class GiftItem(
    val id: String,
    val name: String,
    val emoji: String,
    val coins: Long,
    val isCpOnly: Boolean = false,
    val isMegaLuxury: Boolean = false,
    val tagline: String = ""
)

data class FrameProduct(
    val id: String,
    val tierName: String,
    val title: String,
    val price7Days: Long,
    val price30Days: Long,
    val accentColor: Color,
    val secondaryColor: Color,
    val iconEmoji: String
)

data class RechargePackage(
    val id: String,
    val inrAmount: Long,
    val coins: Long,
    val label: String,
    val badge: String = ""
)

data class RoomThemeOption(
    val id: String,
    val name: String,
    val primaryColor: Color,
    val accentColor: Color
)

data class SoundboardEffect(
    val id: String,
    val label: String,
    val emoji: String,
    val toneType: Int,
    val durationMs: Int
)

data class LanguageOption(
    val name: String,
    val nativeLabel: String,
    val localeTag: String
)

data class DailyCheckInReward(
    val day: Int,
    val coins: Long,
    val bonusLabel: String
)

data class EntryEffectOption(
    val id: String,
    val name: String,
    val emoji: String,
    val minVipLevel: Int,
    val tagline: String
)

object RumivoCatalogs {

    val countries = listOf(
        "India", "Bangladesh", "United Arab Emirates", "Saudi Arabia",
        "Pakistan", "China", "United States", "United Kingdom",
        "Malaysia", "Indonesia", "Egypt", "Singapore"
    )

    val languages = listOf(
        LanguageOption("English", "English", "en-US"),
        LanguageOption("Bengali", "বাংলা", "bn-IN"),
        LanguageOption("Hindi", "हिन्दी", "hi-IN"),
        LanguageOption("Arabic", "العربية", "ar-SA"),
        LanguageOption("Chinese", "中文", "zh-CN"),
        LanguageOption("Marathi", "मराठी", "mr-IN"),
        LanguageOption("Urdu", "اردو", "ur-PK"),
        LanguageOption("Tamil", "தமிழ்", "ta-IN"),
        LanguageOption("Spanish", "Español", "es-ES")
    )

    val standardGifts = listOf(
        GiftItem("gift_rose", "Golden Rose", "🌹", 50L, tagline = "Classic greeting"),
        GiftItem("gift_mic", "Studio Mic", "🎙️", 250L, tagline = "Crystal voice cheer"),
        GiftItem("gift_bouquet", "Sapphire Bouquet", "💐", 1_000L, tagline = "Warm applause"),
        GiftItem("gift_crown", "Mini Royal Crown", "👑", 5_000L, tagline = "VIP salute"),
        GiftItem("gift_diamond", "Diamond Ring", "💎", 25_000L, tagline = "Sparkling prestige"),
        GiftItem("gift_yacht", "Starlight Yacht", "🛥️", 250_000L, tagline = "Luxury entrance"),
        GiftItem("gift_castle", "Love Castle", "🏰", 1_000_000L, tagline = "Royal fortress"),
        GiftItem("gift_sports_car", "Sports Car", "🏎️", 5_000_000L, isMegaLuxury = true, tagline = "All-Room 6s Banner"),
        GiftItem("gift_dragon", "Golden Dragon", "🐉", 10_000_000L, isMegaLuxury = true, tagline = "All-Room 6s Banner"),
        GiftItem("gift_private_jet", "Private Jet", "✈️", 25_000_000L, isMegaLuxury = true, tagline = "All-Room 6s Banner"),
        GiftItem("gift_royal_palace", "Royal Palace", "🏛️", 50_000_000L, isMegaLuxury = true, tagline = "Supreme All-Room Banner")
    )

    val cpGifts = listOf(
        GiftItem("cp_heart_lock", "Golden Heart Lock", "🔐", 10_000L, isCpOnly = true, tagline = "+1 CP Level"),
        GiftItem("cp_twin_swan", "Twin Sapphire Swans", "🦢", 100_000L, isCpOnly = true, tagline = "+3 CP Levels"),
        GiftItem("cp_eternal_ring", "Eternal Promise Ring", "💍", 500_000L, isCpOnly = true, tagline = "+5 CP Levels"),
        GiftItem("cp_celestial_carriage", "Celestial Couple Carriage", "🎠", 5_000_000L, isCpOnly = true, isMegaLuxury = true, tagline = "+15 CP Levels & Global Banner")
    )

    // 5-Tier Rocket Milestones: 15M, 75M, 99M, 130M, 150M
    val rocketMilestones = listOf(
        15_000_000L,
        75_000_000L,
        99_000_000L,
        130_000_000L,
        150_000_000L
    )

    // Frame Mall exact pricing: Starter 200K/500K, Love 1M/2.5M, Party Fire 5M/12M, Royal Luxury 15M/30M
    val frameMallProducts = listOf(
        FrameProduct(
            id = "frame_starter",
            tierName = "Starter",
            title = "Royal Starter Aura",
            price7Days = 200_000L,
            price30Days = 500_000L,
            accentColor = StudioCyan,
            secondaryColor = BurnishedGold,
            iconEmoji = "✨"
        ),
        FrameProduct(
            id = "frame_love",
            tierName = "Love",
            title = "Imperial Heart Halo",
            price7Days = 1_000_000L,
            price30Days = 2_500_000L,
            accentColor = ImperialRose,
            secondaryColor = LightChampagneGold,
            iconEmoji = "💖"
        ),
        FrameProduct(
            id = "frame_party_fire",
            tierName = "Party Fire",
            title = "Inferno Party Crown",
            price7Days = 5_000_000L,
            price30Days = 12_000_000L,
            accentColor = AlertCrimson,
            secondaryColor = BurnishedGold,
            iconEmoji = "🔥"
        ),
        FrameProduct(
            id = "frame_royal_luxury",
            tierName = "Royal Luxury",
            title = "Sovereign Winged Gold",
            price7Days = 15_000_000L,
            price30Days = 30_000_000L,
            accentColor = BurnishedGold,
            secondaryColor = DeepAntiqueGold,
            iconEmoji = "👑"
        )
    )

    // Owner-Direct INR (₹) Recharge exact packages
    val rechargePackages = listOf(
        RechargePackage("inr_100", 100L, 1_000_000L, "1M Coins"),
        RechargePackage("inr_130", 130L, 2_000_000L, "2M Coins"),
        RechargePackage("inr_180", 180L, 35_000_000L, "35M Coins", badge = "BEST VALUE")
    )

    val roomThemes = listOf(
        RoomThemeOption("royal_palace", "Royal Palace", Color(0xFF0A173E), BurnishedGold),
        RoomThemeOption("sapphire_night", "Sapphire Night", Color(0xFF071330), StudioCyan),
        RoomThemeOption("golden_gala", "Golden Gala", Color(0xFF1A160B), LightChampagneGold),
        RoomThemeOption("crimson_velvet", "Couple Velvet", Color(0xFF210B21), ImperialRose)
    )

    val quickEmojis = listOf("👑", "🔥", "💎", "❤️", "🎉", "👏", "😂", "🚀", "🌹", "🎵", "✨", "🥂")

    val soundboardEffects = listOf(
        SoundboardEffect("applause", "Applause", "👏", android.media.ToneGenerator.TONE_PROP_ACK, 320),
        SoundboardEffect("fanfare", "Royal Fanfare", "🎺", android.media.ToneGenerator.TONE_CDMA_CONFIRM, 450),
        SoundboardEffect("laugh", "Party Laugh", "😂", android.media.ToneGenerator.TONE_PROP_BEEP2, 260),
        SoundboardEffect("drumroll", "Drumroll", "🥁", android.media.ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 400),
        SoundboardEffect("airhorn", "Airhorn", "📣", android.media.ToneGenerator.TONE_SUP_CONFIRM, 420),
        SoundboardEffect("heart", "Heartbeat", "💓", android.media.ToneGenerator.TONE_PROP_PROMPT, 300)
    )

    val curatedYoutubeTracks = listOf(
        "Lofi Royal Lounge Beats" to "https://www.youtube.com/watch?v=jfKfPfyJRdk",
        "Golden Gala Bollywood Acoustic" to "https://www.youtube.com/watch?v=5qap5aO4i9A",
        "Arabic Oud Midnight Chill" to "https://www.youtube.com/watch?v=DWcJFNfaw9c",
        "Bengali Romantic Unplugged" to "https://www.youtube.com/watch?v=rUxyKA_-grg"
    )

    fun formatCoins(coins: Long): String = when {
        coins >= 1_000_000_000L -> String.format("%.2fB", coins / 1_000_000_000.0)
        coins >= 1_000_000L -> {
            val m = coins / 1_000_000.0
            if (m % 1.0 == 0.0) "${m.toLong()}M" else String.format("%.1fM", m)
        }
        coins >= 1_000L -> {
            val k = coins / 1_000.0
            if (k % 1.0 == 0.0) "${k.toLong()}K" else String.format("%.1fK", k)
        }
        else -> coins.toString()
    }

    fun frameColorForId(frameId: String): Color = when {
        frameId.contains("lv100") || frameId.contains("royal_luxury") || frameId.contains("golden_rocket") -> BurnishedGold
        frameId.contains("custom_name") -> LightChampagneGold
        frameId.contains("love") -> ImperialRose
        frameId.contains("party_fire") -> AlertCrimson
        frameId.contains("rocket") -> LiveEmerald
        frameId.contains("starter") -> StudioCyan
        else -> RoyalBlueElevated
    }

    fun frameDisplayName(frameId: String, customText: String = ""): String = when (frameId) {
        "custom_name" -> if (customText.isNotBlank()) "Custom: $customText" else "Custom Name Frame"
        "frame_lv100" -> "Lv.100 Legend Frame"
        "frame_golden_rocket" -> "150M Golden Rocket Frame"
        "frame_rocket_id_3d" -> "Rocket ID Frame (3d)"
        "frame_cd_entry_3d" -> "Rocket CD/Entry Frame (3d)"
        "frame_starter" -> "Royal Starter Aura"
        "frame_love" -> "Imperial Heart Halo"
        "frame_party_fire" -> "Inferno Party Crown"
        "frame_royal_luxury" -> "Sovereign Winged Gold"
        "starter_welcome" -> "3-Day Welcome Starter Frame"
        else -> "Royal Aura Frame"
    }

    val dailyCheckInRewards = listOf(
        DailyCheckInReward(1, 5_000L, "Starter Boost"),
        DailyCheckInReward(2, 10_000L, "Daily Spark"),
        DailyCheckInReward(3, 15_000L, "Loyal Guest"),
        DailyCheckInReward(4, 25_000L, "Royal Streak"),
        DailyCheckInReward(5, 40_000L, "Crown Bonus"),
        DailyCheckInReward(6, 60_000L, "VIP Warmup"),
        DailyCheckInReward(7, 100_000L, "Grand 7-Day Chest + PK Card")
    )

    val entryEffects = listOf(
        EntryEffectOption("entry_royal_gold", "Royal Gold Carpet", "👑", 0, "Default golden entrance wave"),
        EntryEffectOption("entry_sapphire_wings", "Sapphire Wings", "🪽", 1, "Shining sapphire feather arrival"),
        EntryEffectOption("entry_flame_chariot", "Flame Chariot", "🔥", 4, "Blazing golden throne announcement"),
        EntryEffectOption("entry_dragon_gate", "Imperial Dragon", "🐉", 8, "Majestic dragon aura entry banner"),
        EntryEffectOption("entry_celestial_jet", "Celestial Jet", "✈️", 12, "Supreme VIP 12 palace takeover")
    )

    val reportReasons = listOf(
        "HARASSMENT" to "Harassment or bullying",
        "SPAM" to "Spam or unwanted ads",
        "INAPPROPRIATE" to "Inappropriate content",
        "SCAM" to "Scam or payment fraud",
        "OTHER" to "Other safety concern"
    )
}

