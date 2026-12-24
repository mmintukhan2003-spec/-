package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val digitalId: String = "",
    val displayName: String = "",
    val country: String = "India",
    val accountLanguage: String = "English",
    val avatarUrl: String = "",
    val animatedGifAvatarUrl: String = "",
    val coins: Long = 50_000L,
    val cumulativeRechargeInr: Long = 0L,
    val playedCoinGame: Boolean = false,
    val gamerTag: Boolean = false,
    val accountLevel: Int = 1,
    val vipLevel: Int = 0,
    val vipExpiresAtMs: Long = 0L,
    val activeFrameId: String = "starter_welcome",
    val customNameFrameText: String = "",
    val ownedFrames: List<String> = listOf("starter_welcome"),
    val banned: Boolean = false,
    val role: String = "USER",
    val agencyId: String = "",
    val cpPartnerUid: String = "",
    val cpPartnerName: String = "",
    val cpLevel: Int = 0,
    val firstEntryCompleted: Boolean = false,
    val pkCards: Int = 0,
    val dailyGiftEarnings: Long = 0L,
    val monthlyGiftEarnings: Long = 0L,
    val activeShiftHours: Int = 0,
    val checkInStreak: Int = 0,
    val lastCheckInDate: String = "",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val giftCoinsSent: Long = 0L,
    val entryEffectId: String = "entry_royal_gold",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    /** Effective VIP level respecting strict 7-day expiration for VIP 1. */
    fun effectiveVipLevel(nowMs: Long = System.currentTimeMillis()): Int {
        if (vipLevel == 1 && vipExpiresAtMs > 0L && nowMs > vipExpiresAtMs) {
            return 0
        }
        return vipLevel.coerceIn(0, 12)
    }

    fun hasLevel100Privilege(): Boolean = accountLevel >= 100

    fun hasCustomNameFrameUnlocked(): Boolean =
        cumulativeRechargeInr >= 10_000L || customNameFrameText.isNotBlank()

    fun hasActiveGamerTag(): Boolean =
        gamerTag || (cumulativeRechargeInr >= 15_000L && playedCoinGame)

    fun isFounder(): Boolean = role.equals("SUPER_ADMIN", ignoreCase = true)
}

@Keep
@IgnoreExtraProperties
data class DirectoryProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val digitalId: String = "",
    val displayName: String = "",
    val country: String = "India",
    val accountLanguage: String = "English",
    val avatarUrl: String = "",
    val animatedGifAvatarUrl: String = "",
    val vipLevel: Int = 0,
    val accountLevel: Int = 1,
    val gamerTag: Boolean = false,
    val activeFrameId: String = "starter_welcome",
    val customNameFrameText: String = "",
    val cpPartnerUid: String = "",
    val cpPartnerName: String = "",
    val cpLevel: Int = 0,
    val banned: Boolean = false,
    val role: String = "USER",
    val agencyId: String = "",
    val publicVisible: Boolean = true,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val giftCoinsSent: Long = 0L,
    val dailyGiftEarnings: Long = 0L,
    val monthlyGiftEarnings: Long = 0L,
    val entryEffectId: String = "entry_royal_gold",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isFounder(): Boolean = role.equals("SUPER_ADMIN", ignoreCase = true)
}

@Keep
@IgnoreExtraProperties
data class SeatSlot(
    val seatIndex: Int = 0,
    val occupantUid: String = "",
    val occupantName: String = "",
    val occupantDigitalId: String = "",
    val occupantVipLevel: Int = 0,
    val occupantAccountLevel: Int = 1,
    val occupantFrameId: String = "",
    val occupantCustomNameFrame: String = "",
    val occupantGamerTag: Boolean = false,
    val muted: Boolean = false,
    val locked: Boolean = false,
    val vipOnlySeat: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class VoiceRoom(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val ownerDigitalId: String = "",
    val title: String = "",
    val coverUrl: String = "",
    val officialBoard: Boolean = false,
    val publicRoom: Boolean = true,
    val liveActive: Boolean = false,
    val activeHostOrAdminUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val roomLevel: Int = 1,
    val roomExp: Long = 0L,
    val seatCount: Int = 10,
    val coupleModeEnabled: Boolean = false,
    val themeId: String = "royal_palace",
    val passwordPin: String = "",
    val youtubeTitle: String = "",
    val youtubeUrl: String = "",
    val musicPlaying: Boolean = false,
    val rocketPoolCoins: Long = 0L,
    val rocketTier: Int = 0,
    val rocketActiveUntilMs: Long = 0L,
    val rocketLauncherName: String = "",
    val rocketCaughtUids: List<String> = emptyList(),
    val seats: List<SeatSlot> = emptyList(),
    val micQueueUids: List<String> = emptyList(),
    val listenerCount: Int = 0,
    val pkActive: Boolean = false,
    val pkOpponentName: String = "",
    val pkScoreA: Long = 0L,
    val pkScoreB: Long = 0L,
    val pkEndsAtMs: Long = 0L,
    val pkWinnerLabel: String = "",
    val activeEntryText: String = "",
    val activeEntryUntilMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun maxAdminSlots(): Int = if (roomLevel >= 120) 10 else 5

    fun roomFrameTierTitle(): String = when {
        roomLevel >= 120 -> "Grand Celestial Empire Frame"
        roomLevel >= 60 -> "Sovereign Crown Gold Frame"
        roomLevel >= 20 -> "Imperial Wing Sapphire Frame"
        else -> "Royal Crest Starter Frame"
    }

    fun isRoomCurrentlyLive(): Boolean =
        officialBoard || (liveActive && activeHostOrAdminUids.isNotEmpty())
}

@Keep
@IgnoreExtraProperties
data class RoomMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderVipLevel: Int = 0,
    val senderAccountLevel: Int = 1,
    val senderGamerTag: Boolean = false,
    val originalText: String = "",
    val sourceLanguage: String = "English",
    val imageUri: String = "",
    val voiceTranscript: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GlobalBroadcast(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val receiverName: String = "",
    val giftName: String = "",
    val giftCoins: Long = 0L,
    val roomTitle: String = "",
    val activeBroadcast: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CpProposal(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderDigitalId: String = "",
    val receiverUid: String = "",
    val receiverName: String = "",
    val receiverDigitalId: String = "",
    val participantUids: List<String> = emptyList(),
    val ringName: String = "Royal Promise Ring",
    val ringCostCoins: Long = 500_000L,
    val status: String = "PENDING",
    val expiresAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CpBreakupArchive(
    @DocumentId val id: String = "",
    val pairKey: String = "",
    val participantUids: List<String> = emptyList(),
    val savedLevel: Int = 1,
    val expiresAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InboxMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderDigitalId: String = "",
    val recipientUid: String = "",
    val participantUids: List<String> = emptyList(),
    val category: String = "SYSTEM_RECEIPT",
    val title: String = "",
    val body: String = "",
    val proposalId: String = "",
    val amountInr: Long = 0L,
    val coinsDelta: Long = 0L,
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MomentPost(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorDigitalId: String = "",
    val authorVipLevel: Int = 0,
    val authorAccountLevel: Int = 1,
    val authorGamerTag: Boolean = false,
    val authorFrameId: String = "",
    val caption: String = "",
    val imageUri: String = "",
    val likesCount: Long = 0L,
    val likedByUids: List<String> = emptyList(),
    val publicPost: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgencyHostRecord(
    val hostUid: String = "",
    val hostName: String = "",
    val hostDigitalId: String = "",
    val activeHours: Int = 0,
    val dutyShift: String = "Evening 8PM-11PM",
    val giftCoinTarget: Long = 10_000_000L,
    val giftCoinsAchieved: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class Agency(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val agencyName: String = "",
    val approved: Boolean = false,
    val hostUids: List<String> = emptyList(),
    val hostRecords: List<AgencyHostRecord> = emptyList(),
    val publicListing: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HostRequest(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val hostDigitalId: String = "",
    val requestType: String = "CUSTOM_FRAME",
    val details: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "",
    val ownerUpiId: String = "rumivo.official@upi",
    val ownerMerchantName: String = "RUMIVO Official Entertainment",
    val officialBoardTitle: String = "RUMIVO Official Board",
    val welcomeCoins: Long = 50_000L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformTreasury(
    @DocumentId val id: String = "",
    val totalInrRevenue: Long = 0L,
    val companyRocketVaultCoins: Long = 0L,
    val totalRechargesCount: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowRecord(
    @DocumentId val id: String = "",
    val followerUid: String = "",
    val targetUid: String = "",
    val targetName: String = "",
    val targetDigitalId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUserRecord(
    @DocumentId val id: String = "",
    val blockerUid: String = "",
    val blockedUid: String = "",
    val blockedName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val reporterName: String = "",
    val targetType: String = "USER", // USER, ROOM, MOMENT
    val targetId: String = "",
    val targetName: String = "",
    val reason: String = "HARASSMENT", // SPAM, HARASSMENT, INAPPROPRIATE, SCAM, OTHER
    val details: String = "",
    val status: String = "PENDING", // PENDING, RESOLVED, DISMISSED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RechargeRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val digitalId: String = "",
    val packageId: String = "",
    val packageLabel: String = "",
    val inrAmount: Long = 0L,
    val coins: Long = 0L,
    val utrNumber: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

