package com.example.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.example.BuildConfig
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"

private fun authLogW(message: String, throwable: Throwable? = null) {
    if (!BuildConfig.DEBUG) return
    if (throwable != null) Log.w(AUTH_TAG, message, throwable) else Log.w(AUTH_TAG, message)
}

private fun authLogE(message: String, throwable: Throwable? = null) {
    if (!BuildConfig.DEBUG) return
    if (throwable != null) Log.e(AUTH_TAG, message, throwable) else Log.e(AUTH_TAG, message)
}

data class PendingAccountSetup(
    val displayName: String,
    val primaryGoal: String,
    val dailyStepTarget: Int
)

enum class LoginUserMode {
    EXISTING,
    NEW
}

/**
 * Synchronously bridges the Login screen's Existing vs New User choice across
 * FirebaseAuth.AuthStateListener recompositions with zero race conditions.
 */
object PendingOnboardingStore {
    private const val PREFS_NAME = "veerya_onboarding_intent"
    private const val KEY_PENDING_MODE = "pending_login_user_mode"

    fun setPendingMode(context: Context, mode: LoginUserMode) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PENDING_MODE, mode.name)
            .apply()
    }

    fun consumePendingMode(context: Context): LoginUserMode? {
        val prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PENDING_MODE, null) ?: return null
        prefs.edit().remove(KEY_PENDING_MODE).apply()
        return LoginUserMode.entries.firstOrNull { it.name == raw }
    }
}

object GuestSessionStore {
    private const val PREFS_NAME = "veerya_guest_session"
    private const val KEY_IS_LOCAL_GUEST = "is_local_guest"
    private const val KEY_LAST_ACTIVE_UID = "last_active_uid"
    private const val KEY_AWAKENING_DONE = "awakening_onboarding_done"
    private const val KEY_STARTING_LEVEL = "awakening_starting_level"
    private const val KEY_HAS_SEEN_TUTORIAL = "has_seen_tutorial"
    const val LOCAL_GUEST_UID = "local_guest_device"

    fun hasSeenTutorial(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_HAS_SEEN_TUTORIAL, false)
    }

    fun setHasSeenTutorial(context: Context, seen: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HAS_SEEN_TUTORIAL, seen)
            .apply()
    }

    fun isLocalGuest(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_IS_LOCAL_GUEST, false)
    }

    fun setLocalGuest(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IS_LOCAL_GUEST, enabled)
            .apply()
    }

    fun getLastActiveUid(context: Context): String? {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_ACTIVE_UID, null)
    }

    fun setLastActiveUid(context: Context, uid: String?) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_ACTIVE_UID, uid)
            .apply()
    }

    /**
     * Pure helper: returns true only when a signed-in UID genuinely changed from another
     * real account and it was NOT a credential-link upgrade of the same UID.
     */
    fun shouldResetUserScopedData(
        previousUid: String?,
        newUid: String?,
        isCredentialLinkUpgrade: Boolean
    ): Boolean {
        if (isCredentialLinkUpgrade) return false
        if (newUid.isNullOrBlank()) return false
        if (previousUid.isNullOrBlank()) return false
        if (previousUid == LOCAL_GUEST_UID) return false
        return previousUid != newUid
    }

    fun isAwakeningDone(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AWAKENING_DONE, false)
    }

    fun setAwakeningDone(context: Context, done: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AWAKENING_DONE, done)
            .apply()
    }

    fun setStartingLevel(context: Context, level: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STARTING_LEVEL, level)
            .apply()
    }

    fun getStartingLevel(context: Context): String {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_STARTING_LEVEL, "starting_out") ?: "starting_out"
    }
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private const val TYPE_GOOGLE_ID_TOKEN_SIWG_CREDENTIAL =
    "com.google.android.libraries.identity.googleid.TYPE_GOOGLE_ID_TOKEN_SIWG_CREDENTIAL"

// Remember during the current process session if GetSignInWithGoogleOption bounced on this device,
// so subsequent taps immediately present the GetGoogleIdOption(filterByAuthorizedAccounts = false) picker.
@Volatile
private var preferGoogleIdPickerOnDevice: Boolean = false

private fun mapGoogleSignInError(e: Throwable): String {
    return when (e) {
        is GoogleIdTokenParsingException ->
            "Received an invalid Google sign-in token. Please try again."
        is FirebaseNetworkException ->
            "Network connection lost while signing in. Check your internet and try again."
        is NoCredentialException ->
            "No Google account is signed in on this device yet. Add a Google account in device Settings or sign in with Email / Guest."
        is GetCredentialProviderConfigurationException ->
            "Google Play Services Credential Manager needs an update on this device. Update Google Play Services or use Email / Guest."
        is GetCredentialUnsupportedException ->
            "Google Sign-In isn't supported on this device. Continue with Email or Guest."
        is GetCredentialInterruptedException ->
            "Google Sign-In was interrupted. Please tap Continue with Google again."
        is FirebaseAuthException -> when (e.errorCode.uppercase()) {
            "ERROR_NETWORK_REQUEST_FAILED" ->
                "Network connection lost. Check your internet and try again."
            "ERROR_INVALID_CREDENTIAL" ->
                "Google sign-in token was rejected by Firebase Auth. Check device date/time and SHA-1 configuration, then retry."
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Google Sign-In is disabled in Firebase Console. Enable Google under Authentication → Sign-in method."
            "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
                "An account already exists with this email using a different sign-in method."
            "ERROR_USER_DISABLED" ->
                "This account has been disabled."
            else -> e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Google Sign-In failed (${e.errorCode}). Please try again."
        }
        is GetCredentialException ->
            e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                ?: "Google Sign-In couldn't complete. Make sure a Google account is active on this device."
        else -> e.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Google Sign-In failed. Please try again."
    }
}

private fun buildSignInWithGoogleRequest(clientId: String): GetCredentialRequest {
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    return GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
}

private fun buildGoogleIdRequest(
    clientId: String,
    filterByAuthorizedAccounts: Boolean,
    autoSelectEnabled: Boolean
): GetCredentialRequest {
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(filterByAuthorizedAccounts)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(autoSelectEnabled)
        .build()
    return GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
}

private fun extractGoogleIdToken(cred: Credential): String {
    val isGoogleIdCredential = cred is CustomCredential && (
        cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL ||
            cred.type == TYPE_GOOGLE_ID_TOKEN_SIWG_CREDENTIAL
        )
    if (!isGoogleIdCredential) {
        throw IllegalStateException("Unexpected credential type (${cred.type}) returned by Google Sign-In.")
    }
    val token = GoogleIdTokenCredential.createFrom((cred as CustomCredential).data).idToken
    if (token.isBlank()) {
        throw IllegalStateException("Google returned an empty sign-in token. Please try again.")
    }
    return token
}

private suspend fun exchangeGoogleIdTokenWithFirebase(
    context: Context,
    idToken: String
): FirebaseUser = withContext(NonCancellable) {
    val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
    val auth = Firebase.auth
    val authResult = auth.signInWithCredential(firebaseCredential).await()
    val signedInUser = authResult.user ?: auth.currentUser
        ?: throw IllegalStateException("Sign-in did not establish a Firebase session. Please try again.")
    GuestSessionStore.setLocalGuest(context, false)
    signedInUser
}

private suspend fun fetchInteractiveGoogleCredential(
    activity: Activity,
    credentialManager: CredentialManager,
    clientId: String
): Credential {
    // Always supply strictly ONE credential option per GetCredentialRequest (Android API 36 requirement).
    val useGoogleIdFirst = preferGoogleIdPickerOnDevice
    val firstRequest = if (useGoogleIdFirst) {
        buildGoogleIdRequest(
            clientId = clientId,
            filterByAuthorizedAccounts = false,
            autoSelectEnabled = false
        )
    } else {
        buildSignInWithGoogleRequest(clientId)
    }

    val firstAttemptStartMs = System.currentTimeMillis()
    return try {
        credentialManager.getCredential(activity, firstRequest).credential
    } catch (primaryErr: GetCredentialCancellationException) {
        val rawDetail = (primaryErr.errorMessage?.toString() ?: primaryErr.message).orEmpty().trim()
        val elapsedMs = System.currentTimeMillis() - firstAttemptStartMs
        // On physical devices, GetSignInWithGoogleOption can close back with a cancellation
        // either immediately (< 400ms Play Services auto-reject), after an account tap (> 900ms),
        // or with a Play Services error message. Fall back once to GetGoogleIdOption with
        // setFilterByAuthorizedAccounts(false) so all device Google accounts are selectable.
        val shouldTryGoogleIdFallback = !useGoogleIdFirst && (
            isPlayServicesAuthFailureMessage(rawDetail) ||
                elapsedMs < 400L ||
                elapsedMs > 900L
            )
        if (shouldTryGoogleIdFallback) {
            Log.w(
                AUTH_TAG,
                "GetSignInWithGoogleOption returned cancellation after ${elapsedMs}ms ($rawDetail); retrying once with GetGoogleIdOption(filterByAuthorizedAccounts=false)",
                primaryErr
            )
            preferGoogleIdPickerOnDevice = true
            val fallbackRequest = buildGoogleIdRequest(
                clientId = clientId,
                filterByAuthorizedAccounts = false,
                autoSelectEnabled = false
            )
            credentialManager.getCredential(activity, fallbackRequest).credential
        } else {
            throw primaryErr
        }
    } catch (primaryErr: CancellationException) {
        throw primaryErr
    } catch (primaryErr: GetCredentialException) {
        Log.w(
            AUTH_TAG,
            "Primary Google Sign-In request failed (${primaryErr.javaClass.simpleName}: ${primaryErr.type}); retrying once with alternate single-option request",
            primaryErr
        )
        val fallbackRequest = if (useGoogleIdFirst) {
            preferGoogleIdPickerOnDevice = false
            buildSignInWithGoogleRequest(clientId)
        } else {
            preferGoogleIdPickerOnDevice = true
            buildGoogleIdRequest(
                clientId = clientId,
                filterByAuthorizedAccounts = false,
                autoSelectEnabled = false
            )
        }
        credentialManager.getCredential(activity, fallbackRequest).credential
    }
}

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
    if (clientId.isBlank()) {
        onUnauthenticated()
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onUnauthenticated()
        return
    }
    val request = buildGoogleIdRequest(
        clientId = clientId,
        filterByAuthorizedAccounts = true,
        autoSelectEnabled = true
    )
    val launchScope = (activity as? LifecycleOwner)?.lifecycleScope ?: scope
    launchScope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            val token = extractGoogleIdToken(cred)
            exchangeGoogleIdTokenWithFirebase(context, token)
            withContext(Dispatchers.Main.immediate) { onAuthSuccess() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            withContext(Dispatchers.Main.immediate) { onUnauthenticated() }
        }
    }
}

private val REGISTERED_ANDROID_SHA1S = setOf(
    "40:BF:54:F4:A0:F8:FB:F7:53:50:D1:75:5F:9E:BD:A8:6D:EE:60:D2",
    "01:7D:6C:4F:81:F9:C7:D5:56:46:44:D3:55:0D:91:2B:A9:F5:EC:B1"
)

@Suppress("DEPRECATION")
fun getAppSigningSha1(context: Context): String? {
    return runCatching {
        val pm = context.packageManager
        val signatures = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES)
            info.signingInfo?.apkContentsSigners ?: info.signingInfo?.signingCertificateHistory
        } else {
            pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.GET_SIGNATURES).signatures
        }
        val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return null
        val digest = java.security.MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { b -> String.format(java.util.Locale.US, "%02X", b) }
    }.getOrNull()
}

private fun isPlayServicesAuthFailureMessage(raw: String): Boolean {
    val lower = raw.lowercase(java.util.Locale.US)
    return lower.contains("reauth") ||
        lower.contains("[16]") ||
        lower.contains("16:") ||
        lower.contains("developer") ||
        lower.contains("28436") ||
        lower.contains("28444") ||
        lower.contains("signature") ||
        lower.contains("mismatch") ||
        lower.contains("failed") ||
        lower.contains("error") ||
        lower.contains("cannot find") ||
        lower.contains("no credential")
}

private fun formatCancellationDiagnostic(
    context: Context,
    rawDetail: String,
    elapsedMs: Long
): String? {
    if (!BuildConfig.DEBUG) {
        return when {
            isPlayServicesAuthFailureMessage(rawDetail) || elapsedMs > 1200L ->
                "Google Sign-In couldn't complete. Please check your internet connection and Google account, then try again."
            else -> null
        }
    }
    val runtimeSha1 = getAppSigningSha1(context)
    val isUnregisteredBuildKey = runtimeSha1 != null && runtimeSha1 !in REGISTERED_ANDROID_SHA1S
    return when {
        isUnregisteredBuildKey ->
            "This APK's signing SHA-1 ($runtimeSha1) isn't registered in Firebase yet. " +
                "Add it under Firebase Console → Project Settings → Your Android App → Add fingerprint, or install the freshly exported APK."
        isPlayServicesAuthFailureMessage(rawDetail) ->
            "Google Play Services rejected sign-in ($rawDetail). " +
                "Verify SHA-1 (${runtimeSha1 ?: "unknown"}) in Firebase Console or check your device's Google account sync."
        elapsedMs > 1200L ->
            if (rawDetail.isNotBlank()) {
                "Google Sign-In didn't finish ($rawDetail). Check your internet & Google account sync, then retry."
            } else {
                "Google Sign-In closed before completing. Ensure your Google account is active on this device and try again."
            }
        else -> null
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit,
    scope: CoroutineScope
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found.")
        return
    }
    if (clientId.isBlank()) {
        onAuthError("Google Sign-In client ID is empty.")
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError("Unable to launch Google Sign-In from this context.")
        return
    }

    // Anchor the coroutine to the Activity lifecycle so Compose recompositions while the
    // Google account picker overlay pauses the Activity cannot cancel the Firebase credential exchange.
    val launchScope = (activity as? LifecycleOwner)?.lifecycleScope ?: scope
    val activeCredentialManager = CredentialManager.create(activity)

    launchScope.launch {
        val startedAtMs = System.currentTimeMillis()
        try {
            val cred = fetchInteractiveGoogleCredential(
                activity = activity,
                credentialManager = activeCredentialManager,
                clientId = clientId
            )
            val idToken = extractGoogleIdToken(cred)
            exchangeGoogleIdTokenWithFirebase(context = activity.applicationContext, idToken = idToken)
            withContext(Dispatchers.Main.immediate) { onAuthSuccess() }
        } catch (e: GetCredentialCancellationException) {
            val rawDetail = (e.errorMessage?.toString() ?: e.message).orEmpty().trim()
            Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: $rawDetail", e)
            val elapsedMs = System.currentTimeMillis() - startedAtMs
            val diagnostic = formatCancellationDiagnostic(activity, rawDetail, elapsedMs)
            withContext(Dispatchers.Main.immediate) {
                if (diagnostic != null) onAuthError(diagnostic) else onAuthCancelled()
            }
        } catch (e: CancellationException) {
            // Re-throw so LeftCompositionCancellationException on LoginScreen unmount never reports as an error
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            val baseError = mapGoogleSignInError(e)
            val finalError = if (BuildConfig.DEBUG) {
                val runtimeSha1 = getAppSigningSha1(activity)
                val isUnregisteredBuildKey = runtimeSha1 != null && runtimeSha1 !in REGISTERED_ANDROID_SHA1S
                if (isUnregisteredBuildKey) {
                    "$baseError (App SHA-1: $runtimeSha1 is not registered in Firebase.)"
                } else {
                    baseError
                }
            } else {
                baseError
            }
            withContext(Dispatchers.Main.immediate) { onAuthError(finalError) }
        }
    }
}

fun signOutWithGoogle(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onBeforeSignOut: () -> Unit = {},
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                onBeforeSignOut()
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                authLogW("Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                withContext(Dispatchers.Main.immediate) { onSignOutComplete() }
            }
        }
    }
}

fun normalizeE164PhoneNumber(rawInput: String): String {
    val trimmed = rawInput.trim()
    val hasPlus = trimmed.startsWith("+")
    val digits = trimmed.filter { it.isDigit() }
    if (digits.isEmpty()) return ""
    return if (hasPlus) "+$digits" else "+$digits"
}

fun sendPhoneVerificationCode(
    context: Context,
    phoneNumberRaw: String,
    resendToken: com.google.firebase.auth.PhoneAuthProvider.ForceResendingToken? = null,
    onCodeSent: (verificationId: String, token: com.google.firebase.auth.PhoneAuthProvider.ForceResendingToken) -> Unit,
    onAutoVerified: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope
) {
    val formatted = normalizeE164PhoneNumber(phoneNumberRaw)
    if (formatted.length < 10 || formatted.length > 16) {
        onAuthError("Enter a valid phone number with country code (e.g. +14155550199 or +919876543210).")
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError("Unable to start phone verification from this screen.")
        return
    }

    val callbacks = object : com.google.firebase.auth.PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: com.google.firebase.auth.PhoneAuthCredential) {
            scope.launch {
                try {
                    FirebaseAuth.getInstance().signInWithCredential(credential).await()
                    onAutoVerified()
                } catch (e: Exception) {
                    authLogE("Phone auto-verification sign-in failed", e)
                    onAuthError(mapPhoneAuthError(e))
                }
            }
        }

        override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
            authLogE("Phone verification failed", e)
            onAuthError(mapPhoneAuthError(e))
        }

        override fun onCodeSent(
            verificationId: String,
            token: com.google.firebase.auth.PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token)
        }
    }

    try {
        val builder = com.google.firebase.auth.PhoneAuthOptions.newBuilder(FirebaseAuth.getInstance())
            .setPhoneNumber(formatted)
            .setTimeout(60L, java.util.concurrent.TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resendToken != null) {
            builder.setForceResendingToken(resendToken)
        }
        com.google.firebase.auth.PhoneAuthProvider.verifyPhoneNumber(builder.build())
    } catch (e: Exception) {
        authLogE("Failed to initiate phone verification", e)
        onAuthError(mapPhoneAuthError(e))
    }
}

fun verifyPhoneOtpCode(
    verificationId: String,
    otpCode: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope
) {
    val cleanCode = otpCode.filter { it.isDigit() }
    if (cleanCode.length != 6) {
        onAuthError("Enter the 6-digit verification code sent via SMS.")
        return
    }
    scope.launch {
        try {
            val credential = com.google.firebase.auth.PhoneAuthProvider.getCredential(
                verificationId,
                cleanCode
            )
            FirebaseAuth.getInstance().signInWithCredential(credential).await()
            onAuthSuccess()
        } catch (e: Exception) {
            authLogE("OTP verification failed", e)
            onAuthError(mapPhoneAuthError(e))
        }
    }
}

private fun mapPhoneAuthError(e: Exception): String {
    val raw = e.localizedMessage.orEmpty()
    val upper = raw.uppercase()
    return when {
        "OPERATION_NOT_ALLOWED" in upper || "CONFIGURATION_NOT_FOUND" in upper || "BILLING_NOT_ENABLED" in upper ->
            "SMS/OTP verification is on the way. Continue as Guest, Google, or Email for now."
        "QUOTA_EXCEEDED" in upper || "TOO_MANY_REQUESTS" in upper ->
            "SMS limit reached right now. SMS/OTP verification is on the way—please use Google or Guest mode."
        "INVALID_PHONE_NUMBER" in upper || "MISSING_PHONE_NUMBER" in upper ->
            "Enter a valid 10-digit mobile number with your country code (e.g. +91)."
        "INVALID_VERIFICATION_CODE" in upper ->
            "Incorrect 6-digit OTP code. Check the SMS and try again."
        "SESSION_EXPIRED" in upper ->
            "Verification code expired. Tap Resend Code to get a new SMS."
        "APP_NOT_AUTHORIZED" in upper || "MISSING_CLIENT_IDENTIFIER" in upper || "CAPTCHA_CHECK_FAILED" in upper ->
            "SMS verification isn't authorized on this build yet. Please use Google or Email sign-in."
        "CREDENTIAL_ALREADY_IN_USE" in upper || "ERROR_CREDENTIAL_ALREADY_IN_USE" in upper ->
            "This phone number is already linked to another account. Sign in to that account instead."
        "NETWORK_REQUEST_FAILED" in upper || "ERROR_NETWORK_REQUEST_FAILED" in upper ->
            "You're offline. Reconnect or continue in Guest mode."
        "INTERNAL_ERROR" in upper ->
            "SMS service is temporarily unavailable. Continue with Google or Guest mode."
        raw.isNotBlank() ->
            "SMS/OTP verification is on the way. Please continue with Google, Email, or Guest mode."
        else ->
            "SMS/OTP verification is on the way. Please continue with Google, Email, or Guest mode."
    }
}

private fun mapEmailOrGuestAuthError(e: Exception): String {
    val raw = e.localizedMessage.orEmpty()
    val upper = raw.uppercase()
    return when {
        "OPERATION_NOT_ALLOWED" in upper || "CONFIGURATION_NOT_FOUND" in upper ->
            "This sign-in method isn't enabled in Firebase Console yet. Enable it under Authentication → Sign-in method, or continue with Google."
        "EMAIL_EXISTS" in upper || "EMAIL_ALREADY_IN_USE" in upper || e is com.google.firebase.auth.FirebaseAuthUserCollisionException ->
            "An account with this email already exists. Try signing in instead."
        "INVALID_EMAIL" in upper ->
            "Please enter a valid email address."
        "WEAK_PASSWORD" in upper ->
            "Password must be at least 6 characters."
        "INVALID_CREDENTIAL" in upper || "WRONG_PASSWORD" in upper || "USER_NOT_FOUND" in upper ->
            "Incorrect email or password. Check your credentials or tap Forgot Password."
        "TOO_MANY_REQUESTS" in upper ->
            "Too many failed attempts. Please wait a moment before trying again."
        raw.isNotBlank() -> raw
        else -> "Authentication failed. Please try again."
    }
}

fun signInWithEmailPassword(
    emailRaw: String,
    password: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope
) {
    val email = emailRaw.trim()
    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
        onAuthError("Enter a valid email address.")
        return
    }
    if (password.length < 6) {
        onAuthError("Password must be at least 6 characters.")
        return
    }
    scope.launch {
        try {
            FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password).await()
            onAuthSuccess()
        } catch (e: Exception) {
            authLogE("Email sign-in failed", e)
            onAuthError(mapEmailOrGuestAuthError(e))
        }
    }
}

fun createAccountWithEmailPassword(
    emailRaw: String,
    password: String,
    displayName: String = "",
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope
) {
    val email = emailRaw.trim()
    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
        onAuthError("Enter a valid email address.")
        return
    }
    if (password.length < 6) {
        onAuthError("Password must be at least 6 characters.")
        return
    }
    scope.launch {
        try {
            val result = FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password).await()
            val cleanName = displayName.trim()
            if (cleanName.isNotBlank()) {
                runCatching {
                    val profileReq = com.google.firebase.auth.UserProfileChangeRequest.Builder()
                        .setDisplayName(cleanName)
                        .build()
                    result.user?.updateProfile(profileReq)?.await()
                }
            }
            onAuthSuccess()
        } catch (e: Exception) {
            authLogE("Email account creation failed", e)
            onAuthError(mapEmailOrGuestAuthError(e))
        }
    }
}

fun sendPasswordReset(
    emailRaw: String,
    onSuccess: (String) -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    val email = emailRaw.trim()
    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
        onError("Enter a valid email address to receive a reset link.")
        return
    }
    scope.launch {
        try {
            FirebaseAuth.getInstance().sendPasswordResetEmail(email).await()
            onSuccess("Password reset email sent to $email.")
        } catch (e: Exception) {
            authLogE("Password reset failed", e)
            onError(mapEmailOrGuestAuthError(e))
        }
    }
}

fun signInAsGuest(
    context: Context,
    onAuthSuccess: () -> Unit,
    onLocalGuestFallback: (notice: String) -> Unit,
    scope: CoroutineScope
) {
    // Enter clean offline guest mode directly (Anonymous Auth is not provisioned on this backend).
    GuestSessionStore.setLocalGuest(context, true)
    onLocalGuestFallback("Continuing in offline guest mode. Link Google anytime in Settings.")
}

fun linkGuestWithGoogle(
    context: Context,
    credentialManager: CredentialManager,
    onSuccess: () -> Unit,
    onCollision: (message: String, signInExistingAccount: () -> Unit) -> Unit,
    onError: (String) -> Unit,
    onCancelled: () -> Unit,
    scope: CoroutineScope
) {
    val currentUser = Firebase.auth.currentUser
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onError("Google Sign-In configuration missing.")
        return
    }
    val activity = context.findActivity()
    if (clientId.isBlank() || activity == null) {
        onError("Unable to launch Google account linking from this screen.")
        return
    }
    val launchScope = (activity as? LifecycleOwner)?.lifecycleScope ?: scope
    val activeCredentialManager = CredentialManager.create(activity)

    launchScope.launch {
        val startedAtMs = System.currentTimeMillis()
        try {
            val cred = fetchInteractiveGoogleCredential(
                activity = activity,
                credentialManager = activeCredentialManager,
                clientId = clientId
            )
            val token = extractGoogleIdToken(cred)
            val firebaseCredential = GoogleAuthProvider.getCredential(token, null)
            if (currentUser == null) {
                exchangeGoogleIdTokenWithFirebase(activity.applicationContext, token)
                withContext(Dispatchers.Main.immediate) { onSuccess() }
                return@launch
            }
            try {
                withContext(NonCancellable) {
                    val existingUid = currentUser.uid
                    currentUser.linkWithCredential(firebaseCredential).await()
                    GuestSessionStore.setLastActiveUid(activity.applicationContext, existingUid)
                    GuestSessionStore.setLocalGuest(activity.applicationContext, false)
                }
                withContext(Dispatchers.Main.immediate) { onSuccess() }
            } catch (collision: com.google.firebase.auth.FirebaseAuthUserCollisionException) {
                authLogW("Google account already exists during guest link", collision)
                withContext(Dispatchers.Main.immediate) {
                    onCollision(
                        "This Google account is already registered with Veerya Charya. Sign into that existing account instead?"
                    ) {
                        launchScope.launch {
                            try {
                                exchangeGoogleIdTokenWithFirebase(activity.applicationContext, token)
                                withContext(Dispatchers.Main.immediate) { onSuccess() }
                            } catch (e: Exception) {
                                withContext(Dispatchers.Main.immediate) {
                                    onError(mapGoogleSignInError(e))
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: GetCredentialCancellationException) {
            val rawDetail = (e.errorMessage?.toString() ?: e.message).orEmpty().trim()
            Log.w(AUTH_TAG, "Guest Google link cancelled or dismissed: $rawDetail", e)
            val elapsedMs = System.currentTimeMillis() - startedAtMs
            val diagnostic = formatCancellationDiagnostic(activity, rawDetail, elapsedMs)
            withContext(Dispatchers.Main.immediate) {
                if (diagnostic != null) onError(diagnostic) else onCancelled()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Guest Google linking failed", e)
            withContext(Dispatchers.Main.immediate) { onError(mapGoogleSignInError(e)) }
        }
    }
}

fun linkGuestWithEmailPassword(
    emailRaw: String,
    password: String,
    onSuccess: () -> Unit,
    onCollision: (message: String, signInExistingAccount: () -> Unit) -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    val currentUser = FirebaseAuth.getInstance().currentUser
    val email = emailRaw.trim()
    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
        onError("Enter a valid email address.")
        return
    }
    if (password.length < 6) {
        onError("Password must be at least 6 characters.")
        return
    }
    scope.launch {
        val credential = com.google.firebase.auth.EmailAuthProvider.getCredential(email, password)
        try {
            if (currentUser == null) {
                FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password).await()
            } else {
                currentUser.linkWithCredential(credential).await()
            }
            onSuccess()
        } catch (collision: com.google.firebase.auth.FirebaseAuthUserCollisionException) {
            authLogW("Email account already exists during guest link", collision)
            onCollision(
                "An account for $email already exists. Sign into your existing account instead?"
            ) {
                scope.launch {
                    try {
                        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password).await()
                        onSuccess()
                    } catch (e: Exception) {
                        onError(mapEmailOrGuestAuthError(e))
                    }
                }
            }
        } catch (e: Exception) {
            authLogE("Guest Email linking failed", e)
            onError(mapEmailOrGuestAuthError(e))
        }
    }
}

fun linkGuestWithPhoneOtp(
    verificationId: String,
    otpCode: String,
    onSuccess: () -> Unit,
    onCollision: (message: String, signInExistingAccount: () -> Unit) -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    val currentUser = FirebaseAuth.getInstance().currentUser
    val cleanCode = otpCode.filter { it.isDigit() }
    if (cleanCode.length != 6) {
        onError("Enter the 6-digit verification code sent via SMS.")
        return
    }
    scope.launch {
        val credential = com.google.firebase.auth.PhoneAuthProvider.getCredential(verificationId, cleanCode)
        try {
            if (currentUser == null) {
                FirebaseAuth.getInstance().signInWithCredential(credential).await()
            } else {
                currentUser.linkWithCredential(credential).await()
            }
            onSuccess()
        } catch (collision: com.google.firebase.auth.FirebaseAuthUserCollisionException) {
            authLogW("Phone account already exists during guest link", collision)
            onCollision(
                "This phone number is already linked to an existing Veerya account. Sign into that account instead?"
            ) {
                scope.launch {
                    try {
                        FirebaseAuth.getInstance().signInWithCredential(credential).await()
                        onSuccess()
                    } catch (e: Exception) {
                        onError(mapPhoneAuthError(e))
                    }
                }
            }
        } catch (e: Exception) {
            authLogE("Guest Phone linking failed", e)
            onError(mapPhoneAuthError(e))
        }
    }
}


