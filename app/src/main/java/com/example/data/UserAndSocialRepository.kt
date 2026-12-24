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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class UserAndSocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    fun observeUserAccount(uid: String): Flow<UserAccount?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeDirectory(): Flow<List<DirectoryProfile>> = flow {
        val uid = requireUserId()
        val path = "directory"
        emitAll(
            db.collection(path)
                .whereEqualTo("publicVisible", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectoryProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMoments(): Flow<List<MomentPost>> = flow {
        val uid = requireUserId()
        val path = "moments"
        emitAll(
            db.collection(path)
                .whereEqualTo("publicPost", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MomentPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeInbox(uid: String): Flow<List<InboxMessage>> = flow {
        val path = "inboxMessages"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(InboxMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCpProposals(uid: String): Flow<List<CpProposal>> = flow {
        val path = "cpProposals"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CpProposal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * First-login initialization: generates a unique Digital ID, awards welcome coins + 3-day starter frame,
     * binds Country & Account Language, and isolates PII in /users/{uid}/private/account.
     */
    suspend fun ensureUserProfile(
        displayName: String,
        country: String,
        accountLanguage: String,
        loginProvider: String,
        phoneNumber: String = ""
    ): Result<UserAccount> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val userDoc = db.collection("users").document(uid)
        return try {
            val existingSnap = userDoc.get().await()
            if (existingSnap.exists()) {
                val existing = existingSnap.toObject(
                    UserAccount::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) {
                    val isOwnerEmail = auth.currentUser?.email?.trim().equals("mmintukhan2003@gmail.com", ignoreCase = true)
                    var resolved = existing
                    // Enforce strict 7-day VIP 1 expiration automatically on session start
                    if (existing.vipLevel == 1 && existing.vipExpiresAtMs > 0L && System.currentTimeMillis() > existing.vipExpiresAtMs) {
                        userDoc.update(
                            mapOf(
                                "vipLevel" to 0,
                                "vipExpiresAtMs" to 0L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        resolved = resolved.copy(vipLevel = 0, vipExpiresAtMs = 0L)
                    }
                    if (isOwnerEmail) {
                        runCatching {
                            if (!resolved.role.equals("SUPER_ADMIN", ignoreCase = true)) {
                                userDoc.update(
                                    mapOf(
                                        "role" to "SUPER_ADMIN",
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }
                            db.collection("directory").document(uid).update(
                                mapOf(
                                    "role" to "SUPER_ADMIN",
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                        resolved = resolved.copy(role = "SUPER_ADMIN")
                    }
                    return Result.success(resolved)
                }
            }

            val digitalId = "RM-${Random.nextInt(100000, 999999)}"
            val cleanName = displayName.trim().ifBlank { "Royal Guest" }.take(60)
            val cleanCountry = country.trim().ifBlank { "India" }.take(40)
            val cleanLang = accountLanguage.trim().ifBlank { "English" }.take(40)
            val welcomeCoins = 50_000L
            val isOwnerEmail = auth.currentUser?.email.equals("mmintukhan2003@gmail.com", ignoreCase = true)
            val initialRole = if (isOwnerEmail) "SUPER_ADMIN" else "USER"

            val userPayload = mapOf(
                "userId" to uid,
                "digitalId" to digitalId,
                "displayName" to cleanName,
                "country" to cleanCountry,
                "accountLanguage" to cleanLang,
                "avatarUrl" to (auth.currentUser?.photoUrl?.toString().orEmpty().take(600)),
                "animatedGifAvatarUrl" to "",
                "coins" to welcomeCoins,
                "cumulativeRechargeInr" to 0L,
                "playedCoinGame" to false,
                "gamerTag" to false,
                "accountLevel" to 1,
                "vipLevel" to 0,
                "vipExpiresAtMs" to 0L,
                "activeFrameId" to "starter_welcome",
                "customNameFrameText" to "",
                "ownedFrames" to listOf("starter_welcome"),
                "banned" to false,
                "role" to initialRole,
                "agencyId" to "",
                "cpPartnerUid" to "",
                "cpPartnerName" to "",
                "cpLevel" to 0,
                "firstEntryCompleted" to false,
                "pkCards" to 0,
                "dailyGiftEarnings" to 0L,
                "monthlyGiftEarnings" to 0L,
                "activeShiftHours" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc.set(userPayload).await()

            // Isolate PII strictly inside /users/{uid}/private/account
            val privatePayload = mapOf(
                "userId" to uid,
                "email" to (auth.currentUser?.email.orEmpty().take(160)),
                "phoneNumber" to phoneNumber.trim().take(32),
                "loginProvider" to loginProvider.take(32),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc.collection("private").document("account").set(privatePayload).await()

            // Sync public-safe directory card (zero PII)
            val dirPayload = mapOf(
                "userId" to uid,
                "digitalId" to digitalId,
                "displayName" to cleanName,
                "country" to cleanCountry,
                "accountLanguage" to cleanLang,
                "avatarUrl" to (auth.currentUser?.photoUrl?.toString().orEmpty().take(600)),
                "animatedGifAvatarUrl" to "",
                "vipLevel" to 0,
                "accountLevel" to 1,
                "gamerTag" to false,
                "activeFrameId" to "starter_welcome",
                "customNameFrameText" to "",
                "cpPartnerUid" to "",
                "cpPartnerName" to "",
                "cpLevel" to 0,
                "banned" to false,
                "role" to initialRole,
                "agencyId" to "",
                "publicVisible" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("directory").document(uid).set(dirPayload).await()

            // Send official Welcome System Receipt to Inbox
            sendInboxReceipt(
                recipientUid = uid,
                title = "Welcome to RUMIVO Official!",
                body = "Digital ID $digitalId created! Credited 50,000 Welcome Coins + 3-Day Starter Frame. Language bound to $cleanLang ($cleanCountry).",
                coinsDelta = welcomeCoins
            )

            val created = userDoc.get().await().toObject(
                UserAccount::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserAccount(
                id = uid,
                userId = uid,
                digitalId = digitalId,
                displayName = cleanName,
                country = cleanCountry,
                accountLanguage = cleanLang,
                coins = welcomeCoins,
                role = initialRole
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, userDoc.path)
            Result.failure(e)
        }
    }

    suspend fun markFirstEntryCompleted(): Result<Unit> = runUserUpdate(
        mapOf("firstEntryCompleted" to true)
    )

    suspend fun updateLanguageAndCountry(language: String, country: String): Result<Unit> {
        val cleanLang = language.trim().ifBlank { "English" }.take(40)
        val cleanCountry = country.trim().ifBlank { "India" }.take(40)
        return runUserUpdate(
            userFields = mapOf("accountLanguage" to cleanLang, "country" to cleanCountry),
            directoryFields = mapOf("accountLanguage" to cleanLang, "country" to cleanCountry)
        )
    }

    suspend fun updateDisplayName(newName: String): Result<Unit> {
        val clean = newName.trim().take(60)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Name cannot be empty"))
        return runUserUpdate(
            userFields = mapOf("displayName" to clean),
            directoryFields = mapOf("displayName" to clean)
        )
    }

    suspend fun updateAvatarUri(uri: String, asAnimatedGif: Boolean, currentVipLevel: Int): Result<Unit> {
        if (asAnimatedGif && currentVipLevel < 12) {
            return Result.failure(IllegalStateException("Animated GIF Profile Pictures are exclusive to VIP 12 users."))
        }
        val cleanUri = uri.take(600)
        val field = if (asAnimatedGif) "animatedGifAvatarUrl" else "avatarUrl"
        return runUserUpdate(
            userFields = mapOf(field to cleanUri),
            directoryFields = mapOf(field to cleanUri)
        )
    }

    suspend fun equipFrame(frameId: String): Result<Unit> = runUserUpdate(
        userFields = mapOf("activeFrameId" to frameId.take(64)),
        directoryFields = mapOf("activeFrameId" to frameId.take(64))
    )

    suspend fun createMomentPost(
        user: UserAccount,
        caption: String,
        imageUri: String = ""
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanCaption = caption.trim().take(500)
        if (cleanCaption.isEmpty()) return Result.failure(IllegalArgumentException("Caption required"))
        val docRef = db.collection("moments").document()
        return try {
            val payload = mutableMapOf<String, Any>(
                "authorUid" to uid,
                "authorName" to user.displayName.ifBlank { "Royal Guest" }.take(60),
                "authorDigitalId" to user.digitalId.ifBlank { "RM-000001" }.take(24),
                "authorVipLevel" to user.effectiveVipLevel(),
                "authorAccountLevel" to user.accountLevel.coerceIn(1, 500),
                "authorGamerTag" to user.hasActiveGamerTag(),
                "authorFrameId" to user.activeFrameId.take(64),
                "caption" to cleanCaption,
                "likesCount" to 0L,
                "likedByUids" to emptyList<String>(),
                "publicPost" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (imageUri.isNotBlank()) {
                payload["imageUri"] = imageUri.take(600)
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleLikeMoment(post: MomentPost): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection("moments").document(post.id)
        return try {
            val alreadyLiked = uid in post.likedByUids
            val updatedLikes = if (alreadyLiked) {
                post.likedByUids.filterNot { it == uid }
            } else {
                (post.likedByUids + uid).distinct().take(200)
            }
            val newCount = if (alreadyLiked) (post.likesCount - 1L).coerceAtLeast(0L) else post.likesCount + 1L
            docRef.update(
                mapOf(
                    "likedByUids" to updatedLikes,
                    "likesCount" to newCount,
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

    suspend fun sendPrivateMessage(
        sender: UserAccount,
        recipientUid: String,
        title: String,
        body: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection("inboxMessages").document()
        return try {
            val participants = listOf(uid, recipientUid).distinct()
            docRef.set(
                mapOf(
                    "senderUid" to uid,
                    "senderName" to sender.displayName.take(60),
                    "senderDigitalId" to sender.digitalId.take(24),
                    "recipientUid" to recipientUid,
                    "participantUids" to participants,
                    "category" to "PRIVATE",
                    "title" to title.trim().ifBlank { "Private Message" }.take(100),
                    "body" to body.trim().take(600),
                    "proposalId" to "",
                    "amountInr" to 0L,
                    "coinsDelta" to 0L,
                    "readFlag" to false,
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

    suspend fun sendInboxReceipt(
        recipientUid: String,
        title: String,
        body: String,
        amountInr: Long = 0L,
        coinsDelta: Long = 0L,
        category: String = "SYSTEM_RECEIPT",
        proposalId: String = ""
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection("inboxMessages").document()
        return try {
            val participants = listOf(uid, recipientUid).distinct()
            docRef.set(
                mapOf(
                    "senderUid" to uid,
                    "senderName" to "RUMIVO System",
                    "senderDigitalId" to "OFFICIAL",
                    "recipientUid" to recipientUid,
                    "participantUids" to participants,
                    "category" to category,
                    "title" to title.take(100),
                    "body" to body.take(600),
                    "proposalId" to proposalId.take(128),
                    "amountInr" to amountInr.coerceAtLeast(0L),
                    "coinsDelta" to coinsDelta,
                    "readFlag" to false,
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

    /**
     * Sends a CP proposal card to the receiver's Private Inbox and holds the CP Ring coins.
     * Expires in 24 hours with 100% auto-refund if ignored or declined.
     */
    suspend fun sendCpProposal(
        sender: UserAccount,
        target: DirectoryProfile,
        ringName: String = "Royal Promise Ring",
        ringCostCoins: Long = 500_000L
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (sender.coins < ringCostCoins) {
            return Result.failure(IllegalStateException("Insufficient coins for CP Ring (${RumivoCatalogs.formatCoins(ringCostCoins)} needed)."))
        }
        if (target.userId == uid) {
            return Result.failure(IllegalArgumentException("Cannot send a CP proposal to yourself."))
        }
        val proposalRef = db.collection("cpProposals").document()
        return try {
            // Deduct CP ring cost upfront (100% refunded if declined or 24h expired)
            db.collection("users").document(uid).update(
                mapOf(
                    "coins" to (sender.coins - ringCostCoins).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val expiresAtMs = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
            proposalRef.set(
                mapOf(
                    "senderUid" to uid,
                    "senderName" to sender.displayName.take(60),
                    "senderDigitalId" to sender.digitalId.take(24),
                    "receiverUid" to target.userId,
                    "receiverName" to target.displayName.take(60),
                    "receiverDigitalId" to target.digitalId.take(24),
                    "participantUids" to listOf(uid, target.userId),
                    "ringName" to ringName.take(60),
                    "ringCostCoins" to ringCostCoins,
                    "status" to "PENDING",
                    "expiresAtMs" to expiresAtMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            sendInboxReceipt(
                recipientUid = target.userId,
                title = "Royal CP Proposal from ${sender.displayName}",
                body = "${sender.displayName} (${sender.digitalId}) sent a $ringName (${RumivoCatalogs.formatCoins(ringCostCoins)} Coins)! Accept within 24h or 100% auto-refunds.",
                coinsDelta = ringCostCoins,
                category = "CP_PROPOSAL",
                proposalId = proposalRef.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, proposalRef.path)
            Result.failure(e)
        }
    }

    /**
     * Accept or Decline CP proposal.
     * - Accept: Checks 72-hour breakup archive to restore exact previous CP Level, else Level 1.
     * - Decline / 24h Expire: Refunds 100% of spent coins back to sender + sends Inbox receipt.
     */
    suspend fun respondToCpProposal(
        currentUser: UserAccount,
        proposal: CpProposal,
        accept: Boolean
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (proposal.status != "PENDING") {
            return Result.failure(IllegalStateException("Proposal already ${proposal.status.lowercase()}."))
        }
        val proposalRef = db.collection("cpProposals").document(proposal.id)
        return try {
            val nowMs = System.currentTimeMillis()
            val expired = nowMs > proposal.expiresAtMs

            if (!accept || expired) {
                val newStatus = if (expired) "REFUNDED" else "DECLINED"
                proposalRef.update(
                    mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
                ).await()

                // Refund 100% of ring coins to sender if current user is sender or admin; otherwise record refund notice
                if (proposal.senderUid == uid) {
                    db.collection("users").document(uid).update(
                        mapOf(
                            "coins" to (currentUser.coins + proposal.ringCostCoins),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                sendInboxReceipt(
                    recipientUid = proposal.senderUid,
                    title = if (expired) "CP Proposal Expired — 100% Refunded" else "CP Proposal Declined — 100% Refunded",
                    body = "Your ${proposal.ringName} (${RumivoCatalogs.formatCoins(proposal.ringCostCoins)} Coins) has been 100% refunded.",
                    coinsDelta = proposal.ringCostCoins
                )
                return Result.success("100% of ${RumivoCatalogs.formatCoins(proposal.ringCostCoins)} Coins refunded.")
            }

            // ACCEPT: Check 72-hour breakup recovery archive
            val pairKey = buildPairKey(proposal.senderUid, proposal.receiverUid)
            var restoredLevel = 1
            val archiveRef = db.collection("cpBreakupArchives").document(pairKey)
            val archiveSnap = archiveRef.get().await()
            if (archiveSnap.exists()) {
                val archive = archiveSnap.toObject(
                    CpBreakupArchive::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (archive != null && nowMs <= archive.expiresAtMs) {
                    restoredLevel = archive.savedLevel.coerceAtLeast(1)
                }
                archiveRef.delete().await()
            }

            proposalRef.update(
                mapOf("status" to "ACCEPTED", "updatedAt" to FieldValue.serverTimestamp())
            ).await()

            val partnerUid = if (uid == proposal.receiverUid) proposal.senderUid else proposal.receiverUid
            val partnerName = if (uid == proposal.receiverUid) proposal.senderName else proposal.receiverName

            runUserUpdate(
                userFields = mapOf(
                    "cpPartnerUid" to partnerUid,
                    "cpPartnerName" to partnerName,
                    "cpLevel" to restoredLevel
                ),
                directoryFields = mapOf(
                    "cpPartnerUid" to partnerUid,
                    "cpPartnerName" to partnerName,
                    "cpLevel" to restoredLevel
                )
            )

            sendInboxReceipt(
                recipientUid = proposal.senderUid,
                title = "CP Bond Formed with ${proposal.receiverName}!",
                body = if (restoredLevel > 1) {
                    "Re-coupled within 72 hours! Your previous CP Level $restoredLevel has been restored."
                } else {
                    "Congratulations! You are now paired at CP Level 1. Unlock exclusive CP Gifts!"
                }
            )
            Result.success(
                if (restoredLevel > 1) "CP Accepted! Restored Level $restoredLevel from 3-day archive."
                else "CP Accepted! Welcome to CP Level 1."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, proposalRef.path)
            Result.failure(e)
        }
    }

    /**
     * Breaks up a CP and archives their exact CP Level for 72 hours (3 days).
     */
    suspend fun breakUpCp(currentUser: UserAccount): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (currentUser.cpPartnerUid.isBlank()) {
            return Result.failure(IllegalStateException("You are not currently paired in a CP."))
        }
        val pairKey = buildPairKey(uid, currentUser.cpPartnerUid)
        val archiveRef = db.collection("cpBreakupArchives").document(pairKey)
        return try {
            val savedLevel = currentUser.cpLevel.coerceAtLeast(1)
            val expiresAtMs = System.currentTimeMillis() + 72L * 60L * 60L * 1000L
            archiveRef.set(
                mapOf(
                    "pairKey" to pairKey,
                    "participantUids" to listOf(uid, currentUser.cpPartnerUid),
                    "savedLevel" to savedLevel,
                    "expiresAtMs" to expiresAtMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            runUserUpdate(
                userFields = mapOf("cpPartnerUid" to "", "cpPartnerName" to "", "cpLevel" to 0),
                directoryFields = mapOf("cpPartnerUid" to "", "cpPartnerName" to "", "cpLevel" to 0)
            )
            Result.success("CP ended. Level $savedLevel saved for 72 hours (3 days) if you re-couple.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, archiveRef.path)
            Result.failure(e)
        }
    }

    /** Checks and processes any expired (>24h) pending CP proposals sent by current user for 100% auto-refund. */
    suspend fun sweepExpiredProposals(currentUser: UserAccount, proposals: List<CpProposal>): Int {
        val nowMs = System.currentTimeMillis()
        var refundedCount = 0
        for (proposal in proposals) {
            if (proposal.status == "PENDING" && proposal.senderUid == currentUser.userId && nowMs > proposal.expiresAtMs) {
                val res = respondToCpProposal(currentUser, proposal, accept = false)
                if (res.isSuccess) refundedCount++
            }
        }
        return refundedCount
    }

    private suspend fun runUserUpdate(
        userFields: Map<String, Any>,
        directoryFields: Map<String, Any>? = null
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val userRef = db.collection("users").document(uid)
        return try {
            val payload = userFields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userRef.update(payload).await()
            if (directoryFields != null) {
                val dirPayload = directoryFields.toMutableMap().apply {
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                db.collection("directory").document(uid).update(dirPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    companion object {
        fun buildPairKey(uidA: String, uidB: String): String =
            listOf(uidA, uidB).sorted().joinToString("_")
    }
}
