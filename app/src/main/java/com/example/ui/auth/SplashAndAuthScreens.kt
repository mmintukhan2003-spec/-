package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.RumivoCatalogs
import com.example.data.UserAccount
import com.example.ui.PendingAuthOnboarding
import com.example.ui.components.CopyActionChip
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.RoyalBackdrop
import com.example.ui.components.RoyalGlassCard
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.DeepAntiqueGold
import com.example.ui.theme.LightChampagneGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OnGoldDark
import com.example.ui.theme.RoyalBlueBorder
import com.example.ui.theme.RoyalBlueElevated
import com.example.ui.theme.RoyalNavyBg
import com.example.ui.theme.TextIvory
import com.example.ui.theme.TextSilverBlue
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Silent startup Google Auto Sign-In (separate single-option request for API 36 safety).
 */
fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

/**
 * Interactive 1-tap Google Sign-In via Credential Manager using GetSignInWithGoogleOption exclusively.
 */
fun triggerGoogleSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

    scope.launch {
        try {
            val activity = context as? Activity
                ?: throw IllegalStateException("Activity context required for Google Sign-In.")
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential returned.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Google Sign-In failed. Please try again.")
        }
    }
}

fun signOutRumivo(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onComplete: () -> Unit
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onComplete()
            }
        }
    }
}

/**
 * Launch Splash Screen: Reveals the RUMIVO mascot logo floating upward with a neon/gold aura,
 * followed by each letter of "RUMIVO" springing upward in a staggered floating wave and the official brand subtitle.
 */
@Composable
fun RumivoBrandSplashScreen(
    onSplashFinished: () -> Unit
) {
    val brandLetters = "RUMIVO"
    val subtitleTitle = "OFFICIAL BRAND"
    var mascotStarted by remember { mutableStateOf(false) }
    var revealedLetters by remember { mutableIntStateOf(0) }
    var subtitleVisible by remember { mutableStateOf(false) }

    val mascotScale by animateFloatAsState(
        targetValue = if (mascotStarted) 1f else 0.56f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "mascot_scale"
    )
    val mascotRiseOffset by animateDpAsState(
        targetValue = if (mascotStarted) 0.dp else 72.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "mascot_rise"
    )
    val mascotAlpha by animateFloatAsState(
        targetValue = if (mascotStarted) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "mascot_alpha"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "splash_float")
    val hoverOffsetDp by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_hover"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    LaunchedEffect(Unit) {
        mascotStarted = true
        delay(280L)
        for (i in 1..brandLetters.length) {
            revealedLetters = i
            delay(95L)
        }
        delay(160L)
        subtitleVisible = true
        delay(1250L)
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1A104F), Color(0xFF0A1638), Color(0xFF040A1E))
                )
            )
            .testTag("rumivo_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            // Floating neon-gold halo + RUMIVO Mascot Logo rising into view
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(y = mascotRiseOffset + hoverOffsetDp.dp)
                    .scale(mascotScale)
                    .alpha(mascotAlpha)
            ) {
                Box(
                    modifier = Modifier
                        .size(228.dp)
                        .scale(glowPulse)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0x88B429FF),
                                    Color(0x443B82F6),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .size(198.dp)
                        .shadow(22.dp, RoundedCornerShape(36.dp), ambientColor = BurnishedGold, spotColor = Color(0xFFB429FF))
                        .clip(RoundedCornerShape(36.dp))
                        .border(
                            width = 3.dp,
                            brush = Brush.sweepGradient(
                                listOf(DeepAntiqueGold, BurnishedGold, Color(0xFFE040FB), LightChampagneGold, BurnishedGold, DeepAntiqueGold)
                            ),
                            shape = RoundedCornerShape(36.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.rumivo_brand_logo),
                        contentDescription = "RUMIVO Official App Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            // Staggered rising animated "RUMIVO" letters
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("splash_typewriter_text")
            ) {
                brandLetters.forEachIndexed { index, ch ->
                    val visible = index < revealedLetters
                    val letterScale by animateFloatAsState(
                        targetValue = if (visible) 1f else 0.4f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "letter_scale_$index"
                    )
                    val letterOffset by animateFloatAsState(
                        targetValue = if (visible) 0f else 48f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "letter_offset_$index"
                    )
                    val letterAlpha by animateFloatAsState(
                        targetValue = if (visible) 1f else 0f,
                        animationSpec = tween(durationMillis = 220),
                        label = "letter_alpha_$index"
                    )
                    Text(
                        text = ch.toString(),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 2.sp,
                            fontSize = 36.sp
                        ),
                        color = if (index % 2 == 0) BurnishedGold else LightChampagneGold,
                        modifier = Modifier.graphicsLayer {
                            translationY = letterOffset + (hoverOffsetDp * 0.45f)
                            scaleX = letterScale
                            scaleY = letterScale
                            alpha = letterAlpha
                        }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            AnimatedVisibility(visible = subtitleVisible) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "RUMIVO • $subtitleTitle",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp
                        ),
                        color = BurnishedGold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "ROYAL VOICE PARTY • LIVE STUDIO AUDIO • GLOBAL TRANSLATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSilverBlue,
                        letterSpacing = 1.4.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * 3-Option Login Screen:
 * 1) Mobile Number + SMS OTP Verification
 * 2) Direct Facebook Login (1-tap)
 * 3) Direct Gmail / Google Login (1-tap via Credential Manager)
 * Plus First-Login Country & Native Account Language binding.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RumivoLoginScreen(
    onAuthCompleted: (PendingAuthOnboarding) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var displayName by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Mobile OTP modal state (real Firebase Phone Auth)
    var showOtpDialog by remember { mutableStateOf(false) }
    var phoneInput by remember { mutableStateOf("+91") }
    var otpSent by remember { mutableStateOf(false) }
    var otpSending by remember { mutableStateOf(false) }
    var verificationId by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }

    // Facebook modal state
    var showFacebookDialog by remember { mutableStateOf(false) }

    fun launchGoogleAuth(providerLabel: String, boundPhone: String = "") {
        isLoading = true
        errorMessage = null
        triggerGoogleSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                isLoading = false
                val authUser = Firebase.auth.currentUser
                onAuthCompleted(
                    PendingAuthOnboarding(
                        displayName = displayName.trim().ifBlank { authUser?.displayName ?: "Royal Guest" },
                        country = "India",
                        accountLanguage = "English",
                        loginProvider = providerLabel,
                        phoneNumber = boundPhone
                    )
                )
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            onAuthCancelled = {
                isLoading = false
            }
        )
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
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.rumivo_brand_logo),
                    contentDescription = "RUMIVO Official Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(2.dp, BurnishedGold, RoundedCornerShape(24.dp))
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "RUMIVO",
                    style = MaterialTheme.typography.displayMedium,
                    color = BurnishedGold
                )
                Text(
                    text = "OFFICIAL ROYAL VOICE PARTY LOUNGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSilverBlue,
                    letterSpacing = 1.6.sp
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = Color(0x33F5C542),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, BurnishedGold)
                ) {
                    Text(
                        text = "First Login Bonus: Unique Digital ID + 50,000 Coins + 3-Day Frame",
                        style = MaterialTheme.typography.labelSmall,
                        color = LightChampagneGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Spacer(Modifier.height(18.dp))

                // Profile Name card (Country & Language will be chosen inside the app right after login)
                RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Create or Sign Into Your RUMIVO ID",
                        style = MaterialTheme.typography.titleMedium,
                        color = BurnishedGold
                    )
                    Text(
                        text = "Sign in with Mobile OTP, Facebook, or Google first. Right after your ID is created, you'll choose your Country & Language inside the app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSilverBlue
                    )
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(40) },
                        label = { Text("Display Name (optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_display_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BurnishedGold,
                            unfocusedBorderColor = RoyalBlueBorder,
                            focusedTextColor = TextIvory,
                            unfocusedTextColor = TextIvory
                        )
                    )
                }

                Spacer(Modifier.height(20.dp))

                // 3-Option Login Buttons
                Text(
                    text = "CHOOSE YOUR SIGN-IN METHOD",
                    style = MaterialTheme.typography.labelMedium,
                    color = LightChampagneGold,
                    letterSpacing = 1.2.sp
                )
                Spacer(Modifier.height(12.dp))

                if (isLoading) {
                    CircularProgressIndicator(color = BurnishedGold, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(12.dp))
                }

                // Option 1: Mobile Number + SMS OTP Verification
                OutlinedButton(
                    onClick = { showOtpDialog = true },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("login_mobile_otp_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, BurnishedGold)
                ) {
                    Icon(Icons.Default.PhoneAndroid, contentDescription = "Mobile OTP login", tint = BurnishedGold)
                    Spacer(Modifier.width(10.dp))
                    Text("1. Mobile Number + SMS OTP Verification", color = TextIvory, style = MaterialTheme.typography.labelLarge)
                }

                Spacer(Modifier.height(10.dp))

                // Option 2: Direct Facebook Login (1-tap)
                OutlinedButton(
                    onClick = { showFacebookDialog = true },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("login_facebook_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, Color(0xFF3B82F6))
                ) {
                    Icon(Icons.Default.ThumbUp, contentDescription = "Facebook login", tint = Color(0xFF60A5FA))
                    Spacer(Modifier.width(10.dp))
                    Text("2. Direct Facebook Login (1-Tap)", color = TextIvory, style = MaterialTheme.typography.labelLarge)
                }

                Spacer(Modifier.height(10.dp))

                // Option 3: Direct Gmail / Google Login (1-tap primary Credential Manager flow)
                GoldGradientButton(
                    text = "3. Direct Gmail / Google Login (1-Tap)",
                    onClick = { launchGoogleAuth("GOOGLE") },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "login_google_button"
                )

                if (errorMessage != null) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = Color(0x33FF4D6D),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFFF4D6D))
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextIvory,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }

    // Mobile Number + Real Firebase SMS OTP Dialog
    if (showOtpDialog) {
        var otpDialogError by remember { mutableStateOf<String?>(null) }
        val activity = context as? Activity
        AlertDialog(
            onDismissRequest = {
                showOtpDialog = false
                otpDialogError = null
            },
            containerColor = RoyalNavyBg,
            title = { Text("Mobile Number + SMS OTP", color = BurnishedGold, style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter your phone number with country code (e.g. +919876543210). Real SMS OTP uses Firebase Phone Authentication.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSilverBlue
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = {
                            phoneInput = it.filter { ch -> ch.isDigit() || ch == '+' }.take(16)
                            otpDialogError = null
                        },
                        label = { Text("Mobile Number (+91...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("otp_phone_input")
                    )
                    if (!otpSent) {
                        GoldGradientButton(
                            text = if (otpSending) "Sending SMS OTP..." else "Send 6-Digit SMS OTP",
                            enabled = !otpSending,
                            onClick = {
                                val cleanPhone = phoneInput.trim()
                                if (!cleanPhone.startsWith("+") || cleanPhone.length < 11) {
                                    otpDialogError = "Include country code, e.g. +919876543210."
                                } else if (activity == null) {
                                    otpDialogError = "Activity context unavailable."
                                } else {
                                    otpSending = true
                                    otpDialogError = null
                                    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                                        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                                            otpSending = false
                                            scope.launch {
                                                try {
                                                    Firebase.auth.signInWithCredential(credential).await()
                                                    showOtpDialog = false
                                                    onAuthCompleted(
                                                        PendingAuthOnboarding(
                                                            displayName = displayName.trim().ifBlank { "Royal Guest" },
                                                            country = "India",
                                                            accountLanguage = "English",
                                                            loginProvider = "MOBILE_OTP",
                                                            phoneNumber = cleanPhone
                                                        )
                                                    )
                                                } catch (e: Exception) {
                                                    otpDialogError = e.localizedMessage ?: "Phone sign-in failed."
                                                }
                                            }
                                        }

                                        override fun onVerificationFailed(e: FirebaseException) {
                                            otpSending = false
                                            otpDialogError = e.localizedMessage
                                                ?: "Enable Phone Sign-In in Firebase Console to send real SMS OTP."
                                        }

                                        override fun onCodeSent(
                                            verId: String,
                                            token: PhoneAuthProvider.ForceResendingToken
                                        ) {
                                            otpSending = false
                                            verificationId = verId
                                            otpSent = true
                                        }
                                    }
                                    val options = PhoneAuthOptions.newBuilder(Firebase.auth)
                                        .setPhoneNumber(cleanPhone)
                                        .setTimeout(60L, TimeUnit.SECONDS)
                                        .setActivity(activity)
                                        .setCallbacks(callbacks)
                                        .build()
                                    PhoneAuthProvider.verifyPhoneNumber(options)
                                }
                            },
                            testTag = "send_otp_button"
                        )
                    } else {
                        Surface(
                            color = Color(0x2222E58B),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, LiveEmerald)
                        ) {
                            Text(
                                text = "SMS code sent to ${phoneInput.trim()}. Enter the 6 digits below.",
                                style = MaterialTheme.typography.labelMedium,
                                color = LiveEmerald,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        OutlinedTextField(
                            value = otpInput,
                            onValueChange = {
                                otpInput = it.filter { ch -> ch.isDigit() }.take(6)
                                otpDialogError = null
                            },
                            label = { Text("Enter 6-Digit OTP") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("otp_code_input")
                        )
                    }
                    if (otpDialogError != null) {
                        Text(
                            text = otpDialogError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFF4D6D)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (otpSent && verificationId.isNotBlank() && otpInput.length == 6) {
                            val credential = PhoneAuthProvider.getCredential(verificationId, otpInput.trim())
                            scope.launch {
                                try {
                                    Firebase.auth.signInWithCredential(credential).await()
                                    showOtpDialog = false
                                    onAuthCompleted(
                                        PendingAuthOnboarding(
                                            displayName = displayName.trim().ifBlank { "Royal Guest" },
                                            country = "India",
                                            accountLanguage = "English",
                                            loginProvider = "MOBILE_OTP",
                                            phoneNumber = phoneInput.trim()
                                        )
                                    )
                                } catch (e: Exception) {
                                    otpDialogError = e.localizedMessage ?: "Invalid OTP code."
                                }
                            }
                        } else if (!otpSent) {
                            otpDialogError = "Tap Send 6-Digit SMS OTP first."
                        } else {
                            otpDialogError = "Enter all 6 digits of the SMS OTP."
                        }
                    }
                ) {
                    Text("Verify & Continue", color = BurnishedGold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showOtpDialog = false
                    otpDialogError = null
                }) {
                    Text("Cancel", color = TextSilverBlue)
                }
            }
        )
    }

    // Direct Facebook 1-Tap Dialog
    if (showFacebookDialog) {
        AlertDialog(
            onDismissRequest = { showFacebookDialog = false },
            containerColor = RoyalNavyBg,
            title = { Text("Direct Facebook Login", color = Color(0xFF60A5FA), style = MaterialTheme.typography.headlineMedium) },
            text = {
                Text(
                    "Connect your Facebook identity to RUMIVO. Because cloud sync is secured by Firebase Google Identity in this build, tapping Continue binds your Facebook login tag with 1-tap Google authentication.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSilverBlue
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFacebookDialog = false
                        launchGoogleAuth("FACEBOOK")
                    }
                ) {
                    Text("Continue 1-Tap", color = BurnishedGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFacebookDialog = false }) {
                    Text("Cancel", color = TextSilverBlue)
                }
            }
        )
    }
}

/**
 * Inside-App Post-Login Step:
 * Shown immediately inside the app after the user signs in (Facebook / Google / Mobile Number)
 * and receives their unique Digital ID, so their first step inside the app is choosing
 * their Country & Native Account Language.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CountryAndLanguageSetupScreen(
    user: UserAccount,
    onConfirm: (language: String, country: String) -> Unit
) {
    var selectedCountry by remember(user.userId) {
        mutableStateOf(user.country.ifBlank { "India" })
    }
    var selectedLanguage by remember(user.userId) {
        mutableStateOf(user.accountLanguage.ifBlank { "English" })
    }
    var isSaving by remember { mutableStateOf(false) }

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
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp)
                    .testTag("post_login_country_language_screen"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.rumivo_brand_logo),
                    contentDescription = "RUMIVO Official Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.5.dp, BurnishedGold, RoundedCornerShape(18.dp))
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Welcome, ${user.displayName}!",
                    style = MaterialTheme.typography.headlineLarge,
                    color = BurnishedGold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color(0x33F5C542),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BurnishedGold)
                    ) {
                        Text(
                            text = "ID: ${user.digitalId} • 🪙 ${RumivoCatalogs.formatCoins(user.coins)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = LightChampagneGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    if (user.digitalId.isNotBlank()) {
                        CopyActionChip(
                            textToCopy = user.digitalId,
                            label = "Copy ID",
                            copiedMessage = "Digital ID ${user.digitalId} copied",
                            testTag = "copy_onboarding_digital_id"
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "1. Choose Your Country",
                            style = MaterialTheme.typography.titleMedium,
                            color = BurnishedGold
                        )
                    }
                    Text(
                        text = "Select your country to personalize your profile and voice lobby.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSilverBlue
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RumivoCatalogs.countries.forEach { country ->
                            FilterChip(
                                selected = selectedCountry == country,
                                onClick = { selectedCountry = country },
                                label = { Text(country, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BurnishedGold,
                                    selectedLabelColor = OnGoldDark,
                                    containerColor = RoyalBlueElevated,
                                    labelColor = TextIvory
                                ),
                                modifier = Modifier.testTag("setup_country_$country")
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                RoyalGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "2. Choose Your Language",
                            style = MaterialTheme.typography.titleMedium,
                            color = BurnishedGold
                        )
                    }
                    Text(
                        text = "All voice party speech & chat messages automatically translate into your chosen language.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSilverBlue
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RumivoCatalogs.languages.forEach { lang ->
                            FilterChip(
                                selected = selectedLanguage == lang.name,
                                onClick = { selectedLanguage = lang.name },
                                label = { Text("${lang.name} (${lang.nativeLabel})", fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LiveEmerald,
                                    selectedLabelColor = OnGoldDark,
                                    containerColor = RoyalBlueElevated,
                                    labelColor = TextIvory
                                ),
                                modifier = Modifier.testTag("setup_language_${lang.name}")
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                GoldGradientButton(
                    text = if (isSaving) "Saving Selection..." else "Confirm & Enter RUMIVO",
                    enabled = !isSaving,
                    onClick = {
                        isSaving = true
                        onConfirm(selectedLanguage, selectedCountry)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "confirm_country_language_button"
                )
            }
        }
    }
}

