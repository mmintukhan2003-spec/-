package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.RumivoTranslator
import com.example.audio.StudioAudioEngine
import com.example.data.RoomAndEconomyRepository
import com.example.data.SocialAndSafetyRepository
import com.example.data.UserAndSocialRepository
import com.example.data.configureAppCheck
import com.example.payment.RazorpayOutcome
import com.example.payment.RazorpayPaymentBridge
import com.example.ui.PendingAuthOnboarding
import com.example.ui.RumivoViewModel
import com.example.ui.admin.HostAgencyPanelScreen
import com.example.ui.admin.SuperAdminPanelScreen
import com.example.ui.auth.CountryAndLanguageSetupScreen
import com.example.ui.auth.RumivoBrandSplashScreen
import com.example.ui.auth.RumivoLoginScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOutRumivo
import com.example.ui.components.GlobalMegaGiftBanner
import com.example.ui.components.RoyalBackdrop
import com.example.ui.economy.CpSpaceScreen
import com.example.ui.economy.FrameMallScreen
import com.example.ui.economy.RechargeCelebrationDialog
import com.example.ui.economy.RechargeScreen
import com.example.ui.home.HomeRoomsScreen
import com.example.ui.messages.MessagesInboxScreen
import com.example.ui.moments.MomentsFeedScreen
import com.example.ui.profile.ProfileMeScreen
import com.example.ui.room.MegaGiftFullScreenOverlay
import com.example.ui.room.VoiceRoomScreen
import com.example.ui.social.BackpackCheckInScreen
import com.example.ui.social.DiscoverSearchScreen
import com.example.ui.social.LeaderboardScreen
import com.example.ui.social.SafetyAndLegalScreen
import com.example.ui.studio.RumivoStudioScreen
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.RoyalBlueElevated
import com.example.ui.theme.RoyalNavyBg
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.RumivoTheme
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextSilverBlue
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener

private enum class RumivoSubRoute {
    NONE,
    RECHARGE,
    FRAME_MALL,
    CP_SPACE,
    HOST_AGENCY_PANEL,
    SUPER_ADMIN_PANEL,
    DISCOVER,
    LEADERBOARD,
    BACKPACK,
    STUDIO,
    SAFETY_LEGAL
}

private data class RumivoNavItem(
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

private val rumivoNavItems = listOf(
    RumivoNavItem("Home", Icons.Default.GraphicEq, "nav_tab_home"),
    RumivoNavItem("Moments", Icons.Default.AutoAwesome, "nav_tab_moments"),
    RumivoNavItem("Messages", Icons.Default.Mail, "nav_tab_messages"),
    RumivoNavItem("Me", Icons.Default.Person, "nav_tab_me")
)

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        RazorpayPaymentBridge.preload(applicationContext)
        enableEdgeToEdge()
        setContent {
            RumivoTheme {
                RumivoRootApp()
            }
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        RazorpayPaymentBridge.onPaymentSuccess(razorpayPaymentId ?: paymentData?.paymentId)
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        RazorpayPaymentBridge.onPaymentError(code, response)
    }
}

@Composable
private fun RumivoRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var splashDone by remember { mutableStateOf(false) }
    var firebaseUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var pendingOnboarding by remember { mutableStateOf<PendingAuthOnboarding?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            firebaseUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { firebaseUser = Firebase.auth.currentUser },
                onUnauthenticated = { },
                scope = scope
            )
        }
    }

    if (!splashDone) {
        RumivoBrandSplashScreen(onSplashFinished = { splashDone = true })
        return
    }

    val activeAuthUser = firebaseUser
    if (activeAuthUser == null) {
        RumivoLoginScreen(
            onAuthCompleted = { onboarding ->
                pendingOnboarding = onboarding
                firebaseUser = Firebase.auth.currentUser
            }
        )
    } else {
        RumivoAuthenticatedShell(
            firebaseUser = activeAuthUser,
            pendingOnboarding = pendingOnboarding,
            onConsumePendingOnboarding = { pendingOnboarding = null },
            onSignOut = {
                signOutRumivo(credentialManager, scope) {
                    pendingOnboarding = null
                    firebaseUser = null
                }
            }
        )
    }
}

@Composable
private fun RumivoAuthenticatedShell(
    firebaseUser: FirebaseUser,
    pendingOnboarding: PendingAuthOnboarding?,
    onConsumePendingOnboarding: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val isOwnerAdmin = remember(firebaseUser.email) {
        firebaseUser.email.equals("mmintukhan2003@gmail.com", ignoreCase = true)
    }

    val viewModel: RumivoViewModel = viewModel(
        key = "rumivo_vm_${firebaseUser.uid}",
        factory = remember(firebaseUser.uid, isOwnerAdmin) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
                    val socialRepo = UserAndSocialRepository(db)
                    val roomRepo = RoomAndEconomyRepository(db, socialRepo)
                    val safetyRepo = SocialAndSafetyRepository(db)
                    val audioEngine = StudioAudioEngine(context.applicationContext)
                    val translator = RumivoTranslator()
                    return RumivoViewModel(
                        socialRepo = socialRepo,
                        roomRepo = roomRepo,
                        safetyRepo = safetyRepo,
                        audioEngine = audioEngine,
                        translator = translator,
                        currentUserId = firebaseUser.uid,
                        isOwnerAdmin = isOwnerAdmin,
                        appContext = context.applicationContext
                    ) as T
                }
            }
        }
    )

    LaunchedEffect(pendingOnboarding, firebaseUser.uid) {
        val onboarding = pendingOnboarding ?: PendingAuthOnboarding(
            displayName = firebaseUser.displayName ?: "Royal Guest",
            country = "India",
            accountLanguage = "English",
            loginProvider = "GOOGLE"
        )
        viewModel.initializeNewUserIfNeeded(onboarding)
        com.example.notifications.RumivoMessagingService.syncCurrentToken(context.applicationContext)
        if (pendingOnboarding != null) {
            onConsumePendingOnboarding()
        }
    }

    LaunchedEffect(Unit) {
        RazorpayPaymentBridge.outcomes.collect { outcome ->
            when (outcome) {
                is RazorpayOutcome.Success -> {
                    viewModel.completeInrRecharge(outcome.pkg, outcome.paymentId)
                }
                is RazorpayOutcome.Failure -> {
                    viewModel.reportPaymentStatus("Payment cancelled or failed: ${outcome.message}")
                }
            }
        }
    }

    val userAccount by viewModel.userAccount.collectAsStateWithLifecycle()
    val roomsState by viewModel.roomsState.collectAsStateWithLifecycle()
    val activeRoom by viewModel.activeRoom.collectAsStateWithLifecycle()
    val activeRoomMessages by viewModel.activeRoomMessages.collectAsStateWithLifecycle()
    val translatedMessages by viewModel.translatedMessages.collectAsStateWithLifecycle()
    val translatingIds by viewModel.translatingIds.collectAsStateWithLifecycle()
    val translationError by viewModel.translationError.collectAsStateWithLifecycle()
    val audioStatus by viewModel.audioStatus.collectAsStateWithLifecycle()
    val zegoLiveStatus by viewModel.zegoLiveStatus.collectAsStateWithLifecycle()
    val momentsState by viewModel.momentsState.collectAsStateWithLifecycle()
    val inboxMessages by viewModel.inboxMessagesState.collectAsStateWithLifecycle()
    val cpProposals by viewModel.cpProposalsState.collectAsStateWithLifecycle()
    val directory by viewModel.directoryState.collectAsStateWithLifecycle()
    val agencies by viewModel.agenciesState.collectAsStateWithLifecycle()
    val hostRequests by viewModel.hostRequestsState.collectAsStateWithLifecycle()
    val platformConfig by viewModel.platformConfig.collectAsStateWithLifecycle()
    val platformTreasury by viewModel.platformTreasury.collectAsStateWithLifecycle()
    val following by viewModel.followingState.collectAsStateWithLifecycle()
    val blockedUsers by viewModel.blockedUsersState.collectAsStateWithLifecycle()
    val safetyReports by viewModel.reportsState.collectAsStateWithLifecycle()
    val rechargeRequests by viewModel.rechargeRequestsState.collectAsStateWithLifecycle()
    val blockedUids = remember(blockedUsers) { blockedUsers.map { it.blockedUid }.toSet() }
    val showWelcomeBanner by viewModel.showWelcomeOfficialBanner.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val rechargeCelebration by viewModel.rechargeCelebration.collectAsStateWithLifecycle()
    val activeGlobalBanner by viewModel.activeGlobalBanner.collectAsStateWithLifecycle()
    val activeMegaGift by viewModel.activeMegaGiftOverlay.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var subRoute by remember { mutableStateOf(RumivoSubRoute.NONE) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissStatus()
        }
    }

    val allRooms = remember(roomsState) {
        (roomsState as? com.example.ui.UiState.Success)?.data ?: emptyList()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val account = userAccount
        if (account != null && !account.firstEntryCompleted) {
            CountryAndLanguageSetupScreen(
                user = account,
                onConfirm = { lang, country ->
                    viewModel.completePostLoginCountryAndLanguage(lang, country)
                }
            )
        } else if (subRoute != RumivoSubRoute.NONE) {
            when (subRoute) {
                RumivoSubRoute.RECHARGE -> RechargeScreen(
                    user = account,
                    platformConfig = platformConfig,
                    rechargeRequests = rechargeRequests,
                    onCompleteRecharge = { pkg -> viewModel.completeInrRecharge(pkg) },
                    onSubmitUtrRequest = { pkg, utr -> viewModel.submitUpiRechargeRequest(pkg, utr) },
                    onPaymentError = { msg -> viewModel.reportPaymentStatus(msg) },
                    onBack = { subRoute = RumivoSubRoute.NONE }
                )
                RumivoSubRoute.FRAME_MALL -> FrameMallScreen(
                    user = account,
                    onBuyFrame = { product, is30Days -> viewModel.buyFrame(product, is30Days) },
                    onEquipFrame = { frameId -> viewModel.equipFrame(frameId) },
                    onOpenRecharge = { subRoute = RumivoSubRoute.RECHARGE },
                    onBack = { subRoute = RumivoSubRoute.NONE }
                )
                RumivoSubRoute.CP_SPACE -> CpSpaceScreen(
                    user = account,
                    directory = directory,
                    cpProposals = cpProposals,
                    onSendCpProposal = { target, ringName, cost -> viewModel.sendCpProposal(target, ringName, cost) },
                    onRespondCpProposal = { proposal, accept -> viewModel.respondToCpProposal(proposal, accept) },
                    onBreakUpCp = { viewModel.breakUpCp() },
                    onBack = { subRoute = RumivoSubRoute.NONE }
                )
                RumivoSubRoute.HOST_AGENCY_PANEL -> HostAgencyPanelScreen(
                    user = account,
                    rooms = allRooms,
                    agencies = agencies,
                    hostRequests = hostRequests,
                    onCreateAgency = { name -> viewModel.createAgency(name) },
                    onApproveHostIntoAgency = { agency, digitalId, shift, target ->
                        viewModel.approveHostIntoAgency(agency, digitalId, shift, target)
                    },
                    onSubmitHostRequest = { type, details -> viewModel.submitHostRequest(type, details) },
                    onBack = { subRoute = RumivoSubRoute.NONE }
                )
                RumivoSubRoute.SUPER_ADMIN_PANEL -> SuperAdminPanelScreen(
                    isOwnerAdmin = isOwnerAdmin,
                    treasury = platformTreasury,
                    platformConfig = platformConfig,
                    rooms = allRooms,
                    directory = directory,
                    agencies = agencies,
                    hostRequests = hostRequests,
                    onUpdateUserByDigitalId = { digitalId, vipLevel, gamerTag, grantLv100, customNameFrameText, specialFrameId, banned ->
                        viewModel.superAdminUpdateUserByDigitalId(
                            digitalId, vipLevel, gamerTag, grantLv100, customNameFrameText, specialFrameId, banned
                        )
                    },
                    onToggleRoomPublic = { room, isPublic -> viewModel.superAdminToggleRoomPublic(room, isPublic) },
                    onUpdatePlatformConfig = { upiId, merchantName, boardTitle ->
                        viewModel.superAdminUpdatePlatformConfig(upiId, merchantName, boardTitle)
                    },
                    onApproveAgency = { agencyId, approve -> viewModel.approveAgency(agencyId, approve) },
                    onResolveHostRequest = { requestId, approve -> viewModel.resolveHostRequest(requestId, approve) },
                    rechargeRequests = rechargeRequests,
                    safetyReports = safetyReports,
                    onResolveRechargeRequest = { req, approve -> viewModel.resolveRechargeRequest(req, approve) },
                    onResolveReport = { reportId, resolve -> viewModel.resolveReport(reportId, resolve) },
                    onBack = { subRoute = RumivoSubRoute.NONE }
                )
                RumivoSubRoute.DISCOVER -> DiscoverSearchScreen(
                    user = account,
                    directory = directory,
                    rooms = allRooms,
                    following = following,
                    blockedUids = blockedUids,
                    onToggleFollow = { target -> viewModel.toggleFollow(target) },
                    onBlockUser = { uid, name -> viewModel.blockUser(uid, name) },
                    onReportUser = { targetId, targetName, reason, details ->
                        viewModel.submitReport("USER", targetId, targetName, reason, details)
                    },
                    onEnterRoom = { room ->
                        subRoute = RumivoSubRoute.NONE
                        viewModel.enterRoom(room)
                    },
                    onBack = { subRoute = RumivoSubRoute.NONE }
                )
                RumivoSubRoute.LEADERBOARD -> LeaderboardScreen(
                    directory = directory,
                    rooms = allRooms,
                    onEnterRoom = { room ->
                        subRoute = RumivoSubRoute.NONE
                        viewModel.enterRoom(room)
                    },
                    onBack = { subRoute = RumivoSubRoute.NONE }
                )
                RumivoSubRoute.BACKPACK -> BackpackCheckInScreen(
                    user = account,
                    onClaimCheckIn = { todayKey -> viewModel.claimDailyCheckIn(todayKey) },
                    onEquipFrame = { frameId -> viewModel.equipFrame(frameId) },
                    onEquipEntryEffect = { effect -> viewModel.equipEntryEffect(effect) },
                    onBack = { subRoute = RumivoSubRoute.NONE }
                )
                RumivoSubRoute.STUDIO -> RumivoStudioScreen(
                    onBack = { subRoute = RumivoSubRoute.NONE }
                )
                RumivoSubRoute.SAFETY_LEGAL -> SafetyAndLegalScreen(
                    blockedUsers = blockedUsers,
                    onUnblockUser = { uid, name -> viewModel.unblockUser(uid, name) },
                    onDeleteAccount = { viewModel.deleteMyAccount(onDeleted = onSignOut) },
                    onNotify = { msg -> viewModel.reportPaymentStatus(msg) },
                    onBack = { subRoute = RumivoSubRoute.NONE }
                )
                RumivoSubRoute.NONE -> Unit
            }
        } else if (activeRoom != null) {
            val currentRoom = activeRoom!!
            VoiceRoomScreen(
                room = currentRoom,
                user = account,
                isOwnerAdmin = isOwnerAdmin,
                messages = activeRoomMessages,
                translatedMessages = translatedMessages,
                translatingIds = translatingIds,
                translationError = translationError,
                audioStatus = audioStatus,
                zegoLiveStatus = zegoLiveStatus,
                directory = directory,
                showWelcomeBanner = showWelcomeBanner,
                activeMegaGift = activeMegaGift,
                onDismissWelcomeBanner = { viewModel.dismissWelcomeBanner() },
                onDismissTranslationError = { viewModel.dismissTranslationError() },
                onReplayTranslatedVoice = { text -> viewModel.replayTranslatedVoice(text) },
                onQuickResizeSeats = { seats ->
                    viewModel.updateRoomSettings(
                        seatCount = seats,
                        coupleMode = currentRoom.coupleModeEnabled,
                        publicRoom = currentRoom.publicRoom,
                        themeId = currentRoom.themeId,
                        pin = currentRoom.passwordPin,
                        youtubeTitle = currentRoom.youtubeTitle,
                        youtubeUrl = currentRoom.youtubeUrl,
                        musicPlaying = currentRoom.musicPlaying
                    )
                },
                onQuickToggleCoupleMode = { couple ->
                    viewModel.updateRoomSettings(
                        seatCount = currentRoom.seatCount,
                        coupleMode = couple,
                        publicRoom = currentRoom.publicRoom,
                        themeId = currentRoom.themeId,
                        pin = currentRoom.passwordPin,
                        youtubeTitle = currentRoom.youtubeTitle,
                        youtubeUrl = currentRoom.youtubeUrl,
                        musicPlaying = currentRoom.musicPlaying
                    )
                },
                onLeaveRoom = { viewModel.leaveRoom() },
                onTapSeat = { seatIdx -> viewModel.tapSeat(seatIdx) },
                onToggleMic = { viewModel.toggleMic() },
                onToggleDeafen = { viewModel.toggleDeafen() },
                onSpeakAndTranslate = { viewModel.speakAndTranslate() },
                onSendChat = { text, imageUri -> viewModel.sendRoomChat(text, imageUri) },
                onSendGift = { gift, receiver -> viewModel.sendGift(gift, receiver) },
                onCatchRocket = { viewModel.catchRocket() },
                onPlaySoundboard = { effect -> viewModel.playSoundboard(effect) },
                onToggleMicQueue = { viewModel.toggleMicQueue() },
                onUpdateRoomSettings = { seatCount, coupleMode, publicRoom, themeId, pin, ytTitle, ytUrl, musicPlaying ->
                    viewModel.updateRoomSettings(
                        seatCount, coupleMode, publicRoom, themeId, pin, ytTitle, ytUrl, musicPlaying
                    )
                },
                onUpdateRoomIdentity = { newTitle, newCoverUrl ->
                    viewModel.updateRoomIdentity(newTitle, newCoverUrl)
                },
                onManageAdmin = { targetUid, add -> viewModel.manageRoomAdmin(targetUid, add) },
                onOpenRecharge = { subRoute = RumivoSubRoute.RECHARGE },
                blockedUids = blockedUids,
                onStartPkBattle = { opponent, mins -> viewModel.startPkBattle(opponent, mins) },
                onEndPkBattle = { viewModel.endPkBattle() },
                onKickSeat = { seatIdx -> viewModel.kickSeat(seatIdx) },
                onToggleLockSeat = { seatIdx -> viewModel.toggleSeatLock(seatIdx) },
                onBlockUser = { uid, name -> viewModel.blockUser(uid, name) },
                onReportRoom = { reason, details ->
                    viewModel.submitReport("ROOM", currentRoom.id, currentRoom.title, reason, details)
                },
                onToggleAmbientMusic = { play -> viewModel.toggleAmbientMusic(play) }
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 840.dp
                if (useNavRail) {
                    RoyalBackdrop {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        ) {
                            NavigationRail(
                                containerColor = RoyalNavyDeep,
                                contentColor = BurnishedGold
                            ) {
                                rumivoNavItems.forEachIndexed { index, item ->
                                    NavigationRailItem(
                                        selected = selectedTab == index,
                                        onClick = { selectedTab = index },
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = OnGoldDark,
                                            selectedTextColor = BurnishedGold,
                                            indicatorColor = BurnishedGold,
                                            unselectedIconColor = TextSilverBlue,
                                            unselectedTextColor = TextSilverBlue
                                        ),
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                RumivoTabContent(
                                    selectedTab = selectedTab,
                                    viewModel = viewModel,
                                    onOpenSubRoute = { subRoute = it },
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                } else {
                    Scaffold(
                        containerColor = RoyalNavyBg,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            NavigationBar(
                                containerColor = RoyalNavyDeep,
                                contentColor = BurnishedGold
                            ) {
                                rumivoNavItems.forEachIndexed { index, item ->
                                    NavigationBarItem(
                                        selected = selectedTab == index,
                                        onClick = { selectedTab = index },
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = OnGoldDark,
                                            selectedTextColor = BurnishedGold,
                                            indicatorColor = BurnishedGold,
                                            unselectedIconColor = TextSilverBlue,
                                            unselectedTextColor = TextSilverBlue
                                        ),
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        RoyalBackdrop(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(innerPadding)
                        ) {
                            RumivoTabContent(
                                selectedTab = selectedTab,
                                viewModel = viewModel,
                                onOpenSubRoute = { subRoute = it },
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }

        // Global 6-Second Mega Gift Broadcast Banner across the top of any screen/room
        GlobalMegaGiftBanner(
            broadcast = activeGlobalBanner,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        )

        // Mega Luxury Fullscreen Overlay
        MegaGiftFullScreenOverlay(gift = activeMegaGift)

        // Snackbar notifications
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 72.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = RoyalBlueElevated,
                contentColor = TextIvory
            )
        }

        // Recharge Celebration Dialog
        val celebration = rechargeCelebration
        if (celebration != null) {
            RechargeCelebrationDialog(
                celebration = celebration,
                onDismiss = { viewModel.dismissRechargeCelebration() }
            )
        }
    }
}

@Composable
private fun RumivoTabContent(
    selectedTab: Int,
    viewModel: RumivoViewModel,
    onOpenSubRoute: (RumivoSubRoute) -> Unit,
    onSignOut: () -> Unit
) {
    val userAccount by viewModel.userAccount.collectAsStateWithLifecycle()
    val roomsState by viewModel.roomsState.collectAsStateWithLifecycle()
    val momentsState by viewModel.momentsState.collectAsStateWithLifecycle()
    val inboxMessages by viewModel.inboxMessagesState.collectAsStateWithLifecycle()
    val cpProposals by viewModel.cpProposalsState.collectAsStateWithLifecycle()
    val directory by viewModel.directoryState.collectAsStateWithLifecycle()

    val blockedUsers by viewModel.blockedUsersState.collectAsStateWithLifecycle()
    val blockedUids = remember(blockedUsers) { blockedUsers.map { it.blockedUid }.toSet() }

    when (selectedTab) {
        0 -> HomeRoomsScreen(
            user = userAccount,
            roomsState = roomsState,
            onEnterRoom = { room -> viewModel.enterRoom(room) },
            onCreateRoom = { title, seats, publicRoom, pin ->
                viewModel.createVoiceRoom(title, seats, publicRoom, pin)
            },
            onUpdateLanguageAndCountry = { lang, country ->
                viewModel.updateLanguageAndCountry(lang, country)
            },
            onOpenRecharge = { onOpenSubRoute(RumivoSubRoute.RECHARGE) },
            onOpenDiscover = { onOpenSubRoute(RumivoSubRoute.DISCOVER) },
            onOpenLeaderboard = { onOpenSubRoute(RumivoSubRoute.LEADERBOARD) },
            onOpenBackpack = { onOpenSubRoute(RumivoSubRoute.BACKPACK) }
        )
        1 -> MomentsFeedScreen(
            user = userAccount,
            momentsState = momentsState,
            directory = directory,
            blockedUids = blockedUids,
            onCreateMoment = { caption, imageUri -> viewModel.createMoment(caption, imageUri) },
            onToggleLike = { post -> viewModel.toggleLikeMoment(post) },
            onBlockUser = { uid, name -> viewModel.blockUser(uid, name) },
            onReportPost = { targetId, targetName, reason, details ->
                viewModel.submitReport("MOMENT", targetId, targetName, reason, details)
            }
        )
        2 -> MessagesInboxScreen(
            user = userAccount,
            inboxMessages = inboxMessages,
            cpProposals = cpProposals,
            directory = directory,
            onRespondCpProposal = { proposal, accept -> viewModel.respondToCpProposal(proposal, accept) },
            onSendPrivateMessage = { recipientUid, title, body ->
                viewModel.sendPrivateMessage(recipientUid, title, body)
            },
            onSendCpProposal = { target, ringName, cost ->
                viewModel.sendCpProposal(target, ringName, cost)
            }
        )
        else -> ProfileMeScreen(
            user = userAccount,
            onOpenRecharge = { onOpenSubRoute(RumivoSubRoute.RECHARGE) },
            onOpenFrameMall = { onOpenSubRoute(RumivoSubRoute.FRAME_MALL) },
            onOpenCpSpace = { onOpenSubRoute(RumivoSubRoute.CP_SPACE) },
            onOpenHostAgencyPanel = { onOpenSubRoute(RumivoSubRoute.HOST_AGENCY_PANEL) },
            onOpenSuperAdminPanel = { onOpenSubRoute(RumivoSubRoute.SUPER_ADMIN_PANEL) },
            onOpenBackpack = { onOpenSubRoute(RumivoSubRoute.BACKPACK) },
            onOpenStudio = { onOpenSubRoute(RumivoSubRoute.STUDIO) },
            onOpenSafetyLegal = { onOpenSubRoute(RumivoSubRoute.SAFETY_LEGAL) },
            onUpdateLanguageAndCountry = { lang, country ->
                viewModel.updateLanguageAndCountry(lang, country)
            },
            onUpdateDisplayName = { newName -> viewModel.updateDisplayName(newName) },
            onUpdateAvatar = { uri, isAnimatedGif -> viewModel.updateAvatar(uri, isAnimatedGif) },
            onEquipFrame = { frameId -> viewModel.equipFrame(frameId) },
            onPlayCoinGame = { viewModel.playCoinMiniGame() },
            onSignOut = onSignOut
        )
    }
}
