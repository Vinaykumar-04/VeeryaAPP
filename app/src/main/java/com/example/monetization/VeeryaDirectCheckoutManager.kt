package com.example.monetization

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import java.util.Locale
import java.util.UUID

sealed interface DirectUpiLaunchPrep {
    data class Ready(val chooserIntent: Intent, val transactionRef: String) : DirectUpiLaunchPrep
    data object NotConfigured : DirectUpiLaunchPrep
    data object NoUpiAppInstalled : DirectUpiLaunchPrep
}

sealed interface DirectRazorpayLaunchResult {
    data object Launched : DirectRazorpayLaunchResult
    data object NotConfigured : DirectRazorpayLaunchResult
    data class Error(val message: String) : DirectRazorpayLaunchResult
}

sealed interface UpiPaymentOutcome {
    data class Success(val plan: VeeryaProPlanId, val transactionRef: String) : UpiPaymentOutcome
    data object Pending : UpiPaymentOutcome
    data object Canceled : UpiPaymentOutcome
    data class Failed(val message: String) : UpiPaymentOutcome
}

object VeeryaDirectCheckoutManager {

    private val UPI_VPA_REGEX = Regex("^[a-zA-Z0-9._-]{2,256}@[a-zA-Z]{2,64}$")
    val RAZORPAY_PAYMENT_ID_REGEX = Regex("^pay_[A-Za-z0-9]{10,}$")
    private val ALLOWED_RAZORPAY_HOSTS = setOf(
        "rzp.io",
        "pages.razorpay.com",
        "razorpay.me",
        "razorpay.com"
    )

    val isEnabled: Boolean
        get() = BuildConfig.DIRECT_CHECKOUT_ENABLED

    val isUpiConfigured: Boolean
        get() = isEnabled && isValidUpiId(BuildConfig.DIRECT_UPI_ID)

    fun isRazorpayConfiguredFor(plan: VeeryaProPlanId): Boolean {
        return isEnabled && validatedRazorpayUriFor(plan) != null
    }

    fun isAnyDirectMethodConfiguredFor(plan: VeeryaProPlanId): Boolean {
        return isUpiConfigured || isRazorpayConfiguredFor(plan)
    }

    fun isValidUpiId(raw: String?): Boolean {
        val clean = raw?.trim().orEmpty()
        return clean.isNotEmpty() && UPI_VPA_REGEX.matches(clean)
    }

    fun isValidRazorpayPaymentId(raw: String?): Boolean {
        val clean = raw?.trim().orEmpty()
        return RAZORPAY_PAYMENT_ID_REGEX.matches(clean)
    }

    fun inrAmountFor(plan: VeeryaProPlanId): String = when (plan) {
        VeeryaProPlanId.MONTHLY -> "79.00"
        VeeryaProPlanId.ANNUAL -> "499.00"
        VeeryaProPlanId.LIFETIME -> "1199.00"
    }

    fun validatedRazorpayUri(rawUrl: String?): Uri? {
        val raw = rawUrl?.trim().orEmpty()
        if (raw.isEmpty() || raw.any { it.isWhitespace() || it.isISOControl() }) return null
        val parsed = runCatching { Uri.parse(raw) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase(Locale.US) ?: return null
        val host = parsed.host?.lowercase(Locale.US) ?: return null
        if (scheme != "https") return null
        val hostAllowed = host in ALLOWED_RAZORPAY_HOSTS || host.endsWith(".razorpay.com")
        return if (hostAllowed) parsed else null
    }

    fun isAllowedRazorpayUrl(rawUrl: String?): Boolean = validatedRazorpayUri(rawUrl) != null

    fun validatedRazorpayUriFor(plan: VeeryaProPlanId): Uri? {
        val raw = when (plan) {
            VeeryaProPlanId.MONTHLY -> BuildConfig.RAZORPAY_MONTHLY_URL
            VeeryaProPlanId.ANNUAL -> BuildConfig.RAZORPAY_ANNUAL_URL
            VeeryaProPlanId.LIFETIME -> BuildConfig.RAZORPAY_LIFETIME_URL
        }
        return validatedRazorpayUri(raw)
    }

    fun prepareUpiPaymentIntent(
        context: Context,
        plan: VeeryaProPlanId
    ): DirectUpiLaunchPrep {
        if (!isUpiConfigured) return DirectUpiLaunchPrep.NotConfigured
        val vpa = BuildConfig.DIRECT_UPI_ID.trim()
        val merchantName = BuildConfig.DIRECT_MERCHANT_NAME.trim().ifBlank { "Veerya Charya" }.take(50)
        val txnRef = "VC" + UUID.randomUUID().toString().replace("-", "").take(14).uppercase(Locale.US)

        val uri = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", vpa)
            .appendQueryParameter("pn", merchantName)
            .appendQueryParameter("tr", txnRef)
            .appendQueryParameter("tn", "Veerya Pro ${plan.title}")
            .appendQueryParameter("am", inrAmountFor(plan))
            .appendQueryParameter("cu", "INR")
            .build()

        val upiIntent = Intent(Intent.ACTION_VIEW, uri)
        val resolved = upiIntent.resolveActivity(context.packageManager)
            ?: return DirectUpiLaunchPrep.NoUpiAppInstalled

        val chooser = Intent.createChooser(upiIntent, "Pay ₹${inrAmountFor(plan).substringBefore('.')} with UPI")
        return DirectUpiLaunchPrep.Ready(chooserIntent = chooser, transactionRef = txnRef)
    }

    fun parseUpiActivityResult(
        resultCode: Int,
        data: Intent?,
        expectedPlan: VeeryaProPlanId,
        fallbackTxnRef: String
    ): UpiPaymentOutcome {
        val rawResponse = data?.getStringExtra("response").orEmpty()
        if (rawResponse.isBlank()) {
            return if (resultCode == Activity.RESULT_CANCELED) {
                UpiPaymentOutcome.Canceled
            } else {
                UpiPaymentOutcome.Failed("No confirmation received from the UPI app.")
            }
        }

        val pairs = rawResponse.split("&").mapNotNull { entry ->
            val idx = entry.indexOf('=')
            if (idx <= 0) null
            else entry.substring(0, idx).trim().lowercase(Locale.US) to
                Uri.decode(entry.substring(idx + 1).trim())
        }.toMap()

        val status = pairs["status"].orEmpty().lowercase(Locale.US)
        val txnId = pairs["txnid"].orEmpty().ifBlank { pairs["approvalrefno"].orEmpty() }
        val responseRef = pairs["txnref"].orEmpty().ifBlank { fallbackTxnRef }

        return when {
            resultCode == Activity.RESULT_OK && status == "success" && txnId.isNotBlank() -> {
                val safeRef = (txnId.ifBlank { responseRef }).take(40)
                UpiPaymentOutcome.Success(plan = expectedPlan, transactionRef = safeRef)
            }
            status == "submitted" || status == "pending" -> {
                UpiPaymentOutcome.Pending
            }
            status == "failure" || status == "failed" -> {
                UpiPaymentOutcome.Failed("UPI payment did not complete. Please try again.")
            }
            resultCode == Activity.RESULT_CANCELED -> {
                UpiPaymentOutcome.Canceled
            }
            else -> {
                UpiPaymentOutcome.Failed("Payment was not confirmed by your UPI app.")
            }
        }
    }

    fun launchRazorpayCheckout(
        activity: Activity,
        plan: VeeryaProPlanId,
        userId: String,
        userEmail: String?
    ): DirectRazorpayLaunchResult {
        val baseUri = validatedRazorpayUriFor(plan) ?: return DirectRazorpayLaunchResult.NotConfigured
        val safeUid = userId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(128)
        if (safeUid.isBlank()) {
            return DirectRazorpayLaunchResult.Error("Please sign in to your account before starting checkout.")
        }

        val builder = baseUri.buildUpon()
            .appendQueryParameter("notes[firebase_uid]", safeUid)
            .appendQueryParameter("notes[plan]", plan.tierKey)

        val cleanEmail = userEmail?.trim().orEmpty()
        if (cleanEmail.contains("@") && cleanEmail.length <= 160) {
            builder.appendQueryParameter("email", cleanEmail)
        }
        val finalUri = builder.build()

        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, finalUri)
            activity.startActivity(intent)
            DirectRazorpayLaunchResult.Launched
        }.getOrElse {
            DirectRazorpayLaunchResult.Error("No browser found to open Razorpay checkout.")
        }
    }

    fun launchRazorpayTrialCheckout(
        activity: Activity,
        rawUrl: String,
        userId: String?,
        userEmail: String?
    ): DirectRazorpayLaunchResult {
        val baseUri = validatedRazorpayUri(rawUrl) ?: return DirectRazorpayLaunchResult.NotConfigured
        val builder = baseUri.buildUpon()

        val safeUid = userId?.filter { it.isLetterOrDigit() || it == '_' || it == '-' }?.take(128).orEmpty()
        if (safeUid.isNotBlank()) {
            builder.appendQueryParameter("user_id", safeUid)
        }
        val cleanEmail = userEmail?.trim().orEmpty()
        if (cleanEmail.contains("@") && cleanEmail.length <= 160) {
            builder.appendQueryParameter("email", cleanEmail)
        }
        val finalUri = builder.build()

        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, finalUri)
            activity.startActivity(intent)
            DirectRazorpayLaunchResult.Launched
        }.getOrElse {
            DirectRazorpayLaunchResult.Error("No browser found to open the Razorpay ₹10 trial page.")
        }
    }
}
