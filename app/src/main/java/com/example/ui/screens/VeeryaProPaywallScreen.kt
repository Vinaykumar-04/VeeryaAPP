package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.monetization.BillingCatalogState
import com.example.monetization.DirectRazorpayLaunchResult
import com.example.monetization.DirectUpiLaunchPrep
import com.example.monetization.PlanOfferDisplay
import com.example.monetization.PurchaseLaunchResult
import com.example.monetization.UpiPaymentOutcome
import com.example.monetization.VeeryaDirectCheckoutManager
import com.example.monetization.VeeryaProPlanId
import com.example.ui.components.GlossyGlassOpticalOverlay
import com.example.ui.components.GuestAccountLinkSheet
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonAccentBright

private enum class CheckoutChannel {
    DIRECT_UPI_RAZORPAY,
    GOOGLE_PLAY
}

private data class ProBenefitItem(
    val title: String,
    val detail: String,
    val icon: ImageVector,
    val tint: Color
)

private val proBenefits = listOf(
    ProBenefitItem(
        title = "Unlimited Session Builder & Fuel Macros",
        detail = "Generate tailored workouts and instant meal macros with zero daily limit.",
        icon = Icons.Filled.AutoAwesome,
        tint = CrimsonAccent
    ),
    ProBenefitItem(
        title = "Calisthenics, Hypertrophy & Strength Splits",
        detail = "Full 10-question split engine, 3-mode discipline switching & smart swaps.",
        icon = Icons.Filled.FitnessCenter,
        tint = Color(0xFF06B6D4)
    ),
    ProBenefitItem(
        title = "Readiness, Watch Sleep Sync & Heat Map",
        detail = "Daily Readiness Score, Health Connect wearable sleep import & weekly muscle volume map.",
        icon = Icons.Filled.Watch,
        tint = Color(0xFF818CF8)
    ),
    ProBenefitItem(
        title = "PR Trophy Wall & Full Insights",
        detail = "Automatic Personal Records showcase, e1RM tracking & deep 7-day trend curves.",
        icon = Icons.Filled.EmojiEvents,
        tint = Color(0xFFF59E0B)
    ),
    ProBenefitItem(
        title = "Custom Themes, Glass & Home Widgets",
        detail = "Unlock Amber, Cyan, Emerald & Platinum accents, Crystal glass & pinned widgets.",
        icon = Icons.Filled.Palette,
        tint = Color(0xFF10B981)
    )
)

@Composable
fun VeeryaProPaywallScreen(
    billingCatalog: BillingCatalogState,
    featureHighlight: String?,
    proActive: Boolean = false,
    trialUsed: Boolean = false,
    isTrialActive: Boolean = false,
    trialDaysRemaining: Int = 0,
    isActivatingTrial: Boolean = false,
    trialErrorMessage: String? = null,
    awaitingTrialPaymentVerification: Boolean = false,
    isGuestUser: Boolean = false,
    onDismissTrialError: () -> Unit = {},
    onStartRazorpayTrialCheckout: (Activity) -> Unit = {},
    onActivateFreeTrial: (String) -> Unit = {},
    onLaunchPurchase: (Activity, VeeryaProPlanId) -> PurchaseLaunchResult,
    onDirectUpiSuccess: (VeeryaProPlanId, String) -> Unit,
    onLaunchRazorpay: (Activity, VeeryaProPlanId) -> DirectRazorpayLaunchResult,
    onRefreshCloudStatus: () -> Unit,
    onRestorePurchases: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val haptics = LocalVeeryaHaptics.current
    val canStartInstantTrial = !proActive && !trialUsed
    var showGuestLinkSheet by remember { mutableStateOf(false) }
    var guestLinkedInPaywall by remember { mutableStateOf(false) }
    val effectiveIsGuest = isGuestUser && !guestLinkedInPaywall

    val directEnabled = VeeryaDirectCheckoutManager.isEnabled
    val playBillingEnabled = BuildConfig.PLAY_BILLING_ENABLED
    var selectedPlan by remember { mutableStateOf(VeeryaProPlanId.ANNUAL) }
    var selectedChannel by remember(directEnabled, playBillingEnabled, billingCatalog.hasLivePlayProducts) {
        mutableStateOf(
            when {
                directEnabled && !playBillingEnabled -> CheckoutChannel.DIRECT_UPI_RAZORPAY
                !directEnabled && playBillingEnabled -> CheckoutChannel.GOOGLE_PLAY
                directEnabled && !billingCatalog.hasLivePlayProducts -> CheckoutChannel.DIRECT_UPI_RAZORPAY
                else -> CheckoutChannel.GOOGLE_PLAY
            }
        )
    }
    var showPreLaunchNotice by remember { mutableStateOf(false) }
    var awaitingRazorpayReturn by remember { mutableStateOf(false) }
    var manualTrialVerifyExpanded by remember { mutableStateOf(false) }
    var trialPaymentIdInput by remember { mutableStateOf("") }
    var pendingUpiRef by remember { mutableStateOf("") }
    var pendingUpiPlan by remember { mutableStateOf(VeeryaProPlanId.ANNUAL) }

    val upiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        when (
            val outcome = VeeryaDirectCheckoutManager.parseUpiActivityResult(
                resultCode = result.resultCode,
                data = result.data,
                expectedPlan = pendingUpiPlan,
                fallbackTxnRef = pendingUpiRef
            )
        ) {
            is UpiPaymentOutcome.Success -> {
                haptics.milestone()
                onDirectUpiSuccess(outcome.plan, outcome.transactionRef)
            }
            UpiPaymentOutcome.Pending -> {
                haptics.tap()
                onShowMessage("UPI payment is pending with your bank. Check again once confirmed.")
            }
            UpiPaymentOutcome.Canceled -> {
                haptics.tap()
                onShowMessage("UPI checkout canceled.")
            }
            is UpiPaymentOutcome.Failed -> {
                haptics.warning()
                onShowMessage(outcome.message)
            }
        }
    }

    BackHandler(onBack = onDismiss)

    val obsidianBg = Color(0xFF000000)
    val cardSurface = Color(0xFF0D0D11)
    val selectedOffer = billingCatalog.offers[selectedPlan]
        ?: BillingCatalogState.defaultOfferDisplays().getValue(selectedPlan)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(obsidianBg)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CrimsonAccent.copy(alpha = 0.28f),
                            CrimsonAccent.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.10f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.5f, size.height * 0.10f)
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header: Restore (left) & Close (right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        haptics.tap()
                        onRestorePurchases()
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.07f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("paywall_restore_button")
                ) {
                    Text(
                        text = "Restore",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }

                IconButton(
                    onClick = {
                        haptics.tap()
                        onDismiss()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .testTag("paywall_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Veerya Pro paywall",
                        tint = Color.White
                    )
                }
            }

            // Scrollable Hero + Benefits + Plan Picker
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Crimson Crest Badge
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(CrimsonAccent.copy(alpha = 0.18f))
                        .border(BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.65f)), RoundedCornerShape(999.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = CrimsonAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "VEERYA PRO",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = Color.White
                    )
                }

                // Editorial Serif Headline
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Unlock Your Full\nDiscipline Edge",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (!featureHighlight.isNullOrBlank()) {
                            "Unlock $featureHighlight — plus unlimited smart coaching, readiness analytics, and every Pro studio."
                        } else {
                            "Train smarter, track recovery from your watch, and build unstoppable consistency for less than ₹2 a day."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFB4B4BE),
                        textAlign = TextAlign.Center
                    )
                }

                // Benefit Cards Stack (Glossy Glass: 50% refraction, 20% depth, dispersion 19, 0% frost)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF181A26).copy(alpha = 0.30f),
                                    Color(0xFF06060A).copy(alpha = 0.20f)
                                )
                            )
                        )
                        .border(
                            BorderStroke(
                                1.15.dp,
                                Brush.linearGradient(
                                    colorStops = arrayOf(
                                        0.00f to Color.White.copy(alpha = 0.72f),
                                        0.24f to Color(0xFF38BDF8).copy(alpha = 0.42f),
                                        0.52f to Color.White.copy(alpha = 0.16f),
                                        0.80f to Color(0xFFFF4D6D).copy(alpha = 0.40f),
                                        1.00f to Color.White.copy(alpha = 0.44f)
                                    )
                                )
                            ),
                            RoundedCornerShape(24.dp)
                        )
                ) {
                    GlossyGlassOpticalOverlay(
                        cornerRadius = 24.dp,
                        accentHighlight = false,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        proBenefits.forEach { benefit ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(benefit.tint.copy(alpha = 0.16f))
                                        .border(BorderStroke(1.dp, benefit.tint.copy(alpha = 0.35f)), RoundedCornerShape(11.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = benefit.icon,
                                        contentDescription = null,
                                        tint = benefit.tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = benefit.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = benefit.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF9A9AA6)
                                    )
                                }
                            }
                        }
                    }
                }

                // Guest Account Protection Notice before paid checkout
                if (effectiveIsGuest) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black)
                            .border(
                                BorderStroke(1.dp, CrimsonAccentBright.copy(alpha = 0.72f)),
                                RoundedCornerShape(18.dp)
                            )
                            .padding(14.dp)
                            .testTag("paywall_guest_link_banner"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Link Account Before Checkout",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "You're currently in Guest mode. Link Google, Email, or Phone first so your ₹10 Pass or Veerya Pro license binds permanently to your account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD6D6E0)
                        )
                        TextButton(
                            onClick = {
                                haptics.select()
                                showGuestLinkSheet = true
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("paywall_guest_link_cta_button")
                        ) {
                            Text(
                                text = "Link Account Now →",
                                style = MaterialTheme.typography.labelLarge,
                                color = CrimsonAccentBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Contextual Offer / Trial Status Highlight Strip
                val isDirectMode = selectedChannel == CheckoutChannel.DIRECT_UPI_RAZORPAY
                if (canStartInstantTrial || isTrialActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        CrimsonAccent.copy(alpha = 0.22f),
                                        Color(0xFFF59E0B).copy(alpha = 0.14f)
                                    )
                                )
                            )
                            .border(
                                BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.55f)),
                                RoundedCornerShape(18.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("paywall_trial_offer_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(CrimsonAccent.copy(alpha = 0.24f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = CrimsonAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (isTrialActive) {
                                        val dayLabel = if (trialDaysRemaining == 1) "day" else "days"
                                        "Pro Trial • $trialDaysRemaining $dayLabel left"
                                    } else {
                                        "7-Day Pro Trial • ₹10"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = if (isTrialActive) {
                                        "Enjoying full Veerya Pro? Lock in Annual (₹499/yr) anytime with zero interruption."
                                    } else {
                                        "Full Pro access for 7 days • One-time ₹10 pass, no auto-debit."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD6D6E0)
                                )
                            }
                        }
                    }
                }

                // Inline Razorpay ₹10 Trial Payment ID Verification Card (strictly gated behind !proActive && !trialUsed)
                val showTrialVerificationCard = canStartInstantTrial &&
                    (awaitingTrialPaymentVerification || manualTrialVerifyExpanded)
                AnimatedVisibility(visible = showTrialVerificationCard) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF101918))
                            .border(
                                BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.62f)),
                                RoundedCornerShape(18.dp)
                            )
                            .padding(14.dp)
                            .testTag("paywall_trial_verification_card"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Verify & Activate 7-Day Pass",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "After completing the ₹10 Razorpay checkout, paste your Payment ID from the confirmation screen or SMS (e.g. pay_Q1a2B3c4D5e6F7).",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD4D4DC)
                        )
                        OutlinedTextField(
                            value = trialPaymentIdInput,
                            onValueChange = { updated ->
                                trialPaymentIdInput = updated
                                if (!trialErrorMessage.isNullOrBlank()) {
                                    onDismissTrialError()
                                }
                            },
                            singleLine = true,
                            label = {
                                Text(
                                    text = "Razorpay Payment ID",
                                    color = Color(0xFFA7B3B0)
                                )
                            },
                            placeholder = {
                                Text(
                                    text = "pay_...",
                                    color = Color(0xFF6B7774)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF10B981),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                                cursorColor = Color(0xFF10B981),
                                focusedContainerColor = Color.Black.copy(alpha = 0.35f),
                                unfocusedContainerColor = Color.Black.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("paywall_trial_payment_id_input")
                        )
                        Button(
                            onClick = {
                                haptics.success()
                                onActivateFreeTrial(trialPaymentIdInput.trim())
                            },
                            enabled = !isActivatingTrial,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF10B981),
                                contentColor = Color(0xFF04140E),
                                disabledContainerColor = Color(0xFF10B981).copy(alpha = 0.50f),
                                disabledContentColor = Color(0xFF04140E)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("paywall_verify_trial_pass_button")
                        ) {
                            if (isActivatingTrial) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF04140E)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = "Verifying & Activating…",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Text(
                                    text = "Verify & Activate 7-Day Pass",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Plan Cards (Annual, Monthly, Lifetime)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VeeryaProPlanId.entries.forEach { plan ->
                        val offer = billingCatalog.offers[plan]
                            ?: BillingCatalogState.defaultOfferDisplays().getValue(plan)
                        ProPlanCard(
                            offer = offer,
                            selected = selectedPlan == plan,
                            isDirectChannel = isDirectMode,
                            hideTrialBadges = trialUsed,
                            onSelect = {
                                haptics.select()
                                selectedPlan = plan
                                showPreLaunchNotice = false
                                awaitingRazorpayReturn = false
                            }
                        )
                    }
                }

                // Checkout Method Selector (Only visible when BOTH Direct and Play Billing are enabled)
                if (directEnabled && playBillingEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)), RoundedCornerShape(16.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CheckoutChannelPill(
                            label = "UPI / Razorpay",
                            icon = Icons.Filled.AccountBalanceWallet,
                            selected = selectedChannel == CheckoutChannel.DIRECT_UPI_RAZORPAY,
                            onClick = {
                                haptics.select()
                                selectedChannel = CheckoutChannel.DIRECT_UPI_RAZORPAY
                                showPreLaunchNotice = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("paywall_channel_direct")
                        )
                        CheckoutChannelPill(
                            label = "Google Play",
                            icon = Icons.Filled.Shop,
                            selected = selectedChannel == CheckoutChannel.GOOGLE_PLAY,
                            onClick = {
                                haptics.select()
                                selectedChannel = CheckoutChannel.GOOGLE_PLAY
                                showPreLaunchNotice = false
                                awaitingRazorpayReturn = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("paywall_channel_play")
                        )
                    }
                }

                // Post-Razorpay Checkout Sync Helper Card
                AnimatedVisibility(visible = awaitingRazorpayReturn) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF101918))
                            .border(BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.55f)), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Completed Razorpay Payment?",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pro unlocks automatically in real time as soon as Razorpay confirms your payment — no restart needed. Tap below if you'd like to force a sync.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD4D4DC)
                        )
                        Surface(
                            onClick = {
                                haptics.tap()
                                onRefreshCloudStatus()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF10B981).copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color(0xFF10B981)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .testTag("paywall_refresh_cloud_status_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = "Check Account Status",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Honest Pre-Launch Notice if UPI/Razorpay or Play SKUs aren't configured yet
                AnimatedVisibility(visible = showPreLaunchNotice) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF1C1317))
                            .border(BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.55f)), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (selectedChannel == CheckoutChannel.DIRECT_UPI_RAZORPAY) {
                                "Set Up ₹0-Upfront UPI / Razorpay"
                            } else {
                                "Play Console Pre-Launch Mode"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (selectedChannel == CheckoutChannel.DIRECT_UPI_RAZORPAY) {
                                "Direct UPI / Razorpay checkout links are not configured for this plan yet."
                            } else {
                                "Live Google Play checkout activates once SKUs (${VeeryaProPlanId.ANNUAL.sku}, ${VeeryaProPlanId.MONTHLY.sku}, ${VeeryaProPlanId.LIFETIME.sku}) are published in Play Console."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD4D4DC)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            // Sticky Bottom CTA Dock
            val launchSelectedPaidCheckout: () -> Unit = {
                if (selectedChannel == CheckoutChannel.DIRECT_UPI_RAZORPAY) {
                    when {
                        VeeryaDirectCheckoutManager.isRazorpayConfiguredFor(selectedPlan) && activity != null -> {
                            when (onLaunchRazorpay(activity, selectedPlan)) {
                                DirectRazorpayLaunchResult.Launched -> {
                                    awaitingRazorpayReturn = true
                                    showPreLaunchNotice = false
                                }
                                DirectRazorpayLaunchResult.NotConfigured -> showPreLaunchNotice = true
                                is DirectRazorpayLaunchResult.Error -> Unit
                            }
                        }
                        VeeryaDirectCheckoutManager.isUpiConfigured -> {
                            when (val prep = VeeryaDirectCheckoutManager.prepareUpiPaymentIntent(context, selectedPlan)) {
                                is DirectUpiLaunchPrep.Ready -> {
                                    pendingUpiPlan = selectedPlan
                                    pendingUpiRef = prep.transactionRef
                                    showPreLaunchNotice = false
                                    upiLauncher.launch(prep.chooserIntent)
                                }
                                DirectUpiLaunchPrep.NoUpiAppInstalled -> {
                                    onShowMessage("No UPI app (GPay, PhonePe, Paytm, BHIM) found on this device.")
                                }
                                DirectUpiLaunchPrep.NotConfigured -> showPreLaunchNotice = true
                            }
                        }
                        else -> {
                            showPreLaunchNotice = true
                        }
                    }
                } else {
                    if (activity != null) {
                        val result = onLaunchPurchase(activity, selectedPlan)
                        if (result is PurchaseLaunchResult.StoreNotConfigured) {
                            showPreLaunchNotice = true
                        }
                    } else {
                        showPreLaunchNotice = true
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, obsidianBg.copy(alpha = 0.96f), obsidianBg)
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val primaryCtaText = when {
                    canStartInstantTrial -> "Start 7-Day Trial • ₹10"
                    !proActive && trialUsed && selectedPlan == VeeryaProPlanId.ANNUAL ->
                        "Trial Ended • Unlock Veerya Pro (${selectedOffer.formattedPrice}/yr)"
                    !proActive && trialUsed ->
                        "Trial Ended • Unlock Veerya Pro (${selectedOffer.formattedPrice}${selectedOffer.periodSuffix})"
                    selectedPlan == VeeryaProPlanId.LIFETIME ->
                        "Unlock Lifetime • ${selectedOffer.formattedPrice}"
                    else ->
                        "Upgrade to Veerya Pro • ${selectedOffer.formattedPrice}${selectedOffer.periodSuffix}"
                }

                AnimatedVisibility(visible = !trialErrorMessage.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF2A0F16))
                            .border(BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.72f)), RoundedCornerShape(14.dp))
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                            .testTag("paywall_trial_error_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = Color(0xFFFF6B81),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = trialErrorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                haptics.tap()
                                onDismissTrialError()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("paywall_dismiss_trial_error_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss trial error",
                                tint = Color.White.copy(alpha = 0.82f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        if (effectiveIsGuest) {
                            haptics.warning()
                            showGuestLinkSheet = true
                            return@Button
                        }
                        haptics.success()
                        if (canStartInstantTrial) {
                            if (activity != null) {
                                onStartRazorpayTrialCheckout(activity)
                            } else {
                                onShowMessage("Unable to open Razorpay checkout from this screen.")
                            }
                        } else {
                            launchSelectedPaidCheckout()
                        }
                    },
                    enabled = !isActivatingTrial,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonAccent,
                        contentColor = Color.White,
                        disabledContainerColor = CrimsonAccent.copy(alpha = 0.55f),
                        disabledContentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("paywall_primary_cta_button")
                ) {
                    if (isActivatingTrial) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        Text(
                            text = "Activating 7-Day Trial…",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = if (effectiveIsGuest) "Link Account to Unlock Pro" else primaryCtaText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Text(
                    text = when {
                        effectiveIsGuest ->
                            "Link your account in seconds so purchases and Pro entitlements sync safely."
                        canStartInstantTrial ->
                            "Full Pro access for 7 days • One-time ₹10 pass, no auto-debit"
                        selectedChannel == CheckoutChannel.DIRECT_UPI_RAZORPAY ->
                            "Instant UPI / Razorpay activation synced in real time to your Veerya account."
                        selectedPlan.isSubscription ->
                            "Billed ${selectedOffer.formattedPrice}${selectedOffer.periodSuffix} via Google Play. Cancel anytime in Play Store Subscriptions."
                        else ->
                            "One-time payment of ${selectedOffer.formattedPrice}. Lifetime Pro access synced to your account."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9A9AA8),
                    textAlign = TextAlign.Center
                )

                if (canStartInstantTrial) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!awaitingTrialPaymentVerification && !manualTrialVerifyExpanded) {
                            TextButton(
                                onClick = {
                                    haptics.tap()
                                    if (effectiveIsGuest) {
                                        showGuestLinkSheet = true
                                    } else {
                                        manualTrialVerifyExpanded = true
                                    }
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("paywall_already_paid_trial_button")
                            ) {
                                Text(
                                    text = "Have a ₹10 Payment ID?",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF10B981),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                haptics.tap()
                                if (effectiveIsGuest) {
                                    showGuestLinkSheet = true
                                } else {
                                    launchSelectedPaidCheckout()
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("paywall_direct_paid_checkout_button")
                        ) {
                            Text(
                                text = "Or unlock ${selectedPlan.title} (${selectedOffer.formattedPrice}${selectedOffer.periodSuffix})",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.78f),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showGuestLinkSheet) {
        GuestAccountLinkSheet(
            onLinkedSuccess = { message ->
                showGuestLinkSheet = false
                guestLinkedInPaywall = true
                onShowMessage(message)
            },
            onDismiss = { showGuestLinkSheet = false }
        )
    }
}

@Composable
private fun CheckoutChannelPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) CrimsonAccent.copy(alpha = 0.24f) else Color.Transparent,
        label = "channel_pill_bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) CrimsonAccent else Color.Transparent,
        label = "channel_pill_border"
    )
    Row(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(BorderStroke(1.dp, border), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else Color(0xFF9A9AA6),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else Color(0xFF9A9AA6)
        )
    }
}

@Composable
private fun ProPlanCard(
    offer: PlanOfferDisplay,
    selected: Boolean,
    isDirectChannel: Boolean,
    hideTrialBadges: Boolean,
    onSelect: () -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) CrimsonAccent else Color.White.copy(alpha = 0.14f),
        label = "plan_card_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF220A12).copy(alpha = 0.42f) else Color(0xFF12141E).copy(alpha = 0.28f),
        label = "plan_card_bg"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.015f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "plan_card_scale"
    )

    val displayBadge = when {
        offer.plan == VeeryaProPlanId.ANNUAL && hideTrialBadges -> "BEST VALUE · SAVE 47%"
        offer.plan == VeeryaProPlanId.ANNUAL -> "SAVE 47% · ₹42/MO"
        offer.plan == VeeryaProPlanId.MONTHLY && hideTrialBadges -> null
        offer.plan == VeeryaProPlanId.MONTHLY && !isDirectChannel -> "FLEXIBLE"
        else -> offer.plan.badge
    }

    val displaySubline = when {
        offer.plan == VeeryaProPlanId.ANNUAL -> "₹42/mo · Billed annually · Instant activation"
        offer.plan == VeeryaProPlanId.MONTHLY -> "Flexible monthly plan · Cancel anytime"
        else -> offer.subline
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(BorderStroke(if (selected) 1.8.dp else 1.1.dp, borderColor), RoundedCornerShape(20.dp))
            .clickable(onClick = onSelect)
            .testTag("paywall_plan_${offer.plan.tierKey}")
    ) {
        GlossyGlassOpticalOverlay(
            cornerRadius = 20.dp,
            accentHighlight = selected,
            modifier = Modifier.matchParentSize()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (selected) CrimsonAccent else Color.Transparent)
                .border(
                    BorderStroke(1.6.dp, if (selected) CrimsonAccent else Color.White.copy(alpha = 0.35f)),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = offer.plan.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                if (!displayBadge.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (offer.plan == VeeryaProPlanId.ANNUAL) CrimsonAccent else Color.White.copy(alpha = 0.14f)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = displayBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
            Text(
                text = displaySubline,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFA1A1AE)
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = offer.formattedPrice,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = offer.periodSuffix,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF9A9AA6)
            )
        }
        }
    }
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
