package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.MahabharataQuotes
import com.example.firebase.LoginUserMode
import com.example.firebase.PendingAccountSetup
import com.example.firebase.PendingOnboardingStore
import com.example.firebase.ProfileConstraints
import com.example.firebase.createAccountWithEmailPassword
import com.example.firebase.findActivity
import com.example.firebase.onGoogleSignInClicked
import com.example.firebase.sendPasswordReset
import com.example.firebase.sendPhoneVerificationCode
import com.example.firebase.signInAsGuest
import com.example.firebase.signInWithEmailPassword
import com.example.firebase.verifyPhoneOtpCode
import com.example.ui.components.AmbientBackground
import com.example.ui.components.IosBottomSheet
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosLargeTitleHeader
import com.example.ui.components.IosListRow
import com.example.ui.components.IosSecondaryButton
import com.example.ui.components.IosSegmentedControl
import com.example.ui.components.LumaBentoCard
import com.example.ui.components.PrimaryAccentButton
import com.example.ui.components.StyledTextField
import com.example.ui.components.rememberDebouncedAction
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.ClaudeSerifFontFamily
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonAccentBright
import com.example.ui.theme.VeeryaTheme
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

enum class AuthScreenRoute {
    Welcome,
    Login,
    CreateAccount
}

private data class CountryDialCode(
    val iso: String,
    val name: String,
    val dial: String
)

private val countryDialCodes = listOf(
    CountryDialCode("IN", "India", "+91"),
    CountryDialCode("US", "United States", "+1"),
    CountryDialCode("UK", "United Kingdom", "+44"),
    CountryDialCode("AE", "UAE", "+971"),
    CountryDialCode("AU", "Australia", "+61"),
    CountryDialCode("DE", "Germany", "+49"),
    CountryDialCode("SG", "Singapore", "+65"),
    CountryDialCode("JP", "Japan", "+81")
)

private fun buildE164Phone(countryDial: String, rawLocal: String): String {
    val trimmed = rawLocal.trim()
    if (trimmed.startsWith("+")) return trimmed
    val digits = trimmed.filter { it.isDigit() }
    return if (digits.isEmpty()) "" else "$countryDial$digits"
}

@Composable
fun OnboardingAuthFlow(
    initialPendingSetup: PendingAccountSetup? = null,
    skipGoalQuestions: Boolean = false,
    comingFromAwakening: Boolean = false,
    onPendingSetupPrepared: (PendingAccountSetup?) -> Unit,
    onAuthSuccess: () -> Unit,
    onLocalGuestFallback: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context.findActivity() ?: context) }

    var currentRoute by remember { mutableStateOf(AuthScreenRoute.Login) }
    var isAutoSigningIn by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (com.google.firebase.auth.FirebaseAuth.getInstance().currentUser != null) {
            onPendingSetupPrepared(null)
            onAuthSuccess()
        }
    }

    AnimatedContent(
        targetState = currentRoute,
        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
        label = "onboarding_auth_route"
    ) { route ->
        when (route) {
            AuthScreenRoute.Welcome -> WelcomeExperienceScreen(
                isCheckingSession = isAutoSigningIn,
                onGoToCreateAccount = { currentRoute = AuthScreenRoute.CreateAccount },
                onGoToLogin = { currentRoute = AuthScreenRoute.Login }
            )

            AuthScreenRoute.Login -> LoginScreen(
                credentialManager = credentialManager,
                isCheckingSession = isAutoSigningIn,
                comingFromAwakening = comingFromAwakening,
                onSwitchToCreateAccount = { currentRoute = AuthScreenRoute.CreateAccount },
                onAuthSuccess = {
                    onPendingSetupPrepared(null)
                    onAuthSuccess()
                },
                onLocalGuestFallback = { notice ->
                    onPendingSetupPrepared(null)
                    onLocalGuestFallback(notice)
                }
            )

            AuthScreenRoute.CreateAccount -> CreateAccountScreen(
                credentialManager = credentialManager,
                initialPendingSetup = initialPendingSetup,
                skipGoalQuestions = skipGoalQuestions,
                onBack = { currentRoute = AuthScreenRoute.Login },
                onSwitchToLogin = { currentRoute = AuthScreenRoute.Login },
                onCreateAccountSuccess = { setup ->
                    onPendingSetupPrepared(setup)
                    onAuthSuccess()
                }
            )
        }
    }
}

private val MinimalEase = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

@Composable
private fun LoginScreen(
    credentialManager: CredentialManager,
    isCheckingSession: Boolean,
    comingFromAwakening: Boolean = false,
    onSwitchToCreateAccount: () -> Unit,
    onAuthSuccess: () -> Unit,
    onLocalGuestFallback: (String) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var introSettled by remember { mutableStateOf(false) }
    var selectedUserMode by remember { mutableStateOf(LoginUserMode.EXISTING) }
    var activePanel by remember { mutableStateOf("OPTIONS") } // OPTIONS | PHONE | EMAIL
    var isLoading by remember { mutableStateOf(false) }
    var isGuestLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    // Minimal Phone OTP state (+91 default)
    var selectedCountry by remember { mutableStateOf(countryDialCodes.first()) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var phoneInput by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendCooldown by remember { mutableIntStateOf(0) }

    // Email & Password state
    var isEmailCreateMode by remember { mutableStateOf(false) }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var resetEmailInput by remember { mutableStateOf("") }

    val warriorQuote = remember { MahabharataQuotes.randomQuote() }

    // Brief luxury brand reveal before presenting Existing / New User sign-in
    LaunchedEffect(Unit) {
        delay(850L)
        introSettled = true
    }

    val isReady = introSettled && !isCheckingSession

    LaunchedEffect(resendCooldown) {
        if (resendCooldown > 0) {
            delay(1000L)
            resendCooldown -= 1
        }
    }

    val submitOtp: (String) -> Unit = { code ->
        val activeVerId = verificationId
        if (activeVerId != null && code.length == 6 && !isLoading) {
            errorMessage = null
            isLoading = true
            verifyPhoneOtpCode(
                verificationId = activeVerId,
                otpCode = code,
                onAuthSuccess = {
                    isLoading = false
                    haptics.success()
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isLoading = false
                    haptics.warning()
                    errorMessage = msg
                },
                scope = scope
            )
        }
    }

    BackHandler(enabled = verificationId != null || activePanel != "OPTIONS") {
        haptics.tap()
        if (verificationId != null && !isLoading) {
            verificationId = null
            otpCode = ""
            errorMessage = null
            infoMessage = null
        } else if (activePanel != "OPTIONS" && !isLoading) {
            activePanel = "OPTIONS"
            errorMessage = null
            infoMessage = null
        }
    }

    // Subtle infinite breathing & loading hairline sweep
    val infinite = rememberInfiniteTransition(label = "minimal_login_motion")
    val auraBreath by infinite.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crimson_aura_breath"
    )
    val loadingSweep by infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = MinimalEase),
            repeatMode = RepeatMode.Restart
        ),
        label = "loading_hairline_sweep"
    )

    // Smooth single-stage elevation from centered loading logo -> minimal sign-in layout
    val logoSize by animateDpAsState(
        targetValue = when {
            !isReady -> 176.dp
            verificationId != null || activePanel != "OPTIONS" -> 108.dp
            else -> 144.dp
        },
        animationSpec = tween(durationMillis = 720, easing = MinimalEase),
        label = "minimal_logo_size"
    )
    val controlsAlpha by animateFloatAsState(
        targetValue = if (isReady) 1f else 0f,
        animationSpec = tween(durationMillis = 620, delayMillis = 120, easing = MinimalEase),
        label = "minimal_controls_alpha"
    )
    val controlsOffsetY by animateDpAsState(
        targetValue = if (isReady) 0.dp else 28.dp,
        animationSpec = tween(durationMillis = 680, delayMillis = 80, easing = MinimalEase),
        label = "minimal_controls_offset"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.PureOledBlack)
    ) {
        // Whisper-soft crimson focal aura behind the borderless logo
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to CrimsonAccent.copy(alpha = auraBreath),
                            0.36f to CrimsonAccent.copy(alpha = auraBreath * 0.25f),
                            1.0f to Color.Transparent
                        ),
                        radius = 860f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimal contextual back trigger ONLY when drilled into Phone or OTP
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .height(52.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = isReady && (activePanel != "OPTIONS" || verificationId != null),
                    enter = fadeIn(tween(240)),
                    exit = fadeOut(tween(180))
                ) {
                    Surface(
                        onClick = {
                            haptics.tap()
                            if (verificationId != null && !isLoading) {
                                verificationId = null
                                otpCode = ""
                                errorMessage = null
                                infoMessage = null
                            } else if (!isLoading) {
                                activePanel = "OPTIONS"
                                errorMessage = null
                                infoMessage = null
                            }
                        },
                        shape = CircleShape,
                        color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.06f),
                        border = BorderStroke(0.75.dp, com.example.ui.theme.ObsidianForeground.copy(alpha = 0.12f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ios_nav_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.88f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // UPPER FOCAL STAGE — Borderless Crimson V Logo floating in pure obsidian
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.veerya_brand_main),
                    contentDescription = "Veerya Charya",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(logoSize)
                        .testTag("login_brand_logo")
                )

                // Phase 1: Ultra-thin crimson loading line while session checks
                AnimatedVisibility(
                    visible = !isReady,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(260)) + shrinkVertically(tween(360))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = 24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(76.dp)
                                .height(1.5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(com.example.ui.theme.ObsidianForeground.copy(alpha = 0.09f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.42f)
                                    .height(1.5.dp)
                                    .graphicsLayer {
                                        translationX = loadingSweep * 76.dp.toPx()
                                    }
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                CrimsonAccentBright,
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                        }

                        // Minimal Mahabharata warrior quote — loading screen only
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "“${warriorQuote.text}”",
                            fontFamily = ClaudeSerifFontFamily,
                            fontStyle = FontStyle.Italic,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.80f),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(horizontal = 24.dp)
                                .testTag("loading_warrior_quote")
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = warriorQuote.source.uppercase(Locale.US),
                            fontSize = 11.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CrimsonAccentBright.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }

                // Phase 2: Minimalist Auth Dock glides up seamlessly below the mark
                AnimatedVisibility(
                    visible = isReady,
                    enter = fadeIn(tween(520, easing = MinimalEase)) +
                        expandVertically(tween(580, easing = MinimalEase)),
                    exit = fadeOut(tween(180))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 28.dp)
                            .graphicsLayer {
                                alpha = controlsAlpha
                                translationY = controlsOffsetY.toPx()
                            },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AuthStatusBanner(errorMessage = errorMessage, infoMessage = infoMessage)

                        AnimatedContent(
                            targetState = verificationId != null,
                            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                            label = "minimal_login_step"
                        ) { isOtpStep ->
                            if (!isOtpStep) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (comingFromAwakening) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = CrimsonAccent.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("login_awakening_saved_badge")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = null,
                                                    tint = CrimsonAccentBright,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "Day 1 plan ready · Sign in to back it up",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.92f)
                                                )
                                            }
                                        }
                                    } else {
                                        // Existing User vs New User selector (Onboarding questions appear ONLY for New Users)
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = com.example.ui.theme.StudioPalette.StageSurface,
                                                border = BorderStroke(1.dp, com.example.ui.theme.StudioPalette.BorderDark),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("login_user_type_selector")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(4.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    listOf(
                                                        LoginUserMode.EXISTING to "Existing User",
                                                        LoginUserMode.NEW to "New User"
                                                    ).forEach { (mode, label) ->
                                                        val active = selectedUserMode == mode
                                                        Surface(
                                                            onClick = {
                                                                haptics.select()
                                                                selectedUserMode = mode
                                                                isEmailCreateMode = mode == LoginUserMode.NEW
                                                                errorMessage = null
                                                                infoMessage = null
                                                            },
                                                            shape = RoundedCornerShape(999.dp),
                                                            color = if (active) CrimsonAccent else Color.Transparent,
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .heightIn(min = 48.dp)
                                                                .testTag(
                                                                    if (mode == LoginUserMode.EXISTING) "login_mode_existing_user"
                                                                    else "login_mode_new_user"
                                                                )
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Text(
                                                                    text = label,
                                                                    style = MaterialTheme.typography.labelLarge,
                                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                                    color = if (active) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.StudioPalette.TextMutedIos
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            Text(
                                                text = if (selectedUserMode == LoginUserMode.NEW) {
                                                    "Quick profile & goal setup right after sign-in"
                                                } else {
                                                    "Welcome back · Jump straight to your dashboard"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selectedUserMode == LoginUserMode.NEW) {
                                                    CrimsonAccentBright.copy(alpha = 0.90f)
                                                } else {
                                                    com.example.ui.theme.StudioPalette.TextMutedIos
                                                },
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }

                                    // Primary Google Sign-In Action
                                    val debouncedGoogleSignIn = rememberDebouncedAction(400L) {
                                        if (isLoading || isGuestLoading) return@rememberDebouncedAction
                                        haptics.tap()
                                        errorMessage = null
                                        infoMessage = null
                                        isLoading = true
                                        PendingOnboardingStore.setPendingMode(
                                            context,
                                            if (comingFromAwakening) LoginUserMode.EXISTING else selectedUserMode
                                        )
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = {
                                                isLoading = false
                                                haptics.success()
                                                onAuthSuccess()
                                            },
                                            onAuthError = { msg ->
                                                isLoading = false
                                                haptics.warning()
                                                errorMessage = msg
                                            },
                                            onAuthCancelled = {
                                                isLoading = false
                                            },
                                            scope = scope
                                        )
                                    }
                                    GoogleAuthActionButton(
                                        label = if (selectedUserMode == LoginUserMode.NEW) {
                                            "Sign up with Google"
                                        } else {
                                            "Continue with Google"
                                        },
                                        isLoading = isLoading && !isGuestLoading && activePanel == "OPTIONS",
                                        testTag = "login_google_button",
                                        onClick = debouncedGoogleSignIn
                                    )

                                    if (activePanel == "OPTIONS") {
                                        // 2. Continue with Phone (OTP)
                                        Surface(
                                            onClick = {
                                                haptics.tap()
                                                errorMessage = null
                                                infoMessage = null
                                                activePanel = "PHONE"
                                            },
                                            enabled = !isLoading && !isGuestLoading,
                                            shape = RoundedCornerShape(999.dp),
                                            color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.055f),
                                            border = BorderStroke(0.85.dp, com.example.ui.theme.ObsidianForeground.copy(alpha = 0.14f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 54.dp)
                                                .testTag("login_expand_phone_button")
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.PhoneAndroid,
                                                    contentDescription = null,
                                                    tint = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.86f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = "Continue with Phone (OTP)",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Medium,
                                                    color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.92f)
                                                )
                                            }
                                        }

                                        // 3. Continue with Email & Password
                                        Surface(
                                            onClick = {
                                                haptics.tap()
                                                errorMessage = null
                                                infoMessage = null
                                                activePanel = "EMAIL"
                                            },
                                            enabled = !isLoading && !isGuestLoading,
                                            shape = RoundedCornerShape(999.dp),
                                            color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.055f),
                                            border = BorderStroke(0.85.dp, com.example.ui.theme.ObsidianForeground.copy(alpha = 0.14f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 54.dp)
                                                .testTag("login_expand_email_button")
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Email,
                                                    contentDescription = null,
                                                    tint = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.86f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = "Continue with Email",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Medium,
                                                    color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.92f)
                                                )
                                            }
                                        }

                                        // 4. Continue as Guest (Instant Firebase Anonymous Auth with resilient local offline guest fallback)
                                        val debouncedGuestSignIn = rememberDebouncedAction(400L) {
                                            if (isLoading || isGuestLoading) return@rememberDebouncedAction
                                            haptics.tap()
                                            errorMessage = null
                                            infoMessage = null
                                            isGuestLoading = true
                                            PendingOnboardingStore.setPendingMode(
                                                context,
                                                if (comingFromAwakening) LoginUserMode.EXISTING else selectedUserMode
                                            )
                                            signInAsGuest(
                                                context = context,
                                                onAuthSuccess = {
                                                    isGuestLoading = false
                                                    haptics.success()
                                                    onAuthSuccess()
                                                },
                                                onLocalGuestFallback = { notice ->
                                                    isGuestLoading = false
                                                    haptics.tap()
                                                    onLocalGuestFallback(notice)
                                                },
                                                scope = scope
                                            )
                                        }
                                        TextButton(
                                            onClick = debouncedGuestSignIn,
                                            enabled = !isLoading && !isGuestLoading,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("login_guest_button")
                                        ) {
                                            if (isGuestLoading) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp,
                                                    color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.85f)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "Entering as Guest…",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Medium,
                                                    color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.85f)
                                                )
                                            } else {
                                                Text(
                                                    text = "Continue as Guest",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Medium,
                                                    color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.85f)
                                                )
                                            }
                                        }
                                    } else if (activePanel == "PHONE") {
                                        // Minimal Glass Phone Entry Surface (+91 default, inline validation, 30s resend)
                                        LumaBentoCard(
                                            accentHighlight = false,
                                            contentPadding = PaddingValues(16.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            PhoneNumberRow(
                                                selectedCountry = selectedCountry,
                                                phoneInput = phoneInput,
                                                onPhoneChange = { raw ->
                                                    val digits = raw.filter { it.isDigit() }
                                                    if (digits.length <= 15) phoneInput = digits
                                                },
                                                onOpenCountryPicker = {
                                                    haptics.tap()
                                                    showCountryPicker = true
                                                },
                                                inputTestTag = "login_phone_input"
                                            )

                                            Spacer(modifier = Modifier.height(12.dp))

                                            val debouncedSendOtp = rememberDebouncedAction(400L) {
                                                if (isLoading) return@rememberDebouncedAction
                                                haptics.tap()
                                                val digits = phoneInput.filter { it.isDigit() }
                                                if (digits.length < 10) {
                                                    errorMessage = "Enter a valid 10-digit phone number."
                                                    return@rememberDebouncedAction
                                                }
                                                val formatted = buildE164Phone(selectedCountry.dial, digits)
                                                errorMessage = null
                                                infoMessage = null
                                                isLoading = true
                                                PendingOnboardingStore.setPendingMode(
                                                    context,
                                                    if (comingFromAwakening) LoginUserMode.EXISTING else selectedUserMode
                                                )
                                                sendPhoneVerificationCode(
                                                    context = context,
                                                    phoneNumberRaw = formatted,
                                                    resendToken = null,
                                                    onCodeSent = { verId, token ->
                                                        isLoading = false
                                                        verificationId = verId
                                                        resendToken = token
                                                        resendCooldown = 30
                                                        haptics.success()
                                                        infoMessage = "Code sent to $formatted"
                                                    },
                                                    onAutoVerified = {
                                                        isLoading = false
                                                        haptics.success()
                                                        onAuthSuccess()
                                                    },
                                                    onAuthError = { msg ->
                                                        isLoading = false
                                                        haptics.warning()
                                                        errorMessage = msg
                                                    },
                                                    scope = scope
                                                )
                                            }
                                            Button(
                                                onClick = debouncedSendOtp,
                                                enabled = !isLoading,
                                                shape = RoundedCornerShape(999.dp),
                                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = CrimsonAccent,
                                                    contentColor = com.example.ui.theme.ObsidianForeground,
                                                    disabledContainerColor = CrimsonAccent.copy(alpha = 0.45f),
                                                    disabledContentColor = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.7f)
                                                ),
                                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 52.dp)
                                                    .testTag("login_send_otp_button")
                                            ) {
                                                Text(
                                                    text = if (isLoading && phoneInput.isNotBlank()) "Sending..." else "Send 6-Digit OTP",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = com.example.ui.theme.ObsidianForeground
                                                )
                                            }
                                        }
                                    } else {
                                        // Minimal Glass Email & Password Entry Surface (Sign In / Create Account + Reset)
                                        LumaBentoCard(
                                            accentHighlight = false,
                                            contentPadding = PaddingValues(16.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                IosSegmentedControl(
                                                    options = listOf("Sign In", "Create Account"),
                                                    selectedOption = if (isEmailCreateMode) "Create Account" else "Sign In",
                                                    onSelect = { chosen ->
                                                        haptics.select()
                                                        isEmailCreateMode = chosen == "Create Account"
                                                        errorMessage = null
                                                        infoMessage = null
                                                    },
                                                    testTagPrefix = "login_email_mode"
                                                )

                                                OutlinedTextField(
                                                    value = emailInput,
                                                    onValueChange = { emailInput = it },
                                                    label = { Text("Email address") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                                    shape = RoundedCornerShape(14.dp),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedBorderColor = CrimsonAccent,
                                                        unfocusedBorderColor = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.16f),
                                                        focusedTextColor = com.example.ui.theme.ObsidianForeground,
                                                        unfocusedTextColor = com.example.ui.theme.ObsidianForeground,
                                                        focusedLabelColor = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.75f),
                                                        unfocusedLabelColor = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.50f)
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("login_email_input")
                                                )

                                                OutlinedTextField(
                                                    value = passwordInput,
                                                    onValueChange = { passwordInput = it },
                                                    label = { Text("Password") },
                                                    singleLine = true,
                                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                                    trailingIcon = {
                                                        IconButton(
                                                            onClick = { passwordVisible = !passwordVisible },
                                                            modifier = Modifier
                                                                .size(48.dp)
                                                                .testTag("login_password_toggle")
                                                        ) {
                                                            Icon(
                                                                imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                                                tint = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.72f)
                                                            )
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(14.dp),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedBorderColor = CrimsonAccent,
                                                        unfocusedBorderColor = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.16f),
                                                        focusedTextColor = com.example.ui.theme.ObsidianForeground,
                                                        unfocusedTextColor = com.example.ui.theme.ObsidianForeground,
                                                        focusedLabelColor = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.75f),
                                                        unfocusedLabelColor = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.50f)
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("login_password_input")
                                                )

                                                if (!isEmailCreateMode) {
                                                    Box(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        contentAlignment = Alignment.CenterEnd
                                                    ) {
                                                        TextButton(
                                                            onClick = {
                                                                haptics.tap()
                                                                resetEmailInput = emailInput.trim()
                                                                showForgotPasswordDialog = true
                                                            },
                                                            modifier = Modifier
                                                                .heightIn(min = 48.dp)
                                                                .testTag("login_forgot_password_button")
                                                        ) {
                                                            Text(
                                                                text = "Forgot Password?",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = CrimsonAccentBright,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                        }
                                                    }
                                                }

                                                val debouncedEmailSubmit = rememberDebouncedAction(400L) {
                                                    if (isLoading) return@rememberDebouncedAction
                                                    haptics.tap()
                                                    errorMessage = null
                                                    infoMessage = null
                                                    isLoading = true
                                                    PendingOnboardingStore.setPendingMode(
                                                        context,
                                                        if (comingFromAwakening) LoginUserMode.EXISTING
                                                        else if (isEmailCreateMode) LoginUserMode.NEW
                                                        else selectedUserMode
                                                    )
                                                    if (isEmailCreateMode) {
                                                        createAccountWithEmailPassword(
                                                            emailRaw = emailInput,
                                                            password = passwordInput,
                                                            onAuthSuccess = {
                                                                isLoading = false
                                                                haptics.success()
                                                                onAuthSuccess()
                                                            },
                                                            onAuthError = { msg ->
                                                                isLoading = false
                                                                haptics.warning()
                                                                errorMessage = msg
                                                            },
                                                            scope = scope
                                                        )
                                                    } else {
                                                        signInWithEmailPassword(
                                                            emailRaw = emailInput,
                                                            password = passwordInput,
                                                            onAuthSuccess = {
                                                                isLoading = false
                                                                haptics.success()
                                                                onAuthSuccess()
                                                            },
                                                            onAuthError = { msg ->
                                                                isLoading = false
                                                                haptics.warning()
                                                                errorMessage = msg
                                                            },
                                                            scope = scope
                                                        )
                                                    }
                                                }
                                                Button(
                                                    onClick = debouncedEmailSubmit,
                                                    enabled = !isLoading,
                                                    shape = RoundedCornerShape(999.dp),
                                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = CrimsonAccent,
                                                        contentColor = com.example.ui.theme.ObsidianForeground,
                                                        disabledContainerColor = CrimsonAccent.copy(alpha = 0.45f),
                                                        disabledContentColor = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.7f)
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 52.dp)
                                                        .testTag("login_email_submit_button")
                                                ) {
                                                    Text(
                                                        text = when {
                                                            isLoading -> "Please wait..."
                                                            isEmailCreateMode -> "Create Account"
                                                            else -> "Sign In"
                                                        },
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = com.example.ui.theme.ObsidianForeground
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Clean 6-digit OTP verification inside a whisper-thin glass surface
                                LumaBentoCard(
                                    accentHighlight = false,
                                    contentPadding = PaddingValues(20.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = buildE164Phone(selectedCountry.dial, phoneInput),
                                            style = MaterialTheme.typography.labelMedium,
                                            letterSpacing = 0.8.sp,
                                            color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.65f)
                                        )

                                        Spacer(modifier = Modifier.height(16.dp))

                                        OtpDigitBoxes(
                                            otp = otpCode,
                                            onOtpChange = { next ->
                                                if (next.length != otpCode.length) haptics.tap()
                                                otpCode = next
                                                if (next.length == 6) {
                                                    submitOtp(next)
                                                }
                                            },
                                            testTag = "login_otp_input"
                                        )

                                        Spacer(modifier = Modifier.height(18.dp))

                                        val debouncedVerifyOtp = rememberDebouncedAction(400L) {
                                            haptics.tap()
                                            submitOtp(otpCode)
                                        }
                                        Button(
                                            onClick = debouncedVerifyOtp,
                                            enabled = !isLoading && otpCode.length == 6,
                                            shape = RoundedCornerShape(999.dp),
                                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = CrimsonAccent,
                                                contentColor = com.example.ui.theme.ObsidianForeground,
                                                disabledContainerColor = CrimsonAccent.copy(alpha = 0.35f),
                                                disabledContentColor = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.5f)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .testTag("login_verify_otp_button")
                                        ) {
                                            Text(
                                                text = if (isLoading) "Verifying..." else "Verify",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = com.example.ui.theme.ObsidianForeground
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Edit",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.56f),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable(enabled = !isLoading) {
                                                        haptics.tap()
                                                        verificationId = null
                                                        otpCode = ""
                                                        resendCooldown = 0
                                                        errorMessage = null
                                                        infoMessage = null
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 10.dp)
                                            )
                                            val canResend = !isLoading && resendCooldown == 0
                                            Text(
                                                text = if (resendCooldown > 0) "Resend · ${resendCooldown}s" else "Resend",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (canResend) CrimsonAccentBright else com.example.ui.theme.ObsidianForeground.copy(alpha = 0.45f),
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable(enabled = canResend) {
                                                        haptics.tap()
                                                        val formatted = buildE164Phone(selectedCountry.dial, phoneInput)
                                                        errorMessage = null
                                                        infoMessage = null
                                                        isLoading = true
                                                        sendPhoneVerificationCode(
                                                            context = context,
                                                            phoneNumberRaw = formatted,
                                                            resendToken = resendToken,
                                                            onCodeSent = { verId, token ->
                                                                isLoading = false
                                                                verificationId = verId
                                                                resendToken = token
                                                                resendCooldown = 30
                                                                haptics.success()
                                                                infoMessage = "New code sent."
                                                            },
                                                            onAutoVerified = {
                                                                isLoading = false
                                                                haptics.success()
                                                                onAuthSuccess()
                                                            },
                                                            onAuthError = { msg ->
                                                                isLoading = false
                                                                haptics.warning()
                                                                errorMessage = msg
                                                            },
                                                            scope = scope
                                                        )
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 10.dp)
                                                    .testTag("login_resend_otp_button")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quiet Bottom Footer (fades in only when login controls are settled)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .padding(bottom = 12.dp)
                    .height(48.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = isReady,
                    enter = fadeIn(tween(520, delayMillis = 160)),
                    exit = fadeOut(tween(150))
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "New?",
                            style = MaterialTheme.typography.bodySmall,
                            color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.48f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Create account",
                            style = MaterialTheme.typography.bodySmall,
                            color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.90f),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    haptics.tap()
                                    onSwitchToCreateAccount()
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("login_switch_to_create_button")
                        )
                    }
                }
            }
        }
    }

    if (showCountryPicker) {
        CountryPickerSheet(
            selected = selectedCountry,
            onSelect = {
                haptics.select()
                selectedCountry = it
                showCountryPicker = false
            },
            onDismiss = { showCountryPicker = false }
        )
    }

    if (showForgotPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showForgotPasswordDialog = false },
            containerColor = com.example.ui.theme.StudioPalette.StageCharcoal,
            titleContentColor = com.example.ui.theme.ObsidianForeground,
            textContentColor = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.85f),
            title = {
                Text(
                    text = "Reset Password",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your account email and we'll send a password reset link.",
                        style = MaterialTheme.typography.bodySmall,
                        color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.70f)
                    )
                    OutlinedTextField(
                        value = resetEmailInput,
                        onValueChange = { resetEmailInput = it },
                        label = { Text("Email address") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CrimsonAccent,
                            unfocusedBorderColor = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.22f),
                            focusedTextColor = com.example.ui.theme.ObsidianForeground,
                            unfocusedTextColor = com.example.ui.theme.ObsidianForeground
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_password_email_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.tap()
                        val targetEmail = resetEmailInput.trim()
                        showForgotPasswordDialog = false
                        errorMessage = null
                        infoMessage = null
                        sendPasswordReset(
                            emailRaw = targetEmail,
                            onSuccess = { msg ->
                                haptics.success()
                                infoMessage = msg
                            },
                            onError = { msg ->
                                haptics.warning()
                                errorMessage = msg
                            },
                            scope = scope
                        )
                    },
                    modifier = Modifier.testTag("forgot_password_send_button")
                ) {
                    Text("Send Link", color = CrimsonAccentBright, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotPasswordDialog = false }) {
                    Text("Cancel", color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.72f))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateAccountScreen(
    credentialManager: CredentialManager,
    initialPendingSetup: PendingAccountSetup? = null,
    skipGoalQuestions: Boolean = false,
    onBack: () -> Unit,
    onSwitchToLogin: () -> Unit,
    onCreateAccountSuccess: (PendingAccountSetup) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    var displayName by remember(initialPendingSetup) {
        mutableStateOf(
            initialPendingSetup?.displayName
                ?.takeIf { !it.equals("Warrior", ignoreCase = true) }
                .orEmpty()
        )
    }
    var selectedGoal by remember(initialPendingSetup) {
        mutableStateOf(
            initialPendingSetup?.primaryGoal
                ?.takeIf { it in ProfileConstraints.ALLOWED_GOALS }
                ?: "Discipline"
        )
    }
    var selectedStepTarget by remember(initialPendingSetup) {
        mutableIntStateOf((initialPendingSetup?.dailyStepTarget ?: 10000).coerceIn(6000, 12000))
    }
    var authMethod by remember { mutableStateOf("Google") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    var selectedCountry by remember { mutableStateOf(countryDialCodes.first()) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var phoneInput by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendCooldown by remember { mutableIntStateOf(0) }

    val stepTargetPresets = listOf(6000, 8000, 10000, 12000)

    LaunchedEffect(resendCooldown) {
        if (resendCooldown > 0) {
            delay(1000L)
            resendCooldown -= 1
        }
    }

    val buildPendingSetup = {
        PendingAccountSetup(
            displayName = displayName.trim(),
            primaryGoal = selectedGoal,
            dailyStepTarget = selectedStepTarget
        )
    }

    val submitOtp: (String) -> Unit = { code ->
        val activeVerId = verificationId
        if (activeVerId != null && code.length == 6 && !isLoading) {
            errorMessage = null
            isLoading = true
            val pending = buildPendingSetup()
            verifyPhoneOtpCode(
                verificationId = activeVerId,
                otpCode = code,
                onAuthSuccess = {
                    isLoading = false
                    haptics.success()
                    onCreateAccountSuccess(pending)
                },
                onAuthError = { msg ->
                    isLoading = false
                    haptics.warning()
                    errorMessage = msg
                },
                scope = scope
            )
        }
    }

    BackHandler {
        haptics.tap()
        onBack()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackground()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                IosLargeTitleHeader(
                    title = "Create Account",
                    backLabel = "Back",
                    onBack = {
                        haptics.tap()
                        onBack()
                    }
                )

                if (skipGoalQuestions) {
                    Text(
                        text = "Your training level, metrics, and goal are already saved.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = vc.muted,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                LumaBentoCard(
                    accentHighlight = true,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    StyledTextField(
                        value = displayName,
                        onValueChange = {
                            if (it.length <= ProfileConstraints.MAX_DISPLAY_NAME_LEN) {
                                displayName = it
                            }
                        },
                        label = "Name",
                        placeholder = "Your name",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_account_name_input")
                    )

                    if (!skipGoalQuestions) {
                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "FOCUS",
                            style = MaterialTheme.typography.labelMedium,
                            color = vc.muted,
                            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProfileConstraints.ALLOWED_GOALS.forEach { goal ->
                                SelectableChip(
                                    label = goal,
                                    selected = selectedGoal == goal,
                                    onClick = {
                                        haptics.select()
                                        selectedGoal = goal
                                    },
                                    modifier = Modifier.testTag("create_account_goal_${goal.lowercase().replace(" ", "_")}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "STEP GOAL",
                            style = MaterialTheme.typography.labelMedium,
                            color = vc.muted,
                            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                        )

                        IosSegmentedControl(
                            options = stepTargetPresets.map { numberFmt.format(it) },
                            selectedOption = numberFmt.format(selectedStepTarget),
                            onSelect = { formatted ->
                                haptics.select()
                                val idx = stepTargetPresets.indexOfFirst { numberFmt.format(it) == formatted }
                                if (idx >= 0) selectedStepTarget = stepTargetPresets[idx]
                            },
                            testTagPrefix = "create_account_steps"
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    IosSegmentedControl(
                        options = listOf("Google", "Phone"),
                        selectedOption = authMethod,
                        onSelect = { selected ->
                            haptics.select()
                            authMethod = selected
                            errorMessage = null
                            infoMessage = null
                        },
                        testTagPrefix = "create_account_method"
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    AuthStatusBanner(errorMessage = errorMessage, infoMessage = infoMessage)

                    if (authMethod == "Google") {
                        GoogleAuthActionButton(
                            label = "Continue with Google",
                            isLoading = isLoading,
                            testTag = "create_account_google_button",
                            onClick = {
                                haptics.tap()
                                errorMessage = null
                                infoMessage = null
                                isLoading = true
                                val pending = buildPendingSetup()
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        haptics.success()
                                        onCreateAccountSuccess(pending)
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        haptics.warning()
                                        errorMessage = msg
                                    },
                                    onAuthCancelled = {
                                        isLoading = false
                                    },
                                    scope = scope
                                )
                            }
                        )
                    } else if (verificationId == null) {
                        PhoneNumberRow(
                            selectedCountry = selectedCountry,
                            phoneInput = phoneInput,
                            onPhoneChange = { if (it.length <= 16) phoneInput = it },
                            onOpenCountryPicker = {
                                haptics.tap()
                                showCountryPicker = true
                            },
                            inputTestTag = "create_account_phone_input"
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "SMS/OTP verification is on the way. You can use Google, Email, or Guest mode immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VeeryaTheme.colors.muted
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        PrimaryAccentButton(
                            text = if (isLoading) "Sending..." else "Send OTP",
                            icon = Icons.Filled.Sms,
                            enabled = !isLoading,
                            onClick = {
                                haptics.tap()
                                val localDigits = phoneInput.filter { it.isDigit() }
                                if (localDigits.length < 10) {
                                    haptics.warning()
                                    errorMessage = "Enter a valid 10-digit mobile number."
                                    return@PrimaryAccentButton
                                }
                                val formatted = buildE164Phone(selectedCountry.dial, localDigits)
                                errorMessage = null
                                infoMessage = null
                                isLoading = true
                                val pending = buildPendingSetup()
                                sendPhoneVerificationCode(
                                    context = context,
                                    phoneNumberRaw = formatted,
                                    resendToken = null,
                                    onCodeSent = { verId, token ->
                                        isLoading = false
                                        verificationId = verId
                                        resendToken = token
                                        resendCooldown = 60
                                        haptics.success()
                                        infoMessage = "Code sent to $formatted"
                                    },
                                    onAutoVerified = {
                                        isLoading = false
                                        haptics.success()
                                        onCreateAccountSuccess(pending)
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        haptics.warning()
                                        errorMessage = msg
                                    },
                                    scope = scope
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_account_send_otp_button")
                        )
                    } else {
                        OtpDigitBoxes(
                            otp = otpCode,
                            onOtpChange = { next ->
                                if (next.length != otpCode.length) haptics.tap()
                                otpCode = next
                                if (next.length == 6) {
                                    submitOtp(next)
                                }
                            },
                            testTag = "create_account_otp_input"
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        PrimaryAccentButton(
                            text = if (isLoading) "Verifying..." else "Verify & Create",
                            enabled = !isLoading && otpCode.length == 6,
                            onClick = {
                                haptics.tap()
                                submitOtp(otpCode)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_account_verify_otp_button")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IosSecondaryButton(
                                text = "Edit",
                                enabled = !isLoading,
                                onClick = {
                                    haptics.tap()
                                    verificationId = null
                                    otpCode = ""
                                    resendCooldown = 0
                                    errorMessage = null
                                    infoMessage = null
                                },
                                modifier = Modifier.weight(1f)
                            )
                            val canResend = !isLoading && resendCooldown == 0
                            IosSecondaryButton(
                                text = if (resendCooldown > 0) "Resend ${resendCooldown}s" else "Resend",
                                enabled = canResend,
                                onClick = {
                                    haptics.tap()
                                    val formatted = buildE164Phone(selectedCountry.dial, phoneInput)
                                    errorMessage = null
                                    infoMessage = null
                                    isLoading = true
                                    val pending = buildPendingSetup()
                                    sendPhoneVerificationCode(
                                        context = context,
                                        phoneNumberRaw = formatted,
                                        resendToken = resendToken,
                                        onCodeSent = { verId, token ->
                                            isLoading = false
                                            verificationId = verId
                                            resendToken = token
                                            resendCooldown = 60
                                            haptics.success()
                                            infoMessage = "New code sent."
                                        },
                                        onAutoVerified = {
                                            isLoading = false
                                            haptics.success()
                                            onCreateAccountSuccess(pending)
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            haptics.warning()
                                            errorMessage = msg
                                        },
                                        scope = scope
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Have an account? ",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                    Text(
                        text = "Sign in",
                        style = MaterialTheme.typography.titleSmall,
                        color = vc.accent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                haptics.tap()
                                onSwitchToLogin()
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .testTag("create_account_switch_to_login_button")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showCountryPicker) {
        CountryPickerSheet(
            selected = selectedCountry,
            onSelect = {
                haptics.select()
                selectedCountry = it
                showCountryPicker = false
            },
            onDismiss = { showCountryPicker = false }
        )
    }
}

@Composable
private fun PhoneNumberRow(
    selectedCountry: CountryDialCode,
    phoneInput: String,
    onPhoneChange: (String) -> Unit,
    onOpenCountryPicker: () -> Unit,
    inputTestTag: String
) {
    val vc = VeeryaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onOpenCountryPicker,
            shape = RoundedCornerShape(16.dp),
            color = vc.surfaceElevated,
            border = BorderStroke(1.dp, vc.border),
            modifier = Modifier
                .heightIn(min = 56.dp)
                .testTag("phone_country_code_chip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = selectedCountry.dial,
                    style = MaterialTheme.typography.titleSmall,
                    color = vc.foreground,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Select country code",
                    tint = vc.muted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        StyledTextField(
            value = phoneInput,
            onValueChange = onPhoneChange,
            label = "",
            placeholder = "Phone number",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier
                .weight(1f)
                .testTag(inputTestTag)
        )
    }
}

/**
 * 6-Box Segmented OTP Input powered by a single transparent BasicTextField so paste,
 * backspace, keyboard focus, and instant 6th-digit completion work cleanly.
 */
@Composable
private fun OtpDigitBoxes(
    otp: String,
    onOtpChange: (String) -> Unit,
    testTag: String
) {
    val vc = VeeryaTheme.colors
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { focusRequester.requestFocus() }
    ) {
        BasicTextField(
            value = otp,
            onValueChange = { raw ->
                val digits = raw.filter { it.isDigit() }.take(6)
                onOtpChange(digits)
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            cursorBrush = SolidColor(Color.Transparent),
            modifier = Modifier
                .matchParentSize()
                .alpha(0.01f)
                .focusRequester(focusRequester)
                .testTag(testTag)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(6) { index ->
                val char = otp.getOrNull(index)?.toString() ?: ""
                val isActive = index == otp.length.coerceAtMost(5)
                val borderColor = when {
                    char.isNotEmpty() -> vc.accent
                    isActive -> vc.foreground.copy(alpha = 0.65f)
                    else -> vc.border
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(vc.surfaceElevated)
                        .border(
                            BorderStroke(if (isActive || char.isNotEmpty()) 1.5.dp else 1.dp, borderColor),
                            RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = char,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = ClaudeSerifFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = vc.foreground
                    )
                }
            }
        }
    }
}

@Composable
private fun CountryPickerSheet(
    selected: CountryDialCode,
    onSelect: (CountryDialCode) -> Unit,
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = "Country Code"
    ) {
        LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
            countryDialCodes.forEachIndexed { idx, item ->
                IosListRow(
                    title = item.name,
                    trailingText = item.dial,
                    titleColor = if (item == selected) vc.accent else vc.foreground,
                    onClick = { onSelect(item) }
                )
                if (idx < countryDialCodes.lastIndex) {
                    IosHairlineDivider(insetStart = 16.dp)
                }
            }
        }
    }
}

@Composable
private fun AuthStatusBanner(
    errorMessage: String?,
    infoMessage: String?
) {
    val vc = VeeryaTheme.colors
    if (errorMessage != null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(vc.dangerBg)
                .border(BorderStroke(1.dp, vc.dangerBorder), RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = if (vc.isDark) com.example.ui.theme.StudioPalette.EmberSoftRose else vc.dangerText,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
    } else if (infoMessage != null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(vc.green.copy(alpha = 0.14f))
                .border(BorderStroke(1.dp, vc.green.copy(alpha = 0.34f)), RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Text(
                text = infoMessage,
                style = MaterialTheme.typography.bodySmall,
                color = vc.green
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun GoogleAuthActionButton(
    label: String,
    isLoading: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val container = if (vc.isDark) com.example.ui.theme.StudioPalette.StageCrispWhite else com.example.ui.theme.StudioPalette.StageSlateDeep
    val content = if (vc.isDark) com.example.ui.theme.StudioPalette.StageElevatedDark else com.example.ui.theme.StudioPalette.StageCrispWhite
    val badgeBg = if (vc.isDark) com.example.ui.theme.StudioPalette.StageElevatedDark.copy(alpha = 0.08f) else com.example.ui.theme.ObsidianForeground.copy(alpha = 0.14f)

    Button(
        onClick = onClick,
        enabled = !isLoading,
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = container.copy(alpha = 0.45f),
            disabledContentColor = content.copy(alpha = 0.7f)
        ),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(
            0.85.dp,
            if (vc.isDark) com.example.ui.theme.ObsidianForeground.copy(alpha = 0.45f) else com.example.ui.theme.PureOledBlack.copy(alpha = 0.12f)
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .testTag(testTag)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = content
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Connecting...",
                style = MaterialTheme.typography.labelLarge,
                color = content,
                textAlign = TextAlign.Center
            )
        } else {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "G",
                    style = MaterialTheme.typography.titleSmall,
                    color = content,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = content,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
