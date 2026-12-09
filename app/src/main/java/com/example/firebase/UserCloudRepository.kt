package com.example.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.DateUtils
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

sealed interface TrialActivationOutcome {
    data class Activated(val expiresAtMs: Long) : TrialActivationOutcome
    data object AlreadyUsed : TrialActivationOutcome
    data object AlreadyPro : TrialActivationOutcome
    data class Failed(val message: String) : TrialActivationOutcome
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val primaryGoal: String = "Discipline",
    val dailyStepTarget: Long = 10000L,
    val tutorialCompleted: Boolean = false,
    val theme: String = "dark",
    val proActive: Boolean = false,
    val trialUsed: Boolean = false,
    val proPlan: String = "free",
    val proTier: String = "free",
    val proProductId: String = "",
    val trialPaymentId: String = "",
    val proActivatedAt: Timestamp? = null,
    val proExpiresAt: Timestamp? = null,
    val aacharyaWaitlist: Boolean = false,
    val aacharyaWaitlistAt: Timestamp? = null,
    @get:PropertyName("isAnonymous") @PropertyName("isAnonymous") val isAnonymous: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveProPlan: String
        get() = proPlan.ifBlank { proTier }.ifBlank { "free" }

    fun isEntitlementActiveNow(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!proActive) return false
        if (
            effectiveProPlan == "lifetime" ||
            proTier == "lifetime" ||
            effectiveProPlan == "founder_lifetime" ||
            proTier == "founder_lifetime"
        ) {
            return true
        }
        val expiresAt = proExpiresAt ?: return effectiveProPlan != "trial_7d"
        return expiresAt.toDate().time > nowMs
    }

    fun isTrialActiveNow(nowMs: Long = System.currentTimeMillis()): Boolean {
        return isEntitlementActiveNow(nowMs) && effectiveProPlan == "trial_7d"
    }

    fun trialDaysRemaining(nowMs: Long = System.currentTimeMillis()): Int {
        if (!isTrialActiveNow(nowMs)) return 0
        val expiresMs = proExpiresAt?.toDate()?.time ?: return 0
        val remainingMs = (expiresMs - nowMs).coerceAtLeast(0L)
        if (remainingMs == 0L) return 0
        return kotlin.math.ceil(remainingMs.toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).toInt().coerceIn(1, 7)
    }
}

@Keep
@IgnoreExtraProperties
data class DailyStepRecord(
    @DocumentId val id: String = "",
    val date: String = "",
    val steps: Long = 0L,
    val target: Long = 10000L,
    val source: String = "manual",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object ProfileConstraints {
    val ALLOWED_GOALS = listOf("Discipline", "Cut", "Bulk", "Fat Loss", "Maintenance")
    val ALLOWED_THEMES = listOf("dark", "light")
    val ALLOWED_STEP_SOURCES = listOf("sensor", "manual")
    val ALLOWED_PRO_TIERS = listOf("free", "trial_7d", "monthly", "annual", "lifetime", "founder_lifetime")
    const val MIN_STEP_TARGET = 1000
    const val MAX_STEP_TARGET = 100000
    const val MAX_DAILY_STEPS = 300000
    const val MAX_DISPLAY_NAME_LEN = 80
    const val MAX_EMAIL_LEN = 200
    const val MAX_PRODUCT_ID_LEN = 80
    val RAZORPAY_PAYMENT_ID_REGEX = Regex("^pay_[A-Za-z0-9]{10,}$")

    fun isValidRazorpayPaymentId(raw: String?): Boolean {
        val clean = raw?.trim().orEmpty()
        return RAZORPAY_PAYMENT_ID_REGEX.matches(clean)
    }

    fun sanitizeDisplayName(raw: String?): String {
        val cleaned = raw?.trim().orEmpty().take(MAX_DISPLAY_NAME_LEN)
        return cleaned.ifBlank { "Veerya Member" }
    }

    fun sanitizeGoal(raw: String?): String {
        return if (raw in ALLOWED_GOALS) raw!! else "Discipline"
    }

    fun sanitizeTheme(raw: String?): String {
        return if (raw in ALLOWED_THEMES) raw!! else "dark"
    }

    fun sanitizeStepTarget(target: Int): Long {
        return target.coerceIn(MIN_STEP_TARGET, MAX_STEP_TARGET).toLong()
    }

    fun sanitizeSteps(steps: Int): Long {
        return steps.coerceIn(0, MAX_DAILY_STEPS).toLong()
    }

    fun sanitizeSource(raw: String): String {
        return if (raw in ALLOWED_STEP_SOURCES) raw else "manual"
    }

    fun sanitizeProTier(raw: String?): String {
        return if (raw in ALLOWED_PRO_TIERS) raw!! else "free"
    }

    fun sanitizeProProductId(raw: String?): String {
        return raw?.trim().orEmpty().take(MAX_PRODUCT_ID_LEN)
    }
}

class UserCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            close()
            return@callbackFlow
        }
        val path = "users/$userId"
        val registration = db.collection("users").document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(error, OperationType.GET, path)
                    }
                    close(error)
                    return@addSnapshotListener
                }
                val profile = if (snapshot != null && snapshot.exists()) {
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
                trySend(profile)
            }
        awaitClose { registration.remove() }
    }

    fun observeTodaySteps(userId: String, dateKey: String): Flow<DailyStepRecord?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user daily steps observation." }
        require(DateUtils.isValidDateKey(dateKey)) { "Invalid date key: $dateKey" }
        val path = "users/$userId/daily_steps/$dateKey"
        emitAll(
            db.collection("users").document(userId)
                .collection("daily_steps").document(dateKey)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            DailyStepRecord::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(
        userId: String,
        displayName: String?,
        email: String?,
        primaryGoal: String,
        dailyStepTarget: Int,
        theme: String,
        applyPendingSetup: Boolean,
        isAnonymous: Boolean = auth.currentUser?.isAnonymous == true
    ): Result<UserProfile> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user profile write." }
            val docRef = db.collection("users").document(userId)
            val snapshot = docRef.get().await()
            val safeName = ProfileConstraints.sanitizeDisplayName(
                displayName?.takeIf { it.isNotBlank() } ?: if (isAnonymous) "Guest Warrior" else null
            )
            val safeEmail = email?.trim()?.take(ProfileConstraints.MAX_EMAIL_LEN)?.takeIf { it.isNotBlank() }
            val safeGoal = ProfileConstraints.sanitizeGoal(primaryGoal)
            val safeTarget = ProfileConstraints.sanitizeStepTarget(dailyStepTarget)
            val safeTheme = ProfileConstraints.sanitizeTheme(theme)

            if (snapshot.exists()) {
                val existingProfile = snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (applyPendingSetup) {
                    val updates = buildMap<String, Any> {
                        put("displayName", safeName)
                        if (safeEmail != null) put("email", safeEmail)
                        put("primaryGoal", safeGoal)
                        put("dailyStepTarget", safeTarget)
                        put("isAnonymous", isAnonymous)
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    docRef.update(updates).await()
                    val refreshed = existingProfile?.copy(
                        displayName = safeName,
                        email = safeEmail ?: existingProfile.email,
                        primaryGoal = safeGoal,
                        dailyStepTarget = safeTarget,
                        isAnonymous = isAnonymous
                    ) ?: UserProfile(
                        id = userId,
                        uid = userId,
                        displayName = safeName,
                        email = safeEmail.orEmpty(),
                        primaryGoal = safeGoal,
                        dailyStepTarget = safeTarget,
                        tutorialCompleted = false,
                        theme = safeTheme,
                        isAnonymous = isAnonymous
                    )
                    Result.success(refreshed)
                } else {
                    Result.success(
                        existingProfile ?: UserProfile(
                            id = userId,
                            uid = userId,
                            displayName = safeName,
                            email = safeEmail.orEmpty(),
                            primaryGoal = safeGoal,
                            dailyStepTarget = safeTarget,
                            tutorialCompleted = false,
                            theme = safeTheme,
                            isAnonymous = isAnonymous
                        )
                    )
                }
            } else {
                val createPayload = buildMap<String, Any> {
                    put("uid", userId)
                    put("displayName", safeName)
                    if (safeEmail != null) put("email", safeEmail)
                    put("primaryGoal", safeGoal)
                    put("dailyStepTarget", safeTarget)
                    put("tutorialCompleted", false)
                    put("theme", safeTheme)
                    put("isAnonymous", isAnonymous)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
                Result.success(
                    UserProfile(
                        id = userId,
                        uid = userId,
                        displayName = safeName,
                        email = safeEmail.orEmpty(),
                        primaryGoal = safeGoal,
                        dailyStepTarget = safeTarget,
                        tutorialCompleted = false,
                        theme = safeTheme,
                        isAnonymous = isAnonymous
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(
        userId: String,
        displayName: String? = null,
        primaryGoal: String? = null,
        dailyStepTarget: Int? = null,
        tutorialCompleted: Boolean? = null,
        theme: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user profile update." }
            val updates = buildMap<String, Any> {
                if (displayName != null) put("displayName", ProfileConstraints.sanitizeDisplayName(displayName))
                if (primaryGoal != null) put("primaryGoal", ProfileConstraints.sanitizeGoal(primaryGoal))
                if (dailyStepTarget != null) put("dailyStepTarget", ProfileConstraints.sanitizeStepTarget(dailyStepTarget))
                if (tutorialCompleted != null) put("tutorialCompleted", tutorialCompleted)
                if (theme != null) put("theme", ProfileConstraints.sanitizeTheme(theme))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            if (updates.size <= 1) return Result.success(Unit)
            db.collection("users").document(userId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinAacharyaWaitlist(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user waitlist write." }
            val docRef = db.collection("users").document(userId)
            val updates = mapOf<String, Any>(
                "aacharyaWaitlist" to true,
                "aacharyaWaitlistAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomic Firestore transaction for activating the one-time ₹10 7-day Veerya Pro trial
     * after Razorpay Payment Page checkout. Enforced both inside the transaction and by
     * firestore.rules (`isValidOneTimeTrialActivation`).
     */
    suspend fun activateFreeTrialAtomic(
        userId: String,
        paymentId: String,
        displayName: String?,
        email: String?,
        primaryGoal: String,
        dailyStepTarget: Int,
        theme: String,
        isAnonymous: Boolean = auth.currentUser?.isAnonymous == true
    ): TrialActivationOutcome {
        val cleanPaymentId = paymentId.trim()
        if (!ProfileConstraints.isValidRazorpayPaymentId(cleanPaymentId)) {
            return TrialActivationOutcome.Failed("Enter a valid Razorpay Payment ID (e.g. pay_...)")
        }
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user trial write." }

            // Ensure base /users/{uid} document exists so the atomic trial update passes strict rules
            val initResult = ensureProfileInitialized(
                userId = userId,
                displayName = displayName,
                email = email,
                primaryGoal = primaryGoal,
                dailyStepTarget = dailyStepTarget,
                theme = theme,
                applyPendingSetup = false,
                isAnonymous = isAnonymous
            )
            if (initResult.isFailure) {
                val err = initResult.exceptionOrNull()
                return TrialActivationOutcome.Failed(
                    err?.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Couldn't initialize your profile before starting the trial."
                )
            }

            val docRef = db.collection("users").document(userId)
            val expiresAtMs = System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L
            val expiresTimestamp = Timestamp(Date(expiresAtMs))

            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val existingTrialUsed = snap.getBoolean("trialUsed") == true
                if (existingTrialUsed) {
                    return@runTransaction TrialActivationOutcome.AlreadyUsed
                }
                val existingProActive = snap.getBoolean("proActive") == true
                if (existingProActive) {
                    return@runTransaction TrialActivationOutcome.AlreadyPro
                }

                tx.update(
                    docRef,
                    mapOf<String, Any>(
                        "proActive" to true,
                        "trialUsed" to true,
                        "proPlan" to "trial_7d",
                        "proTier" to "trial_7d",
                        "proProductId" to "trial_7d",
                        "trialPaymentId" to cleanPaymentId,
                        "proActivatedAt" to FieldValue.serverTimestamp(),
                        "proExpiresAt" to expiresTimestamp,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                TrialActivationOutcome.Activated(expiresAtMs)
            }.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            TrialActivationOutcome.Failed(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Couldn't activate your 7-day trial right now. Please check your connection and try again."
            )
        }
    }

    suspend fun upsertDailySteps(
        userId: String,
        dateKey: String,
        steps: Int,
        target: Int,
        source: String
    ): Result<Unit> {
        val path = "users/$userId/daily_steps/$dateKey"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user step write." }
            require(DateUtils.isValidDateKey(dateKey)) { "Invalid date key: $dateKey" }
            val safeSteps = ProfileConstraints.sanitizeSteps(steps)
            val safeTarget = ProfileConstraints.sanitizeStepTarget(target)
            val safeSource = ProfileConstraints.sanitizeSource(source)

            val docRef = db.collection("users").document(userId)
                .collection("daily_steps").document(dateKey)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "steps" to safeSteps,
                        "target" to safeTarget,
                        "source" to safeSource,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "date" to dateKey,
                        "steps" to safeSteps,
                        "target" to safeTarget,
                        "source" to safeSource,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
