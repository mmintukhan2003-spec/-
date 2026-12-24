package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.RumivoTranslator
import com.example.data.RumivoCloudMediaHelper
import com.example.audio.StudioAudioEngine
import com.example.audio.StudioAudioStatus
import com.example.audio.ZegoLiveStatus
import com.example.data.Agency
import com.example.data.BlockedUserRecord
import com.example.data.CpProposal
import com.example.data.DirectoryProfile
import com.example.data.EntryEffectOption
import com.example.data.FollowRecord
import com.example.data.FrameProduct
import com.example.data.GiftItem
import com.example.data.GlobalBroadcast
import com.example.data.HostRequest
import com.example.data.InboxMessage
import com.example.data.MomentPost
import com.example.data.PlatformConfig
import com.example.data.PlatformTreasury
import com.example.data.RechargePackage
import com.example.data.RechargeRequest
import com.example.data.RoomAndEconomyRepository
import com.example.data.RoomMessage
import com.example.data.SafetyReport
import com.example.data.SocialAndSafetyRepository
import com.example.data.SoundboardEffect
import com.example.data.UserAccount
import com.example.data.UserAndSocialRepository
import com.example.data.VoiceRoom
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class PendingAuthOnboarding(
    val displayName: String,
    val country: String,
    val accountLanguage: String,
    val loginProvider: String,
    val phoneNumber: String = ""
)

data class RechargeCelebration(
    val packageBought: RechargePackage,
    val unlockedExtras: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class RumivoViewModel(
    private val socialRepo: UserAndSocialRepository,
    private val roomRepo: RoomAndEconomyRepository,
    private val safetyRepo: SocialAndSafetyRepository,
    private val audioEngine: StudioAudioEngine,
    private val translator: RumivoTranslator,
    private val currentUserId: String,
    private val isOwnerAdmin: Boolean,
    private val appContext: Context? = null
) : ViewModel() {

    private var didAutoRouteFirstUser = false
    private val handledBroadcastIds = mutableSetOf<String>()

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    private val _showWelcomeOfficialBanner = MutableStateFlow(false)
    val showWelcomeOfficialBanner: StateFlow<Boolean> = _showWelcomeOfficialBanner.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _rechargeCelebration = MutableStateFlow<RechargeCelebration?>(null)
    val rechargeCelebration: StateFlow<RechargeCelebration?> = _rechargeCelebration.asStateFlow()

    private val _activeGlobalBanner = MutableStateFlow<GlobalBroadcast?>(null)
    val activeGlobalBanner: StateFlow<GlobalBroadcast?> = _activeGlobalBanner.asStateFlow()

    private val _activeMegaGiftOverlay = MutableStateFlow<GiftItem?>(null)
    val activeMegaGiftOverlay: StateFlow<GiftItem?> = _activeMegaGiftOverlay.asStateFlow()

    private val _translatedMessages = MutableStateFlow<Map<String, String>>(emptyMap())
    val translatedMessages: StateFlow<Map<String, String>> = _translatedMessages.asStateFlow()

    private val _translatingIds = MutableStateFlow<Set<String>>(emptySet())
    val translatingIds: StateFlow<Set<String>> = _translatingIds.asStateFlow()

    private val _translationError = MutableStateFlow<String?>(null)
    val translationError: StateFlow<String?> = _translationError.asStateFlow()

    val audioStatus: StateFlow<StudioAudioStatus> = audioEngine.status
    val zegoLiveStatus: StateFlow<ZegoLiveStatus> = audioEngine.zegoLiveStatus

    val userAccount: StateFlow<UserAccount?> = socialRepo.observeUserAccount(currentUserId)
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val roomsState: StateFlow<UiState<List<VoiceRoom>>> = roomRepo.observeRooms()
        .map<List<VoiceRoom>, UiState<List<VoiceRoom>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.localizedMessage ?: "Failed to load rooms")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeRoom: StateFlow<VoiceRoom?> = _activeRoomId
        .flatMapLatest { roomId ->
            if (roomId.isNullOrBlank()) flowOf(null) else roomRepo.observeRoom(roomId)
        }
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val activeRoomMessages: StateFlow<List<RoomMessage>> = _activeRoomId
        .flatMapLatest { roomId ->
            if (roomId.isNullOrBlank()) flowOf(emptyList()) else roomRepo.observeRoomMessages(roomId)
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val momentsState: StateFlow<UiState<List<MomentPost>>> = socialRepo.observeMoments()
        .map<List<MomentPost>, UiState<List<MomentPost>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.localizedMessage ?: "Failed to load moments")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val inboxMessagesState: StateFlow<List<InboxMessage>> = socialRepo.observeInbox(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cpProposalsState: StateFlow<List<CpProposal>> = socialRepo.observeCpProposals(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val directoryState: StateFlow<List<DirectoryProfile>> = socialRepo.observeDirectory()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val agenciesState: StateFlow<List<Agency>> = roomRepo.observeAgencies()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val hostRequestsState: StateFlow<List<HostRequest>> = roomRepo.observeHostRequests(isOwnerAdmin)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val platformConfig: StateFlow<PlatformConfig> = roomRepo.observePlatformConfig()
        .catch { emit(PlatformConfig()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformConfig())

    val platformTreasury: StateFlow<PlatformTreasury> = roomRepo.observePlatformTreasury()
        .catch { emit(PlatformTreasury()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformTreasury())

    val followingState: StateFlow<List<FollowRecord>> = safetyRepo.observeFollowing(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val blockedUsersState: StateFlow<List<BlockedUserRecord>> = safetyRepo.observeBlockedUsers(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val reportsState: StateFlow<List<SafetyReport>> = safetyRepo.observeReports(isOwnerAdmin)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val rechargeRequestsState: StateFlow<List<RechargeRequest>> = roomRepo.observeRechargeRequests(isOwnerAdmin)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            roomRepo.ensurePlatformDefaults()
        }

        // Auto-route completed existing users straight into the 24/7 Official Board on first load
        viewModelScope.launch {
            userAccount.collect { user ->
                if (user != null) {
                    roomRepo.ensureOfficialBoardRoom(user)
                    if (user.firstEntryCompleted && !didAutoRouteFirstUser) {
                        didAutoRouteFirstUser = true
                        _showWelcomeOfficialBanner.value = true
                        _activeRoomId.value = "official_board"
                        audioEngine.joinZegoRoom("official_board", currentUserId, user.displayName)
                    }
                }
            }
        }

        // Global 6-second mega gift broadcast watcher
        viewModelScope.launch {
            roomRepo.observeGlobalBroadcasts()
                .catch { }
                .collect { broadcasts ->
                    val latest = broadcasts.firstOrNull()
                    if (latest != null && latest.id.isNotBlank() && latest.id !in handledBroadcastIds) {
                        handledBroadcastIds.add(latest.id)
                        _activeGlobalBanner.value = latest
                        delay(6_000L)
                        if (_activeGlobalBanner.value?.id == latest.id) {
                            _activeGlobalBanner.value = null
                        }
                    }
                }
        }

        // Real-time Gemini AI translation per listener's Account Language
        viewModelScope.launch {
            combine(activeRoomMessages, userAccount) { msgs, user ->
                msgs to (user?.accountLanguage ?: "English")
            }.collect { (msgs, targetLang) ->
                for (msg in msgs.takeLast(12)) {
                    if (msg.id.isBlank()) continue
                    if (msg.sourceLanguage.equals(targetLang, ignoreCase = true)) continue
                    val cacheKey = "${msg.id}_$targetLang"
                    if (_translatedMessages.value.containsKey(cacheKey) || msg.id in _translatingIds.value) continue

                    _translatingIds.value = _translatingIds.value + msg.id
                    launch {
                        translator.translateForListener(msg.originalText, msg.sourceLanguage, targetLang)
                            .onSuccess { translated ->
                                _translatedMessages.value = _translatedMessages.value + (cacheKey to translated)
                                if (msg.voiceTranscript) {
                                    audioEngine.speakTranslatedVoice(translated, targetLang)
                                }
                            }
                            .onFailure { err ->
                                _translationError.value = err.localizedMessage ?: "Live translation unavailable."
                            }
                        _translatingIds.value = _translatingIds.value - msg.id
                    }
                }
            }
        }

        // Auto-sweep expired (>24h) pending CP proposals for 100% refund
        viewModelScope.launch {
            combine(userAccount, cpProposalsState) { user, proposals -> user to proposals }
                .collect { (user, proposals) ->
                    if (user != null && proposals.isNotEmpty()) {
                        socialRepo.sweepExpiredProposals(user, proposals)
                    }
                }
        }
    }

    private fun currentUser(): UserAccount? = userAccount.value

    private fun postStatus(message: String) {
        _statusBanner.value = message
    }

    fun dismissStatus() {
        _statusBanner.value = null
    }

    fun dismissWelcomeBanner() {
        _showWelcomeOfficialBanner.value = false
    }

    fun dismissTranslationError() {
        _translationError.value = null
    }

    fun dismissRechargeCelebration() {
        _rechargeCelebration.value = null
    }

    fun initializeNewUserIfNeeded(onboarding: PendingAuthOnboarding) {
        viewModelScope.launch {
            socialRepo.ensureUserProfile(
                displayName = onboarding.displayName,
                country = onboarding.country,
                accountLanguage = onboarding.accountLanguage,
                loginProvider = onboarding.loginProvider,
                phoneNumber = onboarding.phoneNumber
            ).onFailure {
                postStatus(it.localizedMessage ?: "Profile initialization failed")
            }
        }
    }

    fun enterRoom(room: VoiceRoom) {
        val user = currentUser() ?: return
        _activeRoomId.value = room.id
        _showWelcomeOfficialBanner.value = room.officialBoard
        audioEngine.joinZegoRoom(room.id, user.userId, user.displayName)
        viewModelScope.launch {
            roomRepo.enterRoom(room, user)
        }
    }

    fun leaveRoom() {
        val room = activeRoom.value
        val user = currentUser()
        audioEngine.stopStudioMic()
        audioEngine.leaveZegoRoom()
        _activeRoomId.value = null
        if (room != null && user != null) {
            viewModelScope.launch {
                roomRepo.leaveRoom(room, user)
            }
        }
    }

    fun createVoiceRoom(title: String, seatCount: Int, publicRoom: Boolean, pin: String) {
        val user = currentUser() ?: return
        viewModelScope.launch {
            roomRepo.createVoiceRoom(user, title, seatCount, publicRoom, pin)
                .onSuccess { created ->
                    _activeRoomId.value = created.id
                    audioEngine.joinZegoRoom(created.id, user.userId, user.displayName)
                    postStatus("Room \"${created.title}\" is LIVE!")
                }
                .onFailure { postStatus(it.localizedMessage ?: "Could not create room") }
        }
    }

    fun tapSeat(seatIndex: Int) {
        val room = activeRoom.value ?: return
        val user = currentUser() ?: return
        viewModelScope.launch {
            roomRepo.tapSeat(room, user, seatIndex)
                .onSuccess { msg ->
                    postStatus(msg)
                    val stillSeated = msg.startsWith("Seated")
                    if (stillSeated) {
                        audioEngine.startZegoPublishing(room.id, user.userId)
                    } else if (msg.startsWith("Stepped down")) {
                        audioEngine.stopZegoPublishing()
                    }
                }
                .onFailure { postStatus(it.localizedMessage ?: "Seat action failed") }
        }
    }

    fun toggleMic(): Boolean {
        val currentlyActive = audioStatus.value.micActive
        val room = activeRoom.value
        val user = currentUser()
        return if (currentlyActive) {
            audioEngine.stopStudioMic()
            if (room != null && user != null) {
                viewModelScope.launch { roomRepo.toggleSeatMicMute(room, user.userId, true) }
            }
            false
        } else {
            val started = audioEngine.startStudioMic()
            if (started && room != null && user != null) {
                audioEngine.startZegoPublishing(room.id, user.userId)
                viewModelScope.launch { roomRepo.toggleSeatMicMute(room, user.userId, false) }
            }
            started
        }
    }

    fun toggleDeafen() {
        audioEngine.setDeafened(!audioStatus.value.deafened)
    }

    fun speakAndTranslate() {
        val user = currentUser() ?: return
        val room = activeRoom.value ?: return
        audioEngine.startVoiceTranscriptCapture(
            accountLanguage = user.accountLanguage,
            onTranscriptReady = { transcript ->
                viewModelScope.launch {
                    roomRepo.sendRoomMessage(room, user, transcript, voiceTranscript = true)
                }
            },
            onError = { err -> postStatus(err) }
        )
    }

    fun replayTranslatedVoice(text: String) {
        val targetLang = currentUser()?.accountLanguage ?: "English"
        audioEngine.speakTranslatedVoice(text, targetLang)
    }

    fun sendRoomChat(text: String, imageUri: String) {
        val room = activeRoom.value ?: return
        val user = currentUser() ?: return
        viewModelScope.launch {
            val resolvedUri = if (imageUri.isNotBlank() && appContext != null) {
                RumivoCloudMediaHelper.uploadImageOrFallback(
                    context = appContext,
                    rawUriString = imageUri,
                    storagePath = "chat/${room.id}/${currentUserId}_${System.currentTimeMillis()}.jpg"
                ).url
            } else {
                imageUri
            }
            roomRepo.sendRoomMessage(room, user, text, resolvedUri)
                .onFailure { postStatus(it.localizedMessage ?: "Could not send message") }
        }
    }

    fun sendGift(gift: GiftItem, receiverName: String) {
        val room = activeRoom.value ?: return
        val user = currentUser() ?: return
        viewModelScope.launch {
            roomRepo.sendGift(room, user, gift, receiverName)
                .onSuccess { msg ->
                    postStatus(msg)
                    if (gift.isMegaLuxury || gift.coins >= 5_000_000L) {
                        _activeMegaGiftOverlay.value = gift
                        delay(4_500L)
                        if (_activeMegaGiftOverlay.value?.id == gift.id) {
                            _activeMegaGiftOverlay.value = null
                        }
                    }
                }
                .onFailure { postStatus(it.localizedMessage ?: "Gift failed") }
        }
    }

    fun catchRocket() {
        val room = activeRoom.value ?: return
        val user = currentUser() ?: return
        viewModelScope.launch {
            roomRepo.catchRocket(room, user)
                .onSuccess { postStatus(it) }
                .onFailure { postStatus(it.localizedMessage ?: "Rocket catch failed") }
        }
    }

    fun playSoundboard(effect: SoundboardEffect) {
        audioEngine.playSoundboardEffect(effect)
        postStatus("Played ${effect.emoji} ${effect.label}")
    }

    fun toggleMicQueue() {
        val room = activeRoom.value ?: return
        val user = currentUser() ?: return
        viewModelScope.launch {
            roomRepo.toggleMicQueue(room, user)
                .onSuccess { joined ->
                    postStatus(if (joined) "Joined Mic Waitlist" else "Left Mic Waitlist")
                }
                .onFailure { postStatus(it.localizedMessage ?: "Queue update failed") }
        }
    }

    fun updateRoomSettings(
        seatCount: Int,
        coupleMode: Boolean,
        publicRoom: Boolean,
        themeId: String,
        pin: String,
        youtubeTitle: String,
        youtubeUrl: String,
        musicPlaying: Boolean
    ) {
        val room = activeRoom.value ?: return
        viewModelScope.launch {
            roomRepo.updateRoomSettings(room, seatCount, coupleMode, publicRoom, themeId, pin, youtubeTitle, youtubeUrl, musicPlaying)
                .onSuccess { postStatus("Room settings updated") }
                .onFailure { postStatus(it.localizedMessage ?: "Could not update room") }
        }
    }

    fun updateRoomIdentity(title: String, coverUrl: String) {
        val room = activeRoom.value ?: return
        viewModelScope.launch {
            val uploadOutcome = if (coverUrl.isNotBlank() && appContext != null) {
                RumivoCloudMediaHelper.uploadImageOrFallback(
                    context = appContext,
                    rawUriString = coverUrl,
                    storagePath = "rooms/${room.id}/cover_${System.currentTimeMillis()}.jpg"
                )
            } else {
                null
            }
            val finalCover = uploadOutcome?.url ?: coverUrl
            roomRepo.updateRoomIdentity(room, title, finalCover)
                .onSuccess {
                    val note = when {
                        uploadOutcome == null || uploadOutcome.uploadedToCloud -> "Room name & DP updated!"
                        else -> "Room updated! (Enable Firebase Storage for cross-device DP)"
                    }
                    postStatus(note)
                }
                .onFailure { postStatus(it.localizedMessage ?: "Could not update room name/DP") }
        }
    }

    fun manageRoomAdmin(targetUid: String, add: Boolean) {
        val room = activeRoom.value ?: return
        viewModelScope.launch {
            roomRepo.manageRoomAdmin(room, targetUid, add)
                .onSuccess { postStatus(it) }
                .onFailure { postStatus(it.localizedMessage ?: "Admin update failed") }
        }
    }

    fun createMoment(caption: String, imageUri: String) {
        val user = currentUser() ?: return
        viewModelScope.launch {
            val resolvedUri = if (imageUri.isNotBlank() && appContext != null) {
                RumivoCloudMediaHelper.uploadImageOrFallback(
                    context = appContext,
                    rawUriString = imageUri,
                    storagePath = "moments/$currentUserId/post_${System.currentTimeMillis()}.jpg"
                ).url
            } else {
                imageUri
            }
            socialRepo.createMomentPost(user, caption, resolvedUri)
                .onSuccess { postStatus("Moment shared!") }
                .onFailure { postStatus(it.localizedMessage ?: "Post failed") }
        }
    }

    fun toggleLikeMoment(post: MomentPost) {
        viewModelScope.launch {
            socialRepo.toggleLikeMoment(post)
                .onFailure { postStatus(it.localizedMessage ?: "Like failed") }
        }
    }

    fun sendPrivateMessage(recipientUid: String, title: String, body: String) {
        val user = currentUser() ?: return
        viewModelScope.launch {
            socialRepo.sendPrivateMessage(user, recipientUid, title, body)
                .onSuccess { postStatus("Private message sent!") }
                .onFailure { postStatus(it.localizedMessage ?: "Send failed") }
        }
    }

    fun sendCpProposal(target: DirectoryProfile, ringName: String, costCoins: Long) {
        val user = currentUser() ?: return
        viewModelScope.launch {
            socialRepo.sendCpProposal(user, target, ringName, costCoins)
                .onSuccess { postStatus("CP Proposal sent to ${target.displayName}!") }
                .onFailure { postStatus(it.localizedMessage ?: "CP Proposal failed") }
        }
    }

    fun respondToCpProposal(proposal: CpProposal, accept: Boolean) {
        val user = currentUser() ?: return
        viewModelScope.launch {
            socialRepo.respondToCpProposal(user, proposal, accept)
                .onSuccess { postStatus(it) }
                .onFailure { postStatus(it.localizedMessage ?: "Action failed") }
        }
    }

    fun breakUpCp() {
        val user = currentUser() ?: return
        viewModelScope.launch {
            socialRepo.breakUpCp(user)
                .onSuccess { postStatus(it) }
                .onFailure { postStatus(it.localizedMessage ?: "Failed to end CP") }
        }
    }

    fun buyFrame(product: FrameProduct, is30Days: Boolean) {
        val user = currentUser() ?: return
        viewModelScope.launch {
            roomRepo.buyFrame(user, product, is30Days)
                .onSuccess { postStatus("Purchased & equipped ${product.title}!") }
                .onFailure { postStatus(it.localizedMessage ?: "Purchase failed") }
        }
    }

    fun equipFrame(frameId: String) {
        viewModelScope.launch {
            socialRepo.equipFrame(frameId)
                .onSuccess { postStatus("Frame equipped!") }
                .onFailure { postStatus(it.localizedMessage ?: "Equip failed") }
        }
    }

    fun completeInrRecharge(pkg: RechargePackage, paymentReference: String = "") {
        val user = currentUser() ?: return
        viewModelScope.launch {
            roomRepo.completeInrRecharge(user, pkg, paymentReference)
                .onSuccess { extras ->
                    _rechargeCelebration.value = RechargeCelebration(pkg, extras)
                }
                .onFailure { postStatus(it.localizedMessage ?: "Recharge failed") }
        }
    }

    fun reportPaymentStatus(message: String) {
        postStatus(message)
    }

    fun playCoinMiniGame() {
        val user = currentUser() ?: return
        viewModelScope.launch {
            roomRepo.playCoinMiniGame(user)
                .onSuccess { (won, gamerUnlocked) ->
                    val gamerMsg = if (gamerUnlocked) " • Glowing GAMER Tag Activated!" else ""
                    postStatus("🎮 Coin Spin Result: Won ${com.example.data.RumivoCatalogs.formatCoins(won)} Coins!$gamerMsg")
                }
                .onFailure { postStatus(it.localizedMessage ?: "Game failed") }
        }
    }

    fun completePostLoginCountryAndLanguage(language: String, country: String) {
        val user = currentUser() ?: return
        viewModelScope.launch {
            socialRepo.updateLanguageAndCountry(language, country)
                .onSuccess {
                    socialRepo.markFirstEntryCompleted()
                    if (!didAutoRouteFirstUser) {
                        didAutoRouteFirstUser = true
                        _showWelcomeOfficialBanner.value = true
                        _activeRoomId.value = "official_board"
                        audioEngine.joinZegoRoom("official_board", currentUserId, user.displayName)
                    }
                    postStatus("Country ($country) & Language ($language) saved! Welcome to RUMIVO.")
                }
                .onFailure { postStatus(it.localizedMessage ?: "Could not save selection") }
        }
    }

    fun updateLanguageAndCountry(language: String, country: String) {
        viewModelScope.launch {
            socialRepo.updateLanguageAndCountry(language, country)
                .onSuccess { postStatus("Updated: $country • $language") }
                .onFailure { postStatus(it.localizedMessage ?: "Update failed") }
        }
    }

    fun updateDisplayName(newName: String) {
        viewModelScope.launch {
            socialRepo.updateDisplayName(newName)
                .onSuccess { postStatus("Name updated to ${newName.trim()}!") }
                .onFailure { postStatus(it.localizedMessage ?: "Name update failed") }
        }
    }

    fun updateAvatar(uri: String, asAnimatedGif: Boolean) {
        val vip = currentUser()?.effectiveVipLevel() ?: 0
        if (asAnimatedGif && vip < 12) {
            postStatus("Animated GIF Profile Pictures are exclusive to VIP 12 users.")
            return
        }
        viewModelScope.launch {
            val ext = if (asAnimatedGif) "gif" else "jpg"
            val uploadOutcome = if (uri.isNotBlank() && appContext != null) {
                RumivoCloudMediaHelper.uploadImageOrFallback(
                    context = appContext,
                    rawUriString = uri,
                    storagePath = "users/$currentUserId/avatar_${System.currentTimeMillis()}.$ext",
                    isAnimatedGif = asAnimatedGif
                )
            } else {
                null
            }
            val finalUri = uploadOutcome?.url ?: uri
            socialRepo.updateAvatarUri(finalUri, asAnimatedGif, vip)
                .onSuccess {
                    val base = if (asAnimatedGif) "VIP 12 Animated GIF DP updated!" else "Profile avatar updated!"
                    val suffix = if (uploadOutcome != null && !uploadOutcome.uploadedToCloud) {
                        " (Local preview; enable Firebase Storage for all devices)"
                    } else ""
                    postStatus(base + suffix)
                }
                .onFailure { postStatus(it.localizedMessage ?: "Avatar update failed") }
        }
    }

    fun superAdminUpdateUserByDigitalId(
        digitalId: String,
        vipLevel: Int?,
        gamerTag: Boolean?,
        grantLv100: Boolean?,
        customNameFrameText: String?,
        specialFrameId: String?,
        banned: Boolean?
    ) {
        viewModelScope.launch {
            roomRepo.superAdminUpdateUserByDigitalId(
                digitalId, vipLevel, gamerTag, grantLv100, customNameFrameText, specialFrameId, banned
            )
                .onSuccess { postStatus(it) }
                .onFailure { postStatus(it.localizedMessage ?: "Admin update failed") }
        }
    }

    fun superAdminToggleRoomPublic(room: VoiceRoom, publicRoom: Boolean) {
        viewModelScope.launch {
            roomRepo.superAdminToggleRoomPublic(room, publicRoom)
                .onSuccess { postStatus("${room.title} is now ${if (publicRoom) "PUBLIC" else "PRIVATE"}") }
                .onFailure { postStatus(it.localizedMessage ?: "Room update failed") }
        }
    }

    fun superAdminUpdatePlatformConfig(upiId: String, merchantName: String, boardTitle: String) {
        viewModelScope.launch {
            roomRepo.superAdminUpdatePlatformConfig(upiId, merchantName, boardTitle)
                .onSuccess { postStatus("Official UPI & Board settings saved!") }
                .onFailure { postStatus(it.localizedMessage ?: "Config save failed") }
        }
    }

    fun createAgency(agencyName: String) {
        val user = currentUser() ?: return
        viewModelScope.launch {
            roomRepo.createAgency(user, agencyName)
                .onSuccess { postStatus("Agency \"$agencyName\" submitted!") }
                .onFailure { postStatus(it.localizedMessage ?: "Agency creation failed") }
        }
    }

    fun approveAgency(agencyId: String, approve: Boolean) {
        viewModelScope.launch {
            roomRepo.approveAgency(agencyId, approve)
                .onSuccess { postStatus(if (approve) "Agency Approved!" else "Agency Suspended") }
                .onFailure { postStatus(it.localizedMessage ?: "Action failed") }
        }
    }

    fun approveHostIntoAgency(agency: Agency, digitalId: String, shift: String, targetCoins: Long) {
        viewModelScope.launch {
            roomRepo.approveHostIntoAgency(agency, digitalId, shift, targetCoins)
                .onSuccess { postStatus(it) }
                .onFailure { postStatus(it.localizedMessage ?: "Host onboarding failed") }
        }
    }

    fun submitHostRequest(requestType: String, details: String) {
        val user = currentUser() ?: return
        viewModelScope.launch {
            roomRepo.submitHostRequest(user, requestType, details)
                .onSuccess { postStatus("Request submitted to Master Super Admin!") }
                .onFailure { postStatus(it.localizedMessage ?: "Submit failed") }
        }
    }

    fun resolveHostRequest(requestId: String, approve: Boolean) {
        viewModelScope.launch {
            roomRepo.resolveHostRequest(requestId, approve)
                .onSuccess { postStatus(if (approve) "Request Approved!" else "Request Rejected") }
                .onFailure { postStatus(it.localizedMessage ?: "Resolution failed") }
        }
    }

    fun toggleAmbientMusic(play: Boolean) {
        audioEngine.toggleAmbientMusic(play)
    }

    fun toggleFollow(target: DirectoryProfile) {
        val user = currentUser() ?: return
        val currentlyFollowing = followingState.value.any { it.targetUid == target.userId }
        viewModelScope.launch {
            safetyRepo.toggleFollow(user, target, currentlyFollowing)
                .onSuccess { nowFollowing ->
                    postStatus(if (nowFollowing) "Following ${target.displayName}!" else "Unfollowed ${target.displayName}.")
                }
                .onFailure { postStatus(it.localizedMessage ?: "Follow action failed") }
        }
    }

    fun blockUser(targetUid: String, targetName: String) {
        viewModelScope.launch {
            safetyRepo.blockUser(targetUid, targetName)
                .onSuccess { postStatus("Blocked $targetName. Their content is now hidden.") }
                .onFailure { postStatus(it.localizedMessage ?: "Block failed") }
        }
    }

    fun unblockUser(targetUid: String, targetName: String) {
        viewModelScope.launch {
            safetyRepo.unblockUser(targetUid)
                .onSuccess { postStatus("Unblocked $targetName.") }
                .onFailure { postStatus(it.localizedMessage ?: "Unblock failed") }
        }
    }

    fun submitReport(
        targetType: String,
        targetId: String,
        targetName: String,
        reason: String,
        details: String
    ) {
        val user = currentUser() ?: return
        viewModelScope.launch {
            safetyRepo.submitReport(user, targetType, targetId, targetName, reason, details)
                .onSuccess { postStatus("Report submitted. Our safety team will review it.") }
                .onFailure { postStatus(it.localizedMessage ?: "Report failed") }
        }
    }

    fun resolveReport(reportId: String, resolve: Boolean) {
        viewModelScope.launch {
            safetyRepo.resolveReport(reportId, resolve)
                .onSuccess { postStatus(if (resolve) "Report marked Resolved." else "Report Dismissed.") }
                .onFailure { postStatus(it.localizedMessage ?: "Action failed") }
        }
    }

    fun deleteMyAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            safetyRepo.deleteMyAccount()
                .onSuccess {
                    audioEngine.release()
                    onDeleted()
                }
                .onFailure { postStatus(it.localizedMessage ?: "Account deletion failed") }
        }
    }

    fun kickSeat(seatIndex: Int) {
        val room = activeRoom.value ?: return
        viewModelScope.launch {
            roomRepo.kickSeat(room, seatIndex)
                .onSuccess { postStatus(it) }
                .onFailure { postStatus(it.localizedMessage ?: "Kick failed") }
        }
    }

    fun toggleSeatLock(seatIndex: Int) {
        val room = activeRoom.value ?: return
        viewModelScope.launch {
            roomRepo.toggleSeatLock(room, seatIndex)
                .onSuccess { postStatus(it) }
                .onFailure { postStatus(it.localizedMessage ?: "Seat lock failed") }
        }
    }

    fun startPkBattle(opponentName: String, durationMinutes: Int) {
        val room = activeRoom.value ?: return
        viewModelScope.launch {
            roomRepo.startPkBattle(room, opponentName, durationMinutes)
                .onSuccess { postStatus(it) }
                .onFailure { postStatus(it.localizedMessage ?: "Could not start PK Battle") }
        }
    }

    fun endPkBattle() {
        val room = activeRoom.value ?: return
        viewModelScope.launch {
            roomRepo.endPkBattle(room)
                .onSuccess { postStatus(it) }
                .onFailure { postStatus(it.localizedMessage ?: "Could not end PK Battle") }
        }
    }

    fun claimDailyCheckIn(todayKey: String) {
        val user = currentUser() ?: return
        viewModelScope.launch {
            roomRepo.claimDailyCheckIn(user, todayKey)
                .onSuccess { postStatus(it) }
                .onFailure { postStatus(it.localizedMessage ?: "Check-in failed") }
        }
    }

    fun equipEntryEffect(effect: EntryEffectOption) {
        val user = currentUser() ?: return
        viewModelScope.launch {
            roomRepo.equipEntryEffect(user, effect)
                .onSuccess { postStatus("Equipped ${effect.emoji} ${effect.name}!") }
                .onFailure { postStatus(it.localizedMessage ?: "Cannot equip effect") }
        }
    }

    fun submitUpiRechargeRequest(pkg: RechargePackage, utrNumber: String) {
        val user = currentUser() ?: return
        viewModelScope.launch {
            roomRepo.submitUpiRechargeRequest(user, pkg, utrNumber)
                .onSuccess { postStatus("UTR submitted! Owner Admin will verify & credit ${pkg.label}.") }
                .onFailure { postStatus(it.localizedMessage ?: "UTR submission failed") }
        }
    }

    fun resolveRechargeRequest(request: RechargeRequest, approve: Boolean) {
        viewModelScope.launch {
            roomRepo.resolveRechargeRequest(request, approve)
                .onSuccess { postStatus(it) }
                .onFailure { postStatus(it.localizedMessage ?: "Action failed") }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}

