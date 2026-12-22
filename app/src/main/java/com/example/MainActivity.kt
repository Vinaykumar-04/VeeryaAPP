package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.analytics.VeeryaAnalytics
import com.example.data.ModuleName
import com.example.data.VeeryaRepository
import com.example.data.core.VeeryaCoreDatabase
import com.example.firebase.GuestSessionStore
import com.example.firebase.PendingAccountSetup
import com.example.firebase.UserCloudRepository
import com.example.firebase.authStateFlow
import com.example.firebase.signOutWithGoogle
import com.example.notifications.VeeryaNotificationManager
import com.example.sensor.DeviceStepTracker
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.VeeryaApp
import com.example.ui.components.VeeryaLaunchRevealOverlay
import com.example.ui.screens.AwakeningOnboardingScreen
import com.example.ui.screens.AwakeningResult
import com.example.ui.screens.OnboardingAuthFlow
import com.example.ui.theme.VeeryaCharyaTheme
import com.example.viewmodel.VeeryaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val pendingDeepLinkModule = mutableStateOf<ModuleName?>(null)

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureAppCheck(this, intent)
        VeeryaAnalytics.init(this)
        VeeryaNotificationManager.ensureChannels(this)
        extractModuleFromIntent(intent)?.let { pendingDeepLinkModule.value = it }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            var isDarkSystemBars by remember { mutableStateOf(true) }

            LaunchedEffect(isDarkSystemBars) {
                if (isDarkSystemBars) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                }
            }

            var showLaunchReveal by rememberSaveable {
                mutableStateOf(
                    FirebaseAuth.getInstance().currentUser != null ||
                        GuestSessionStore.isLocalGuest(this@MainActivity)
                )
            }
            var activeBrandCustomization by remember { mutableStateOf(com.example.data.AppCustomization()) }
            var activeTapasyaUnlocked by remember { mutableStateOf(false) }

            Box(modifier = Modifier.fillMaxSize()) {
                VeeryaRootNavigation(
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    pendingDeepLinkModule = pendingDeepLinkModule.value,
                    onConsumeDeepLink = { pendingDeepLinkModule.value = null },
                    onThemeChanged = { isDark -> isDarkSystemBars = isDark },
                    onBrandAppearanceChanged = { custom, tapasya ->
                        activeBrandCustomization = custom
                        activeTapasyaUnlocked = tapasya
                    },
                    onReplayBrandReveal = { showLaunchReveal = true }
                )

                VeeryaLaunchRevealOverlay(
                    visible = showLaunchReveal,
                    onFinished = { showLaunchReveal = false },
                    customization = activeBrandCustomization,
                    tapasyaUnlocked = activeTapasyaUnlocked,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!intent.getStringExtra("FIREBASE_APPCHECK_DEBUG_TOKEN").isNullOrEmpty()) {
            configureAppCheck(this, intent)
        }
        extractModuleFromIntent(intent)?.let { pendingDeepLinkModule.value = it }
    }

    private fun extractModuleFromIntent(intent: Intent?): ModuleName? {
        val raw = intent?.getStringExtra(VeeryaNotificationManager.EXTRA_START_MODULE) ?: return null
        return ModuleName.entries.firstOrNull { it.name == raw }
    }
}

@Composable
private fun VeeryaRootNavigation(
    widthSizeClass: WindowWidthSizeClass,
    pendingDeepLinkModule: ModuleName?,
    onConsumeDeepLink: () -> Unit,
    onThemeChanged: (Boolean) -> Unit,
    onBrandAppearanceChanged: (com.example.data.AppCustomization, Boolean) -> Unit,
    onReplayBrandReveal: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    var isLocalGuest by remember { mutableStateOf(GuestSessionStore.isLocalGuest(context)) }
    var pendingAccountSetup by remember { mutableStateOf<PendingAccountSetup?>(null) }
    var pendingGuestNotice by remember { mutableStateOf<String?>(null) }

    // Keep FirebaseAuth listener active even while Credential Manager account picker overlays pause the Activity,
    // and re-sync on ON_RESUME in case auth state changed while the overlay was covering the Activity.
    DisposableEffect(auth, lifecycleOwner) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentUser = auth.currentUser
            }
        }
        auth.addAuthStateListener(listener)
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        currentUser = auth.currentUser
        onDispose {
            auth.removeAuthStateListener(listener)
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
        }
    }

    LaunchedEffect(currentUser) {
        if (currentUser != null && isLocalGuest) {
            GuestSessionStore.setLocalGuest(context, false)
            isLocalGuest = false
        }
    }

    var showBackupAuthScreen by remember { mutableStateOf(false) }
    var pendingAwakeningResult by remember { mutableStateOf<AwakeningResult?>(null) }

    LaunchedEffect(currentUser?.uid) {
        val nextUid = currentUser?.uid
        val prevUid = GuestSessionStore.getLastActiveUid(context)
        if (!nextUid.isNullOrBlank()) {
            if (GuestSessionStore.shouldResetUserScopedData(prevUid, nextUid, isCredentialLinkUpgrade = false)) {
                withContext(Dispatchers.IO) {
                    val coreDb = VeeryaCoreDatabase.getInstance(context)
                    coreDb.coreDao().clearAllCardioSessions()
                    coreDb.coreDao().clearAllCustomPlans()
                    com.example.data.CustomRecipeStore.clear(context)
                    GuestSessionStore.setHasSeenTutorial(context, false)
                }
            }
            GuestSessionStore.setLastActiveUid(context, nextUid)
        }
    }

    val user = currentUser
    val isAuthenticated = user != null || isLocalGuest

    if (!isAuthenticated) {
        LaunchedEffect(Unit) { onThemeChanged(true) }
        VeeryaCharyaTheme(darkTheme = true) {
            if (!showBackupAuthScreen && !GuestSessionStore.isAwakeningDone(context)) {
                AwakeningOnboardingScreen(
                    onEnterAppAsGuest = { result ->
                        GuestSessionStore.setAwakeningDone(context, true)
                        GuestSessionStore.setStartingLevel(context, result.startingLevel)
                        GuestSessionStore.setLocalGuest(context, true)
                        GuestSessionStore.setLastActiveUid(context, GuestSessionStore.LOCAL_GUEST_UID)
                        com.example.firebase.PendingOnboardingStore.setPendingMode(
                            context,
                            com.example.firebase.LoginUserMode.EXISTING
                        )
                        VeeryaAnalytics.logAwakeningCompleted(
                            startingLevel = result.startingLevel,
                            goal = result.primaryGoal,
                            tone = result.quoteTone
                        )
                        pendingAwakeningResult = result
                        pendingAccountSetup = PendingAccountSetup(
                            displayName = "Warrior",
                            primaryGoal = result.primaryGoal,
                            dailyStepTarget = if (result.startingLevel == "consistent") 10000 else 8000
                        )
                        pendingGuestNotice = null
                        isLocalGuest = true
                    },
                    onOpenBackupAuth = { result ->
                        GuestSessionStore.setAwakeningDone(context, true)
                        GuestSessionStore.setStartingLevel(context, result.startingLevel)
                        com.example.firebase.PendingOnboardingStore.setPendingMode(
                            context,
                            com.example.firebase.LoginUserMode.EXISTING
                        )
                        pendingAwakeningResult = result
                        pendingAccountSetup = PendingAccountSetup(
                            displayName = "Warrior",
                            primaryGoal = result.primaryGoal,
                            dailyStepTarget = if (result.startingLevel == "consistent") 10000 else 8000
                        )
                        showBackupAuthScreen = true
                    },
                    onOpenExistingSignIn = {
                        com.example.firebase.PendingOnboardingStore.setPendingMode(
                            context,
                            com.example.firebase.LoginUserMode.EXISTING
                        )
                        showBackupAuthScreen = true
                    }
                )
            } else {
                OnboardingAuthFlow(
                    initialPendingSetup = pendingAccountSetup,
                    skipGoalQuestions = pendingAwakeningResult != null,
                    comingFromAwakening = pendingAwakeningResult != null,
                    onPendingSetupPrepared = { setup ->
                        if (pendingAwakeningResult == null) {
                            pendingAccountSetup = setup
                        } else if (setup != null && setup.displayName.isNotBlank()) {
                            pendingAccountSetup = pendingAccountSetup?.copy(displayName = setup.displayName) ?: setup
                        }
                    },
                    onAuthSuccess = {
                        GuestSessionStore.setLocalGuest(context, false)
                        isLocalGuest = false
                        showBackupAuthScreen = false
                        // Synchronously capture signed-in user to prevent any bounce back to LoginScreen
                        currentUser = auth.currentUser
                    },
                    onLocalGuestFallback = { notice ->
                        GuestSessionStore.setLocalGuest(context, true)
                        pendingGuestNotice = notice
                        showBackupAuthScreen = false
                        isLocalGuest = true
                    }
                )
            }
        }
    } else {
        val uid = user?.uid ?: GuestSessionStore.LOCAL_GUEST_UID
        val runningAsLocalGuest = user == null && isLocalGuest
        val scope = rememberCoroutineScope()
        val credentialManager = remember(context) { CredentialManager.create(context) }

        key(uid) {
            val capturedSetup = remember(uid) { pendingAccountSetup }
            val capturedNotice = remember(uid) { pendingGuestNotice }
            LaunchedEffect(uid) {
                if (pendingAccountSetup != null) {
                    pendingAccountSetup = null
                }
                if (pendingGuestNotice != null) {
                    pendingGuestNotice = null
                }
            }

            val viewModel: VeeryaViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        VeeryaViewModel(
                            appContext = app.applicationContext,
                            currentUserId = uid,
                            initialDisplayName = user?.displayName ?: if (user?.isAnonymous == true || runningAsLocalGuest) "Guest Warrior" else null,
                            initialEmail = user?.email,
                            initialPhoneNumber = user?.phoneNumber,
                            pendingSetup = capturedSetup,
                            repository = VeeryaRepository(app, uid),
                            cloudRepository = UserCloudRepository(db),
                            stepTracker = DeviceStepTracker(app, uid),
                            initialIsLocalGuest = runningAsLocalGuest,
                            initialStatusNotice = capturedNotice
                        )
                    }
                }
            )

            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(uid, pendingAwakeningResult) {
                val aw = pendingAwakeningResult ?: return@LaunchedEffect
                viewModel.applyAwakeningSetup(
                    startingLevel = aw.startingLevel,
                    weightKg = aw.weightKg,
                    heightCm = aw.heightCm,
                    primaryGoal = aw.primaryGoal,
                    quoteTone = aw.quoteTone,
                    targetCalories = aw.targetCalories,
                    targetProteinG = aw.targetProteinG
                )
                pendingAwakeningResult = null
            }
            val isDark = uiState.theme != "light"
            LaunchedEffect(isDark) { onThemeChanged(isDark) }
            LaunchedEffect(uiState.customization, uiState.tapasyaUnlocked) {
                onBrandAppearanceChanged(uiState.customization, uiState.tapasyaUnlocked)
            }

            VeeryaCharyaTheme(
                darkTheme = isDark,
                customization = uiState.customization
            ) {
                VeeryaApp(
                    viewModel = viewModel,
                    widthSizeClass = widthSizeClass,
                    pendingDeepLinkModule = pendingDeepLinkModule,
                    onConsumeDeepLink = onConsumeDeepLink,
                    onReplayBrandReveal = onReplayBrandReveal,
                    onSignOut = {
                        GuestSessionStore.setLocalGuest(context, false)
                        isLocalGuest = false
                        signOutWithGoogle(
                            credentialManager = credentialManager,
                            scope = scope,
                            onBeforeSignOut = { viewModel.prepareForSignOut() }
                        )
                    }
                )
            }
        }
    }
}
