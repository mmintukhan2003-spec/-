package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class RoomAndEconomyRepository(
    private val db: FirebaseFirestore,
    private val socialRepo: UserAndSocialRepository,
    private val auth: FirebaseAuth = Firebase.auth
) {

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    private fun isOwnerOrAdmin(): Boolean =
        auth.currentUser?.email.equals("mmintukhan2003@gmail.com", ignoreCase = true)

    private fun buildDefaultSeats(count: Int, isOfficial: Boolean): List<Map<String, Any>> {
        val clamped = when {
            count >= 21 -> 21
            count >= 15 -> 15
            else -> 10
        }
        return (0 until clamped).map { idx ->
            mapOf(
                "seatIndex" to idx,
                "occupantUid" to "",
                "occupantName" to "",
                "occupantDigitalId" to "",
                "occupantVipLevel" to 0,
                "occupantAccountLevel" to 1,
                "occupantFrameId" to "",
                "occupantCustomNameFrame" to "",
                "occupantGamerTag" to false,
                "muted" to false,
                "locked" to false,
                "vipOnlySeat" to (isOfficial && idx < 2)
            )
        }
    }

    private fun SeatSlot.toMap(): Map<String, Any> = mapOf(
        "seatIndex" to seatIndex,
        "occupantUid" to occupantUid,
        "occupantName" to occupantName,
        "occupantDigitalId" to occupantDigitalId,
        "occupantVipLevel" to occupantVipLevel,
        "occupantAccountLevel" to occupantAccountLevel,
        "occupantFrameId" to occupantFrameId,
        "occupantCustomNameFrame" to occupantCustomNameFrame,
        "occupantGamerTag" to occupantGamerTag,
        "muted" to muted,
        "locked" to locked,
        "vipOnlySeat" to vipOnlySeat
    )

    suspend fun ensurePlatformDefaults() {
        try {
            requireUserId()
        } catch (_: Exception) {
            return
        }
        try {
            val configRef = db.collection("platformConfig").document("public")
            val configSnap = configRef.get().await()
            if (!configSnap.exists()) {
                configRef.set(
                    mapOf(
                        "ownerUpiId" to "rumivo.official@upi",
                        "ownerMerchantName" to "RUMIVO Official Entertainment",
                        "officialBoardTitle" to "RUMIVO Official Board",
                        "welcomeCoins" to 50_000L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
        try {
            val ledgerRef = db.collection("platformLedger").document("treasury")
            val ledgerSnap = ledgerRef.get().await()
            if (!ledgerSnap.exists()) {
                ledgerRef.set(
                    mapOf(
                        "totalInrRevenue" to 0L,
                        "companyRocketVaultCoins" to 0L,
                        "totalRechargesCount" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    suspend fun ensureOfficialBoardRoom(owner: UserAccount) {
        val uid = try {
            requireUserId()
        } catch (_: Exception) {
            return
        }
        val docRef = db.collection("rooms").document("official_board")
        try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "ownerUid" to uid,
                        "ownerName" to owner.displayName.ifBlank { "RUMIVO Official" }.take(60),
                        "ownerDigitalId" to owner.digitalId.ifBlank { "RM-OFFICIAL" }.take(24),
                        "title" to "RUMIVO Official Board",
                        "officialBoard" to true,
                        "publicRoom" to true,
                        "liveActive" to true,
                        "activeHostOrAdminUids" to listOf(uid),
                        "adminUids" to emptyList<String>(),
                        "roomLevel" to 120,
                        "roomExp" to 30_000_000L,
                        "seatCount" to 10,
                        "coupleModeEnabled" to false,
                        "themeId" to "royal_palace",
                        "passwordPin" to "",
                        "youtubeTitle" to "Lofi Royal Lounge Beats",
                        "youtubeUrl" to "https://www.youtube.com/watch?v=jfKfPfyJRdk",
                        "musicPlaying" to false,
                        "rocketPoolCoins" to 0L,
                        "rocketTier" to 0,
                        "rocketActiveUntilMs" to 0L,
                        "rocketLauncherName" to "",
                        "rocketCaughtUids" to emptyList<String>(),
                        "seats" to buildDefaultSeats(10, isOfficial = true),
                        "micQueueUids" to emptyList<String>(),
                        "listenerCount" to 1,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    fun observeRooms(): Flow<List<VoiceRoom>> = flow {
        val uid = requireUserId()
        val publicFlow = db.collection("rooms")
            .whereEqualTo("publicRoom", true)
            .snapshots()
            .map { snap -> snap.toObjects(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        val ownedFlow = db.collection("rooms")
            .whereEqualTo("ownerUid", uid)
            .snapshots()
            .map { snap -> snap.toObjects(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

        emitAll(
            combine(publicFlow, ownedFlow) { pubList, ownedList ->
                (pubList + ownedList)
                    .distinctBy { it.id }
                    .sortedWith(
                        compareByDescending<VoiceRoom> { it.officialBoard }
                            .thenByDescending { it.isRoomCurrentlyLive() }
                            .thenByDescending { it.listenerCount }
                    )
            }.catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "rooms")
                throw error
            }
        )
    }

    fun observeRoom(roomId: String): Flow<VoiceRoom?> = flow {
        requireUserId()
        val path = "rooms/$roomId"
        emitAll(
            db.collection("rooms").document(roomId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeRoomMessages(roomId: String): Flow<List<RoomMessage>> = flow {
        requireUserId()
        val path = "rooms/$roomId/messages"
        emitAll(
            db.collection("rooms").document(roomId).collection("messages")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                        .takeLast(80)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeGlobalBroadcasts(): Flow<List<GlobalBroadcast>> = flow {
        requireUserId()
        emitAll(
            db.collection("globalBroadcasts")
                .whereEqualTo("activeBroadcast", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GlobalBroadcast::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "globalBroadcasts")
                    throw error
                }
        )
    }

    fun observePlatformConfig(): Flow<PlatformConfig> = flow {
        requireUserId()
        emitAll(
            db.collection("platformConfig").document("public")
                .snapshots()
                .map { snap ->
                    snap.toObject(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PlatformConfig()
                }
                .catch { emit(PlatformConfig()) }
        )
    }

    fun observePlatformTreasury(): Flow<PlatformTreasury> = flow {
        requireUserId()
        if (!isOwnerOrAdmin()) {
            emit(PlatformTreasury())
            return@flow
        }
        emitAll(
            db.collection("platformLedger").document("treasury")
                .snapshots()
                .map { snap ->
                    snap.toObject(PlatformTreasury::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PlatformTreasury()
                }
                .catch { emit(PlatformTreasury()) }
        )
    }

    fun observeAgencies(): Flow<List<Agency>> = flow {
        requireUserId()
        emitAll(
            db.collection("agencies")
                .whereEqualTo("publicListing", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Agency::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { emit(emptyList()) }
        )
    }

    fun observeHostRequests(isAdmin: Boolean): Flow<List<HostRequest>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("hostRequests")
        } else {
            db.collection("hostRequests").whereEqualTo("hostUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(HostRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun createVoiceRoom(
        owner: UserAccount,
        title: String,
        seatCount: Int,
        publicRoom: Boolean,
        pin: String
    ): Result<VoiceRoom> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Room title is required."))
        val clampedSeats = when {
            seatCount >= 21 -> 21
            seatCount >= 15 -> 15
            else -> 10
        }
        val cleanPin = pin.filter { it.isDigit() }.take(6)
        val docRef = db.collection("rooms").document()
        return try {
            val seats = buildDefaultSeats(clampedSeats, isOfficial = false)
            val payload = mapOf(
                "ownerUid" to uid,
                "ownerName" to owner.displayName.ifBlank { "Royal Host" }.take(60),
                "ownerDigitalId" to owner.digitalId.ifBlank { "RM-000001" }.take(24),
                "title" to cleanTitle,
                "officialBoard" to false,
                "publicRoom" to publicRoom,
                "liveActive" to true,
                "activeHostOrAdminUids" to listOf(uid),
                "adminUids" to emptyList<String>(),
                "roomLevel" to 1,
                "roomExp" to 0L,
                "seatCount" to clampedSeats,
                "coupleModeEnabled" to false,
                "themeId" to "royal_palace",
                "passwordPin" to cleanPin,
                "youtubeTitle" to "Lofi Royal Lounge Beats",
                "youtubeUrl" to "https://www.youtube.com/watch?v=jfKfPfyJRdk",
                "musicPlaying" to false,
                "rocketPoolCoins" to 0L,
                "rocketTier" to 0,
                "rocketActiveUntilMs" to 0L,
                "rocketLauncherName" to "",
                "rocketCaughtUids" to emptyList<String>(),
                "seats" to seats,
                "micQueueUids" to emptyList<String>(),
                "listenerCount" to 1,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val created = docRef.get().await().toObject(
                VoiceRoom::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: VoiceRoom(
                id = docRef.id,
                ownerUid = uid,
                ownerName = owner.displayName,
                ownerDigitalId = owner.digitalId,
                title = cleanTitle,
                publicRoom = publicRoom,
                liveActive = true,
                activeHostOrAdminUids = listOf(uid),
                seatCount = clampedSeats,
                passwordPin = cleanPin,
                listenerCount = 1
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun enterRoom(room: VoiceRoom, user: UserAccount) {
        val uid = user.userId.ifBlank { return }
        val roomRef = db.collection("rooms").document(room.id)
        try {
            val isHostOrAdmin = room.ownerUid == uid || uid in room.adminUids
            val updates = mutableMapOf<String, Any>(
                "listenerCount" to (room.listenerCount + 1).coerceAtLeast(1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isHostOrAdmin) {
                val hosts = (room.activeHostOrAdminUids + uid).distinct().take(15)
                updates["activeHostOrAdminUids"] = hosts
                updates["liveActive"] = true
            }
            val isFounder = user.isFounder() || isOwnerOrAdmin()
            val vip = user.effectiveVipLevel()
            val nowMs = System.currentTimeMillis()
            if (isFounder) {
                val ownerName = user.displayName.ifBlank { "Owner" }.take(32)
                updates["activeEntryText"] = "👑 WELCOME OWNER • $ownerName has arrived!".take(140)
                updates["activeEntryUntilMs"] = nowMs + 10_000L
            } else if (vip >= 1 || user.hasLevel100Privilege()) {
                val effect = RumivoCatalogs.entryEffects.firstOrNull { it.id == user.entryEffectId }
                    ?: RumivoCatalogs.entryEffects.first()
                val titleBadge = if (user.hasLevel100Privilege()) "Lv.100 Legend" else "VIP $vip"
                updates["activeEntryText"] = "${effect.emoji} $titleBadge ${user.displayName} arrived on ${effect.name}!".take(140)
                updates["activeEntryUntilMs"] = nowMs + 5_000L
            }
            roomRef.update(updates).await()
            if (isFounder && nowMs > room.activeEntryUntilMs) {
                val ownerName = user.displayName.ifBlank { "Owner" }.take(60)
                val greetingPayload = mapOf(
                    "roomId" to room.id,
                    "senderUid" to uid,
                    "senderName" to ownerName,
                    "senderVipLevel" to vip.coerceIn(0, 12),
                    "senderAccountLevel" to user.accountLevel.coerceIn(1, 500),
                    "senderGamerTag" to user.hasActiveGamerTag(),
                    "originalText" to "👑 Owner ($ownerName) is now online in this room!",
                    "sourceLanguage" to user.accountLanguage.ifBlank { "English" }.take(40),
                    "imageUri" to "",
                    "voiceTranscript" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                roomRef.collection("messages").document().set(greetingPayload).await()
            }
        } catch (_: Exception) {
        }
    }

    suspend fun leaveRoom(room: VoiceRoom, user: UserAccount) {
        val uid = user.userId.ifBlank { return }
        val roomRef = db.collection("rooms").document(room.id)
        try {
            val updatedSeats = room.seats.map { slot ->
                if (slot.occupantUid == uid) slot.copy(
                    occupantUid = "",
                    occupantName = "",
                    occupantDigitalId = "",
                    occupantVipLevel = 0,
                    occupantAccountLevel = 1,
                    occupantFrameId = "",
                    occupantCustomNameFrame = "",
                    occupantGamerTag = false,
                    muted = false
                ) else slot
            }.map { it.toMap() }
            val updatedQueue = room.micQueueUids.filterNot { it == uid }
            val updates = mutableMapOf<String, Any>(
                "seats" to updatedSeats,
                "micQueueUids" to updatedQueue,
                "listenerCount" to (room.listenerCount - 1).coerceAtLeast(if (room.officialBoard) 1 else 0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (uid in room.activeHostOrAdminUids) {
                val nextHosts = room.activeHostOrAdminUids.filterNot { it == uid }
                updates["activeHostOrAdminUids"] = nextHosts
                updates["liveActive"] = room.officialBoard || nextHosts.isNotEmpty()
            }
            roomRef.update(updates).await()
        } catch (_: Exception) {
        }
    }

    suspend fun tapSeat(room: VoiceRoom, user: UserAccount, seatIndex: Int): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val seats = (0 until room.seatCount).map { idx ->
            room.seats.firstOrNull { it.seatIndex == idx } ?: SeatSlot(
                seatIndex = idx,
                vipOnlySeat = room.officialBoard && idx < 2
            )
        }.toMutableList()

        val target = seats.getOrNull(seatIndex) ?: return Result.failure(IllegalArgumentException("Seat unavailable."))
        val isManager = room.ownerUid == uid || uid in room.adminUids || isOwnerOrAdmin()

        if (target.occupantUid == uid) {
            // Leave seat when already seated
            seats[seatIndex] = target.copy(
                occupantUid = "",
                occupantName = "",
                occupantDigitalId = "",
                occupantVipLevel = 0,
                occupantAccountLevel = 1,
                occupantFrameId = "",
                occupantCustomNameFrame = "",
                occupantGamerTag = false,
                muted = false
            )
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "seats" to seats.map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            return Result.success("Stepped down from Seat #${seatIndex + 1}.")
        }

        if (target.locked && !isManager) {
            return Result.failure(IllegalStateException("Seat #${seatIndex + 1} is locked by room host."))
        }
        if (target.vipOnlySeat && user.accountLevel < 100 && !isManager) {
            return Result.failure(IllegalStateException("Official Board VIP Seat requires Account Lv.100!"))
        }
        if (target.occupantUid.isNotBlank()) {
            return if (isManager) {
                seats[seatIndex] = target.copy(muted = !target.muted)
                db.collection("rooms").document(room.id).update(
                    mapOf(
                        "seats" to seats.map { it.toMap() },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(if (seats[seatIndex].muted) "Muted ${target.occupantName}" else "Unmuted ${target.occupantName}")
            } else {
                Result.failure(IllegalStateException("Seat #${seatIndex + 1} is occupied by ${target.occupantName}."))
            }
        }

        // Vacate any other seat held by user first
        for (i in seats.indices) {
            if (seats[i].occupantUid == uid) {
                seats[i] = seats[i].copy(
                    occupantUid = "",
                    occupantName = "",
                    occupantDigitalId = "",
                    occupantVipLevel = 0,
                    occupantAccountLevel = 1,
                    occupantFrameId = "",
                    occupantCustomNameFrame = "",
                    occupantGamerTag = false,
                    muted = false
                )
            }
        }

        seats[seatIndex] = target.copy(
            occupantUid = uid,
            occupantName = user.displayName.ifBlank { "Royal Guest" }.take(60),
            occupantDigitalId = user.digitalId.ifBlank { "RM-000001" }.take(24),
            occupantVipLevel = user.effectiveVipLevel(),
            occupantAccountLevel = user.accountLevel,
            occupantFrameId = user.activeFrameId,
            occupantCustomNameFrame = user.customNameFrameText,
            occupantGamerTag = user.hasActiveGamerTag(),
            muted = false
        )

        db.collection("rooms").document(room.id).update(
            mapOf(
                "seats" to seats.map { it.toMap() },
                "micQueueUids" to room.micQueueUids.filterNot { it == uid },
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        return Result.success("Seated on Mic #${seatIndex + 1}!")
    }

    suspend fun toggleSeatMicMute(room: VoiceRoom, uid: String, muted: Boolean) {
        val updatedSeats = room.seats.map { slot ->
            if (slot.occupantUid == uid) slot.copy(muted = muted) else slot
        }
        try {
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "seats" to updatedSeats.map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun toggleMicQueue(room: VoiceRoom, user: UserAccount): Result<Boolean> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val inQueue = uid in room.micQueueUids
        val next = if (inQueue) room.micQueueUids.filterNot { it == uid } else (room.micQueueUids + uid).distinct().take(30)
        return try {
            db.collection("rooms").document(room.id).update(
                mapOf("micQueueUids" to next, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(!inQueue)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateRoomSettings(
        room: VoiceRoom,
        seatCount: Int,
        coupleMode: Boolean,
        publicRoom: Boolean,
        themeId: String,
        pin: String,
        youtubeTitle: String,
        youtubeUrl: String,
        musicPlaying: Boolean
    ): Result<Unit> {
        val clamped = when {
            seatCount >= 21 -> 21
            seatCount >= 15 -> 15
            else -> 10
        }
        val nextSeats = (0 until clamped).map { idx ->
            room.seats.firstOrNull { it.seatIndex == idx } ?: SeatSlot(
                seatIndex = idx,
                vipOnlySeat = room.officialBoard && idx < 2
            )
        }
        return try {
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "seatCount" to clamped,
                    "coupleModeEnabled" to coupleMode,
                    "publicRoom" to publicRoom,
                    "themeId" to themeId.take(40),
                    "passwordPin" to pin.filter { it.isDigit() }.take(12),
                    "youtubeTitle" to youtubeTitle.trim().take(120),
                    "youtubeUrl" to youtubeUrl.trim().take(300),
                    "musicPlaying" to musicPlaying,
                    "seats" to nextSeats.map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/${room.id}")
            Result.failure(e)
        }
    }

    suspend fun updateRoomIdentity(
        room: VoiceRoom,
        title: String,
        coverUrl: String
    ): Result<Unit> {
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Room name cannot be empty."))
        return try {
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "title" to cleanTitle,
                    "coverUrl" to coverUrl.trim().take(600),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/${room.id}")
            Result.failure(e)
        }
    }

    suspend fun manageRoomAdmin(room: VoiceRoom, targetUid: String, add: Boolean): Result<String> {
        val maxAdmins = room.maxAdminSlots()
        val next = if (add) {
            if (targetUid in room.adminUids) return Result.success("User is already a Room Admin.")
            if (room.adminUids.size >= maxAdmins) {
                return Result.failure(IllegalStateException("Admin limit reached (${room.adminUids.size}/$maxAdmins)."))
            }
            room.adminUids + targetUid
        } else {
            room.adminUids.filterNot { it == targetUid }
        }
        return try {
            db.collection("rooms").document(room.id).update(
                mapOf("adminUids" to next, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(if (add) "Room Admin added (${next.size}/$maxAdmins)." else "Room Admin removed.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendRoomMessage(
        room: VoiceRoom,
        user: UserAccount,
        text: String,
        imageUri: String = "",
        voiceTranscript: Boolean = false
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanText = text.trim().ifBlank { if (imageUri.isNotBlank()) "📷 Shared a photo" else "" }.take(500)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty."))
        val docRef = db.collection("rooms").document(room.id).collection("messages").document()
        return try {
            val payload = mutableMapOf<String, Any>(
                "roomId" to room.id,
                "senderUid" to uid,
                "senderName" to user.displayName.ifBlank { "Royal Guest" }.take(60),
                "senderVipLevel" to user.effectiveVipLevel(),
                "senderAccountLevel" to user.accountLevel.coerceIn(1, 500),
                "senderGamerTag" to user.hasActiveGamerTag(),
                "originalText" to cleanText,
                "sourceLanguage" to user.accountLanguage.ifBlank { "English" }.take(40),
                "voiceTranscript" to voiceTranscript,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (imageUri.isNotBlank()) payload["imageUri"] = imageUri.take(600)
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendGift(
        room: VoiceRoom,
        sender: UserAccount,
        gift: GiftItem,
        receiverName: String
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (sender.coins < gift.coins) {
            return Result.failure(IllegalStateException("Insufficient coins (${RumivoCatalogs.formatCoins(gift.coins)} needed)."))
        }
        if (gift.isCpOnly && sender.cpPartnerUid.isBlank()) {
            return Result.failure(IllegalStateException("Pair a CP Partner first in CP Space to send CP Gifts!"))
        }

        return try {
            val newSenderCoins = sender.coins - gift.coins
            val cpGain = when {
                !gift.isCpOnly -> 0
                gift.coins >= 5_000_000L -> 15
                gift.coins >= 500_000L -> 5
                gift.coins >= 100_000L -> 3
                else -> 1
            }
            val newSentTotal = sender.giftCoinsSent + gift.coins
            val computedAccountLevel = (1 + (newSentTotal / 250_000L).toInt()).coerceAtMost(500)
            val newAccountLevel = maxOf(sender.accountLevel, computedAccountLevel).coerceAtMost(500)
            val leveledUpAccount = newAccountLevel > sender.accountLevel
            val senderUpdates = mutableMapOf<String, Any>(
                "coins" to newSenderCoins,
                "accountLevel" to newAccountLevel,
                "giftCoinsSent" to newSentTotal,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cpGain > 0) {
                senderUpdates["cpLevel"] = (sender.cpLevel + cpGain).coerceAtMost(200)
            }
            db.collection("users").document(uid).update(senderUpdates).await()
            try {
                db.collection("directory").document(uid).update(
                    mapOf(
                        "giftCoinsSent" to newSentTotal,
                        "accountLevel" to newAccountLevel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
            }

            val newExp = room.roomExp + gift.coins
            val newRoomLevel = (1 + (newExp / 250_000L).toInt()).coerceIn(room.roomLevel, 500)
            val leveledUpRoom = newRoomLevel > room.roomLevel
            val newPool = room.rocketPoolCoins + gift.coins
            val milestones = RumivoCatalogs.rocketMilestones
            val nextTier = milestones.count { newPool >= it }.coerceIn(0, 5)
            val crossedTier = nextTier > room.rocketTier

            val roomUpdates = mutableMapOf<String, Any>(
                "roomExp" to newExp,
                "roomLevel" to newRoomLevel,
                "rocketPoolCoins" to newPool,
                "rocketTier" to nextTier,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (room.pkActive && System.currentTimeMillis() < room.pkEndsAtMs) {
                roomUpdates["pkScoreA"] = room.pkScoreA + gift.coins
            }
            var vaultDelta = 0L
            if (crossedTier) {
                val threshold = milestones[nextTier - 1]
                vaultDelta = (threshold * 0.25).toLong()
                roomUpdates["rocketActiveUntilMs"] = System.currentTimeMillis() + 20_000L
                roomUpdates["rocketLauncherName"] = sender.displayName.take(60)
                roomUpdates["rocketCaughtUids"] = emptyList<String>()
            }
            db.collection("rooms").document(room.id).update(roomUpdates).await()

            if (vaultDelta > 0L) {
                creditTreasury(inrDelta = 0L, rocketVaultCoinsDelta = vaultDelta, rechargesDelta = 0L)
            }

            if (gift.isMegaLuxury || gift.coins >= 5_000_000L) {
                db.collection("globalBroadcasts").document().set(
                    mapOf(
                        "senderUid" to uid,
                        "senderName" to sender.displayName.ifBlank { "Royal VIP" }.take(60),
                        "receiverName" to receiverName.ifBlank { room.ownerName }.take(60),
                        "giftName" to gift.name.take(60),
                        "giftCoins" to gift.coins,
                        "roomTitle" to room.title.take(80),
                        "activeBroadcast" to true,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            sendRoomMessage(
                room = room,
                user = sender,
                text = "Sent ${gift.emoji} ${gift.name} (${RumivoCatalogs.formatCoins(gift.coins)} Coins) to $receiverName!"
            )

            val rocketNote = if (crossedTier) " 🚀 TIER $nextTier ROCKET LAUNCHED (20s Catch Window)!" else ""
            val accountLvNote = if (leveledUpAccount) " 🎉 Account Lv.$newAccountLevel!" else ""
            val roomLvNote = if (leveledUpRoom) " 🏰 Room Lv.$newRoomLevel!" else ""
            Result.success("Sent ${gift.emoji} ${gift.name}!$accountLvNote$roomLvNote$rocketNote")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/${room.id}")
            Result.failure(e)
        }
    }

    suspend fun catchRocket(room: VoiceRoom, user: UserAccount): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val nowMs = System.currentTimeMillis()
        if (room.rocketActiveUntilMs <= nowMs) {
            return Result.failure(IllegalStateException("20-second Rocket Catch Window has ended."))
        }
        if (uid in room.rocketCaughtUids) {
            return Result.failure(IllegalStateException("You already caught this Rocket!"))
        }

        val tier = room.rocketTier.coerceIn(1, 5)
        val rewardCoins = when (tier) {
            1 -> 125_000L
            2 -> 400_000L
            3 -> 750_000L
            4 -> 1_200_000L
            else -> 2_500_000L
        }
        val grantedFrame = if (tier >= 5) "frame_golden_rocket" else "frame_rocket_id_3d"
        val frames = (user.ownedFrames + grantedFrame).distinct().take(60)
        val pkDelta = if (tier >= 3) 1 else 0

        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to (user.coins + rewardCoins),
                    "ownedFrames" to frames,
                    "pkCards" to (user.pkCards + pkDelta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val caught = (room.rocketCaughtUids + uid).distinct().take(200)
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "rocketCaughtUids" to caught,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val frameLabel = RumivoCatalogs.frameDisplayName(grantedFrame)
            Result.success("🚀 Caught Tier-$tier Rocket! +${RumivoCatalogs.formatCoins(rewardCoins)} Coins + $frameLabel!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun buyFrame(user: UserAccount, product: FrameProduct, is30Days: Boolean): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val price = if (is30Days) product.price30Days else product.price7Days
        if (user.coins < price) {
            return Result.failure(IllegalStateException("Need ${RumivoCatalogs.formatCoins(price)} Coins for ${product.title}."))
        }
        val frames = (user.ownedFrames + product.id).distinct().take(60)
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to (user.coins - price),
                    "ownedFrames" to frames,
                    "activeFrameId" to product.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("directory").document(uid).update(
                mapOf("activeFrameId" to product.id, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun completeInrRecharge(
        user: UserAccount,
        pkg: RechargePackage,
        paymentReference: String = ""
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val newCoins = user.coins + pkg.coins
            val newCumulativeInr = user.cumulativeRechargeInr + pkg.inrAmount
            val unlockedCustomFrame = newCumulativeInr >= 10_000L
            val unlockedGamerTag = newCumulativeInr >= 15_000L && user.playedCoinGame

            val frames = user.ownedFrames.toMutableList()
            var customText = user.customNameFrameText
            if (unlockedCustomFrame) {
                if ("custom_name" !in frames) frames.add("custom_name")
                if (customText.isBlank()) customText = user.displayName.take(24)
            }

            var newVipLevel = user.effectiveVipLevel()
            var newVipExpiresMs = user.vipExpiresAtMs
            val targetVip = when {
                newCumulativeInr >= 50_000L -> 12
                newCumulativeInr >= 25_000L -> 9
                newCumulativeInr >= 15_000L -> 6
                newCumulativeInr >= 5_000L -> 3
                newCumulativeInr >= 1_000L -> 2
                else -> 1
            }
            if (targetVip > newVipLevel) {
                newVipLevel = targetVip
                newVipExpiresMs = if (newVipLevel == 1) {
                    System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L
                } else {
                    System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L
                }
            }

            val vipTierFrameId = when {
                newVipLevel >= 9 -> "frame_royal_luxury"
                newVipLevel >= 6 -> "frame_party_fire"
                newVipLevel >= 3 -> "frame_love"
                newVipLevel >= 1 -> "frame_starter"
                else -> ""
            }
            var grantedVipFrameName = ""
            var nextActiveFrameId = user.activeFrameId
            if (vipTierFrameId.isNotBlank() && vipTierFrameId !in frames) {
                frames.add(vipTierFrameId)
                nextActiveFrameId = vipTierFrameId
                grantedVipFrameName = RumivoCatalogs.frameDisplayName(vipTierFrameId)
            }

            val finalGamerTag = user.gamerTag || unlockedGamerTag
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "cumulativeRechargeInr" to newCumulativeInr,
                    "vipLevel" to newVipLevel,
                    "vipExpiresAtMs" to newVipExpiresMs,
                    "gamerTag" to finalGamerTag,
                    "activeFrameId" to nextActiveFrameId,
                    "ownedFrames" to frames.distinct().take(60),
                    "customNameFrameText" to customText,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("directory").document(uid).update(
                mapOf(
                    "vipLevel" to newVipLevel,
                    "gamerTag" to finalGamerTag,
                    "activeFrameId" to nextActiveFrameId,
                    "customNameFrameText" to customText,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            creditTreasury(inrDelta = pkg.inrAmount, rocketVaultCoinsDelta = 0L, rechargesDelta = 1L)

            val extrasList = buildList {
                if (paymentReference.isNotBlank()) add("Razorpay ID: $paymentReference")
                if (grantedVipFrameName.isNotBlank()) add("VIP Frame Unlocked: $grantedVipFrameName!")
                if (unlockedCustomFrame && !user.hasCustomNameFrameUnlocked()) add("₹10,000 Custom Name Frame Unlocked!")
                if (unlockedGamerTag && !user.gamerTag) add("Glowing GAMER Tag Unlocked!")
                if (newVipLevel == 1) add("VIP 1 Activated (7-Day Strictly Timed)")
            }
            val extras = extrasList.joinToString(" • ")

            val receiptChannel = if (paymentReference.isNotBlank()) {
                "Razorpay Checkout confirmed (Ref: $paymentReference)."
            } else {
                "Owner-Direct UPI Payment confirmed."
            }

            socialRepo.sendInboxReceipt(
                recipientUid = uid,
                title = "INR Recharge Receipt — ₹${pkg.inrAmount}",
                body = "Credited ${RumivoCatalogs.formatCoins(pkg.coins)} Coins instantly! $receiptChannel $extras",
                amountInr = pkg.inrAmount,
                coinsDelta = pkg.coins
            )
            Result.success(extras.ifBlank { "Instant auto-credit complete!" })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun playCoinMiniGame(user: UserAccount): Result<Pair<Long, Boolean>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val entryCost = 5_000L
        if (user.coins < entryCost) {
            return Result.failure(IllegalStateException("Need 5,000 Coins to play Coin Spin."))
        }
        val prize = listOf(2_500L, 5_000L, 10_000L, 15_000L, 25_000L).random()
        val gamerUnlocked = !user.gamerTag && user.cumulativeRechargeInr >= 15_000L
        val finalGamerTag = user.gamerTag || (user.cumulativeRechargeInr >= 15_000L)
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to (user.coins - entryCost + prize).coerceAtLeast(0L),
                    "playedCoinGame" to true,
                    "gamerTag" to finalGamerTag,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (gamerUnlocked) {
                db.collection("directory").document(uid).update(
                    mapOf("gamerTag" to true, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            Result.success(prize to gamerUnlocked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- PANEL 1: MASTER SUPER ADMIN ---

    suspend fun superAdminUpdateUserByDigitalId(
        digitalId: String,
        vipLevel: Int?,
        gamerTag: Boolean?,
        grantLv100: Boolean?,
        customNameFrameText: String?,
        specialFrameId: String?,
        banned: Boolean?
    ): Result<String> {
        if (!isOwnerOrAdmin()) return Result.failure(SecurityException("Owner Admin only."))
        val cleanId = digitalId.trim().uppercase()
        if (cleanId.isBlank()) return Result.failure(IllegalArgumentException("Digital ID is required."))
        return try {
            val query = db.collection("directory")
                .whereEqualTo("digitalId", cleanId)
                .get()
                .await()
            val dirSnap = query.documents.firstOrNull()
                ?: return Result.failure(IllegalStateException("No member found with Digital ID $cleanId."))
            val targetUid = dirSnap.id
            val userSnap = db.collection("users").document(targetUid).get().await()
            val targetUser = userSnap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("User record missing."))

            val userUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            val dirUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())

            vipLevel?.let { lvl ->
                val clamped = lvl.coerceIn(0, 12)
                userUpdates["vipLevel"] = clamped
                userUpdates["vipExpiresAtMs"] = if (clamped == 1) {
                    System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L
                } else {
                    System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L
                }
                dirUpdates["vipLevel"] = clamped
            }
            gamerTag?.let {
                userUpdates["gamerTag"] = it
                dirUpdates["gamerTag"] = it
            }
            if (grantLv100 == true) {
                val nextLv = targetUser.accountLevel.coerceAtLeast(100)
                userUpdates["accountLevel"] = nextLv
                dirUpdates["accountLevel"] = nextLv
            }
            val nextFrames = targetUser.ownedFrames.toMutableList()
            if (!customNameFrameText.isNullOrBlank()) {
                val cleanFrameText = customNameFrameText.trim().take(40)
                if ("custom_name" !in nextFrames) nextFrames.add("custom_name")
                userUpdates["customNameFrameText"] = cleanFrameText
                userUpdates["activeFrameId"] = "custom_name"
                dirUpdates["customNameFrameText"] = cleanFrameText
                dirUpdates["activeFrameId"] = "custom_name"
            }
            if (!specialFrameId.isNullOrBlank()) {
                if (specialFrameId !in nextFrames) nextFrames.add(specialFrameId)
                userUpdates["activeFrameId"] = specialFrameId.take(64)
                dirUpdates["activeFrameId"] = specialFrameId.take(64)
            }
            userUpdates["ownedFrames"] = nextFrames.distinct().take(60)
            banned?.let {
                userUpdates["banned"] = it
                dirUpdates["banned"] = it
            }

            db.collection("users").document(targetUid).update(userUpdates).await()
            db.collection("directory").document(targetUid).update(dirUpdates).await()
            Result.success("Updated ${targetUser.displayName} (${targetUser.digitalId}) successfully.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users")
            Result.failure(e)
        }
    }

    suspend fun superAdminToggleRoomPublic(room: VoiceRoom, publicRoom: Boolean): Result<Unit> {
        if (!isOwnerOrAdmin()) return Result.failure(SecurityException("Owner Admin only."))
        return try {
            db.collection("rooms").document(room.id).update(
                mapOf("publicRoom" to publicRoom, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun superAdminUpdatePlatformConfig(upiId: String, merchantName: String, boardTitle: String): Result<Unit> {
        val docRef = db.collection("platformConfig").document("public")
        return try {
            docRef.update(
                mapOf(
                    "ownerUpiId" to upiId.trim().take(100),
                    "ownerMerchantName" to merchantName.trim().take(80),
                    "officialBoardTitle" to boardTitle.trim().take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("rooms").document("official_board").update(
                mapOf(
                    "title" to boardTitle.trim().take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- PANEL 2: HOST & AGENCY MANAGEMENT ---

    suspend fun createAgency(owner: UserAccount, agencyName: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanName = agencyName.trim().take(80)
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Agency name must be at least 2 characters."))
        val docRef = db.collection("agencies").document()
        return try {
            docRef.set(
                mapOf(
                    "ownerUid" to uid,
                    "ownerName" to owner.displayName.ifBlank { "Agency Owner" }.take(60),
                    "agencyName" to cleanName,
                    "approved" to isOwnerOrAdmin(),
                    "hostUids" to emptyList<String>(),
                    "hostRecords" to emptyList<Map<String, Any>>(),
                    "publicListing" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun approveAgency(agencyId: String, approve: Boolean): Result<Unit> {
        if (!isOwnerOrAdmin()) return Result.failure(SecurityException("Owner Admin only."))
        return try {
            db.collection("agencies").document(agencyId).update(
                mapOf("approved" to approve, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun approveHostIntoAgency(
        agency: Agency,
        digitalId: String,
        shift: String,
        targetCoins: Long
    ): Result<String> {
        val cleanId = digitalId.trim().uppercase()
        if (cleanId.isBlank()) return Result.failure(IllegalArgumentException("Host Digital ID is required."))
        return try {
            val snap = db.collection("directory").whereEqualTo("digitalId", cleanId).get().await()
            val member = snap.documents.firstOrNull()?.toObject(
                DirectoryProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Member $cleanId not found."))

            val nextUids = (agency.hostUids + member.userId).distinct().take(50)
            val newRecord = mapOf(
                "hostUid" to member.userId,
                "hostName" to member.displayName,
                "hostDigitalId" to member.digitalId,
                "activeHours" to 0,
                "dutyShift" to shift.trim().ifBlank { "Prime 8PM-11PM" }.take(40),
                "giftCoinTarget" to targetCoins.coerceAtLeast(100_000L),
                "giftCoinsAchieved" to 0L
            )
            val mergedRecords = (agency.hostRecords.filterNot { it.hostUid == member.userId }
                .map {
                    mapOf(
                        "hostUid" to it.hostUid,
                        "hostName" to it.hostName,
                        "hostDigitalId" to it.hostDigitalId,
                        "activeHours" to it.activeHours,
                        "dutyShift" to it.dutyShift,
                        "giftCoinTarget" to it.giftCoinTarget,
                        "giftCoinsAchieved" to it.giftCoinsAchieved
                    )
                } + newRecord).take(50)

            db.collection("agencies").document(agency.id).update(
                mapOf(
                    "hostUids" to nextUids,
                    "hostRecords" to mergedRecords,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("Host ${member.displayName} (${member.digitalId}) onboarded to ${agency.agencyName}!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitHostRequest(user: UserAccount, requestType: String, details: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanDetails = details.trim().take(300)
        if (cleanDetails.length < 2) return Result.failure(IllegalArgumentException("Please enter request details."))
        val docRef = db.collection("hostRequests").document()
        return try {
            docRef.set(
                mapOf(
                    "hostUid" to uid,
                    "hostName" to user.displayName.ifBlank { "Host" }.take(60),
                    "hostDigitalId" to user.digitalId.ifBlank { "RM-000001" }.take(24),
                    "requestType" to requestType.take(40),
                    "details" to cleanDetails,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resolveHostRequest(requestId: String, approve: Boolean): Result<Unit> {
        if (!isOwnerOrAdmin()) return Result.failure(SecurityException("Owner Admin only."))
        return try {
            db.collection("hostRequests").document(requestId).update(
                mapOf(
                    "status" to if (approve) "APPROVED" else "REJECTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun creditTreasury(inrDelta: Long, rocketVaultCoinsDelta: Long, rechargesDelta: Long) {
        val ref = db.collection("platformLedger").document("treasury")
        try {
            val snap = ref.get().await()
            val current = snap.toObject(PlatformTreasury::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: PlatformTreasury()
            ref.set(
                mapOf(
                    "totalInrRevenue" to (current.totalInrRevenue + inrDelta).coerceAtLeast(0L),
                    "companyRocketVaultCoins" to (current.companyRocketVaultCoins + rocketVaultCoinsDelta).coerceAtLeast(0L),
                    "totalRechargesCount" to (current.totalRechargesCount + rechargesDelta).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun kickSeat(room: VoiceRoom, seatIndex: Int): Result<String> {
        val updatedSeats = room.seats.map { slot ->
            if (slot.seatIndex == seatIndex) {
                slot.copy(
                    occupantUid = "",
                    occupantName = "",
                    occupantDigitalId = "",
                    occupantVipLevel = 0,
                    occupantAccountLevel = 1,
                    occupantFrameId = "",
                    occupantCustomNameFrame = "",
                    occupantGamerTag = false,
                    muted = false
                )
            } else slot
        }
        return try {
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "seats" to updatedSeats.map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("Removed speaker from Seat #${seatIndex + 1}.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleSeatLock(room: VoiceRoom, seatIndex: Int): Result<String> {
        var nowLocked = false
        val updatedSeats = room.seats.map { slot ->
            if (slot.seatIndex == seatIndex) {
                nowLocked = !slot.locked
                slot.copy(locked = nowLocked)
            } else slot
        }
        return try {
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "seats" to updatedSeats.map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(if (nowLocked) "Seat #${seatIndex + 1} locked." else "Seat #${seatIndex + 1} unlocked.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun startPkBattle(room: VoiceRoom, opponentName: String, durationMinutes: Int): Result<String> {
        val cleanOpponent = opponentName.trim().ifBlank { "Challenger Room" }.take(60)
        val clampedMin = durationMinutes.coerceIn(1, 10)
        val endsAtMs = System.currentTimeMillis() + clampedMin * 60_000L
        return try {
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "pkActive" to true,
                    "pkOpponentName" to cleanOpponent,
                    "pkScoreA" to 0L,
                    "pkScoreB" to 0L,
                    "pkEndsAtMs" to endsAtMs,
                    "pkWinnerLabel" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("Live PK Battle started vs $cleanOpponent (${clampedMin}m)!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun endPkBattle(room: VoiceRoom): Result<String> {
        val winner = when {
            room.pkScoreA > room.pkScoreB -> "${room.ownerName} Wins! 🏆"
            room.pkScoreB > room.pkScoreA -> "${room.pkOpponentName} Wins! 🏆"
            else -> "Epic Draw! 🤝"
        }
        return try {
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "pkActive" to false,
                    "pkWinnerLabel" to winner.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("PK Battle Ended: $winner")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun claimDailyCheckIn(user: UserAccount, todayKey: String): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (user.lastCheckInDate == todayKey) {
            return Result.failure(IllegalStateException("You already claimed today's reward! Come back tomorrow."))
        }
        val nextStreak = if (user.checkInStreak >= 7) 1 else user.checkInStreak + 1
        val reward = RumivoCatalogs.dailyCheckInRewards.firstOrNull { it.day == nextStreak }
            ?: RumivoCatalogs.dailyCheckInRewards.first()
        val pkBonus = if (nextStreak == 7) 1 else 0

        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to (user.coins + reward.coins),
                    "pkCards" to (user.pkCards + pkBonus),
                    "checkInStreak" to nextStreak,
                    "lastCheckInDate" to todayKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            socialRepo.sendInboxReceipt(
                recipientUid = uid,
                title = "Day $nextStreak Daily Check-In Bonus!",
                body = "Claimed +${RumivoCatalogs.formatCoins(reward.coins)} Coins (${reward.bonusLabel}).",
                coinsDelta = reward.coins
            )
            val pkNote = if (pkBonus > 0) " + 1 PK Card!" else ""
            Result.success("Day $nextStreak Claimed! +${RumivoCatalogs.formatCoins(reward.coins)} Coins$pkNote")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun equipEntryEffect(user: UserAccount, effect: EntryEffectOption): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (user.effectiveVipLevel() < effect.minVipLevel) {
            return Result.failure(IllegalStateException("Requires VIP ${effect.minVipLevel} to equip ${effect.name}."))
        }
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "entryEffectId" to effect.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            try {
                db.collection("directory").document(uid).update(
                    mapOf(
                        "entryEffectId" to effect.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeRechargeRequests(isAdmin: Boolean): Flow<List<RechargeRequest>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("rechargeRequests")
        } else {
            db.collection("rechargeRequests").whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(RechargeRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { emit(emptyList()) }
        )
    }

    suspend fun submitUpiRechargeRequest(
        user: UserAccount,
        pkg: RechargePackage,
        utrNumber: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanUtr = utrNumber.trim().filter { it.isLetterOrDigit() }.take(32)
        if (cleanUtr.length < 6) {
            return Result.failure(IllegalArgumentException("Enter a valid UTR / Transaction ID (min 6 characters)."))
        }
        val docRef = db.collection("rechargeRequests").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "userName" to user.displayName.ifBlank { "Member" }.take(60),
                    "digitalId" to user.digitalId.ifBlank { "RM-000001" }.take(24),
                    "packageId" to pkg.id,
                    "packageLabel" to pkg.label,
                    "inrAmount" to pkg.inrAmount,
                    "coins" to pkg.coins,
                    "utrNumber" to cleanUtr,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun resolveRechargeRequest(request: RechargeRequest, approve: Boolean): Result<String> {
        if (!isOwnerOrAdmin()) return Result.failure(SecurityException("Owner Admin only."))
        val reqRef = db.collection("rechargeRequests").document(request.id)
        return try {
            if (!approve) {
                reqRef.update(
                    mapOf("status" to "REJECTED", "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                socialRepo.sendInboxReceipt(
                    recipientUid = request.userId,
                    title = "UPI Recharge Request Rejected",
                    body = "UTR ${request.utrNumber} (₹${request.inrAmount}) could not be verified. Contact official support.",
                    amountInr = 0L,
                    coinsDelta = 0L
                )
                return Result.success("Marked UTR ${request.utrNumber} as REJECTED.")
            }

            val userRef = db.collection("users").document(request.userId)
            val userSnap = userRef.get().await()
            val targetUser = userSnap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Target user not found."))

            val newCoins = targetUser.coins + request.coins
            val newInr = targetUser.cumulativeRechargeInr + request.inrAmount
            val newVip = when {
                newInr >= 25_000L -> maxOf(targetUser.vipLevel, 12)
                newInr >= 5_000L -> maxOf(targetUser.vipLevel, 7)
                targetUser.vipLevel == 0 -> 1
                else -> targetUser.vipLevel
            }
            val vipExpiry = if (newVip == 1 && targetUser.vipLevel == 0) {
                System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L
            } else targetUser.vipExpiresAtMs

            userRef.update(
                mapOf(
                    "coins" to newCoins,
                    "cumulativeRechargeInr" to newInr,
                    "vipLevel" to newVip,
                    "vipExpiresAtMs" to vipExpiry,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            try {
                db.collection("directory").document(request.userId).update(
                    mapOf("vipLevel" to newVip, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            } catch (_: Exception) {
            }
            reqRef.update(
                mapOf("status" to "APPROVED", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            creditTreasury(inrDelta = request.inrAmount, rocketVaultCoinsDelta = 0L, rechargesDelta = 1L)
            socialRepo.sendInboxReceipt(
                recipientUid = request.userId,
                title = "UPI Recharge Approved! +${request.packageLabel}",
                body = "Verified UTR ${request.utrNumber} (₹${request.inrAmount}). Coins credited!",
                amountInr = request.inrAmount,
                coinsDelta = request.coins
            )
            Result.success("Approved ₹${request.inrAmount} & credited ${request.packageLabel} to ${request.userName}!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, reqRef.path)
            Result.failure(e)
        }
    }
}

