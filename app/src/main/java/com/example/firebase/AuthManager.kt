package com.example.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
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
import com.example.BuildConfig
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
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
    const val LOCAL_GUEST_UID = "local_guest_device"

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

private fun mapGoogleSignInError(e: Throwable): String {
    return when (e) {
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

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (FirebaseAuth.getInstance().currentUser != null) {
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
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                withContext(NonCancellable) {
                    FirebaseAuth.getInstance().signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                }
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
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

    // Primary Google Sign-In option (filterByAuthorizedAccounts = false ensures brand-new & returning accounts work cleanly)
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = try {
                credentialManager.getCredential(activity, primaryRequest).credential
            } catch (primaryErr: GetCredentialCancellationException) {
                throw primaryErr
            } catch (primaryErr: CancellationException) {
                throw primaryErr
            } catch (primaryErr: GetCredentialException) {
                // Fallback to GetGoogleIdOption with setFilterByAuthorizedAccounts(false) & no nonce
                authLogW("Primary Google Sign-In sheet failed (${primaryErr.javaClass.simpleName}: ${primaryErr.type}), trying GetGoogleIdOption fallback")
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                credentialManager.getCredential(activity, fallbackRequest).credential
            }

            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                if (idToken.isBlank()) {
                    onAuthError("Google returned an empty sign-in token. Please try again.")
                    return@launch
                }
                val authResult = withContext(NonCancellable) {
                    FirebaseAuth.getInstance().signInWithCredential(
                        GoogleAuthProvider.getCredential(idToken, null)
                    ).await()
                }
                if (authResult.user != null || FirebaseAuth.getInstance().currentUser != null) {
                    onAuthSuccess()
                } else {
                    onAuthError("Sign-in did not establish a session. Please try again.")
                }
            } else {
                onAuthError("Unexpected credential type (${cred.type}) returned by Google Sign-In.")
            }
        } catch (e: GetCredentialCancellationException) {
            authLogW("Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            // Re-throw so LeftCompositionCancellationException on LoginScreen unmount never reports as an error
            throw e
        } catch (e: Exception) {
            authLogE("Google Sign-In failed", e)
            onAuthError(mapGoogleSignInError(e))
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
                FirebaseAuth.getInstance().signOut()
                onSignOutComplete()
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
            "Phone sign-in isn't enabled in Firebase yet. Enable Phone under Firebase Console → Authentication → Sign-in method, or continue with Google."
        "INVALID_PHONE_NUMBER" in upper ->
            "Invalid phone number format. Include your country code, e.g. +1 or +91."
        "INVALID_VERIFICATION_CODE" in upper ->
            "Incorrect 6-digit OTP code. Check the SMS and try again."
        "SESSION_EXPIRED" in upper ->
            "Verification code expired. Tap Resend Code to get a new SMS."
        "TOO_MANY_REQUESTS" in upper ->
            "Too many SMS attempts. Please wait a moment or sign in with Google."
        raw.isNotBlank() -> raw
        else -> "Phone authentication failed. Please try again."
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
    val currentUser = FirebaseAuth.getInstance().currentUser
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
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val firebaseCredential = GoogleAuthProvider.getCredential(token, null)
                if (currentUser == null) {
                    FirebaseAuth.getInstance().signInWithCredential(firebaseCredential).await()
                    GuestSessionStore.setLocalGuest(context, false)
                    onSuccess()
                    return@launch
                }
                try {
                    currentUser.linkWithCredential(firebaseCredential).await()
                    GuestSessionStore.setLocalGuest(context, false)
                    onSuccess()
                } catch (collision: com.google.firebase.auth.FirebaseAuthUserCollisionException) {
                    authLogW("Google account already exists during guest link", collision)
                    onCollision(
                        "This Google account is already registered with Veerya Charya. Sign into that existing account instead?"
                    ) {
                        scope.launch {
                            try {
                                FirebaseAuth.getInstance().signInWithCredential(firebaseCredential).await()
                                GuestSessionStore.setLocalGuest(context, false)
                                onSuccess()
                            } catch (e: Exception) {
                                onError(e.localizedMessage ?: "Couldn't sign into existing Google account.")
                            }
                        }
                    }
                }
            } else {
                onError("Unexpected credential type returned by Google Sign-In.")
            }
        } catch (e: GetCredentialCancellationException) {
            onCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            authLogE("Guest Google linking failed", e)
            onError(mapGoogleSignInError(e))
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


