package com.example.monetization

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val TAG = "VeeryaBillingManager"

enum class VeeryaProPlanId(
    val sku: String,
    val tierKey: String,
    val title: String,
    val fallbackPrice: String,
    val periodSuffix: String,
    val fallbackSubline: String,
    val badge: String?,
    val hasFreeTrial: Boolean,
    val isSubscription: Boolean
) {
    ANNUAL(
        sku = "veerya_pro_annual",
        tierKey = "annual",
        title = "Annual",
        fallbackPrice = "₹499",
        periodSuffix = "/ year",
        fallbackSubline = "₹42/mo · 7-day free trial",
        badge = "BEST VALUE · SAVE 47%",
        hasFreeTrial = true,
        isSubscription = true
    ),
    MONTHLY(
        sku = "veerya_pro_monthly",
        tierKey = "monthly",
        title = "Monthly",
        fallbackPrice = "₹79",
        periodSuffix = "/ month",
        fallbackSubline = "7-day free trial · Cancel anytime",
        badge = null,
        hasFreeTrial = true,
        isSubscription = true
    ),
    LIFETIME(
        sku = "veerya_pro_lifetime",
        tierKey = "lifetime",
        title = "Lifetime",
        fallbackPrice = "₹1,199",
        periodSuffix = "one-time",
        fallbackSubline = "Pay once · Own forever",
        badge = "ONE-TIME",
        hasFreeTrial = false,
        isSubscription = false
    );

    companion object {
        fun fromSku(sku: String): VeeryaProPlanId? = entries.firstOrNull { it.sku == sku }
    }
}

data class PlanOfferDisplay(
    val plan: VeeryaProPlanId,
    val formattedPrice: String,
    val periodSuffix: String,
    val subline: String,
    val hasTrialOffer: Boolean,
    val isLiveFromPlayStore: Boolean
)

data class BillingCatalogState(
    val isConnected: Boolean = false,
    val isLoading: Boolean = false,
    val hasLivePlayProducts: Boolean = false,
    val offers: Map<VeeryaProPlanId, PlanOfferDisplay> = defaultOfferDisplays(),
    val lastBillingMessage: String? = null
) {
    companion object {
        fun defaultOfferDisplays(): Map<VeeryaProPlanId, PlanOfferDisplay> {
            return VeeryaProPlanId.entries.associateWith { plan ->
                PlanOfferDisplay(
                    plan = plan,
                    formattedPrice = plan.fallbackPrice,
                    periodSuffix = plan.periodSuffix,
                    subline = plan.fallbackSubline,
                    hasTrialOffer = plan.hasFreeTrial,
                    isLiveFromPlayStore = false
                )
            }
        }
    }
}

sealed interface PurchaseLaunchResult {
    data object Launched : PurchaseLaunchResult
    data object StoreNotConfigured : PurchaseLaunchResult
    data class Error(val message: String) : PurchaseLaunchResult
}

class VeeryaBillingManager(
    context: Context,
    private val onEntitlementResolved: (active: Boolean, tierKey: String, productId: String) -> Unit,
    private val onStatusMessage: (String) -> Unit
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val _catalogState = MutableStateFlow(BillingCatalogState())
    val catalogState: StateFlow<BillingCatalogState> = _catalogState.asStateFlow()

    private val liveProductDetails = mutableMapOf<VeeryaProPlanId, ProductDetails>()
    private val liveOfferTokens = mutableMapOf<VeeryaProPlanId, String>()

    val isPlayBillingEnabled: Boolean
        get() = BuildConfig.PLAY_BILLING_ENABLED

    private val billingClient: BillingClient? = if (BuildConfig.PLAY_BILLING_ENABLED) {
        try {
            BillingClient.newBuilder(appContext)
                .setListener(this)
                .enablePendingPurchases(
                    PendingPurchasesParams.newBuilder()
                        .enableOneTimeProducts()
                        .enablePrepaidPlans()
                        .build()
                )
                .build()
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "BillingClient unavailable on this device: ${e.message}")
            }
            null
        }
    } else {
        null
    }

    fun startConnection() {
        val client = billingClient
        if (!BuildConfig.PLAY_BILLING_ENABLED || client == null) {
            _catalogState.update {
                it.copy(
                    isConnected = false,
                    isLoading = false,
                    hasLivePlayProducts = false,
                    lastBillingMessage = null
                )
            }
            return
        }
        if (client.isReady) {
            queryCatalogAndActivePurchases()
            return
        }
        _catalogState.update { it.copy(isLoading = true) }
        try {
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _catalogState.update { it.copy(isConnected = true, isLoading = false) }
                        queryCatalogAndActivePurchases()
                    } else {
                        if (BuildConfig.DEBUG) {
                            Log.w(TAG, "Billing setup unavailable: ${billingResult.responseCode} ${billingResult.debugMessage}")
                        }
                        _catalogState.update {
                            it.copy(
                                isConnected = false,
                                isLoading = false,
                                lastBillingMessage = "Google Play Billing preview active until Play Console SKUs are published."
                            )
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _catalogState.update { it.copy(isConnected = false, isLoading = false) }
                }
            })
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Billing connection error: ${e.message}")
            }
            _catalogState.update { it.copy(isConnected = false, isLoading = false) }
        }
    }

    private fun queryCatalogAndActivePurchases() {
        if (!BuildConfig.PLAY_BILLING_ENABLED || billingClient == null) return
        querySubscriptionProducts()
        queryLifetimeProduct()
        queryActivePurchases(userInitiatedRestore = false)
    }

    private fun querySubscriptionProducts() {
        val client = billingClient ?: return
        val products = listOf(VeeryaProPlanId.ANNUAL, VeeryaProPlanId.MONTHLY).map { plan ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(plan.sku)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        client.queryProductDetailsAsync(params) { result, detailsList ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK && detailsList.isNotEmpty()) {
                val updatedOffers = _catalogState.value.offers.toMutableMap()
                detailsList.forEach { details ->
                    val plan = VeeryaProPlanId.fromSku(details.productId) ?: return@forEach
                    liveProductDetails[plan] = details
                    val offerDetails = details.subscriptionOfferDetails.orEmpty()
                    val preferredOffer = offerDetails.firstOrNull { offer ->
                        offer.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L }
                    } ?: offerDetails.firstOrNull()

                    if (preferredOffer != null) {
                        liveOfferTokens[plan] = preferredOffer.offerToken
                        val phases = preferredOffer.pricingPhases.pricingPhaseList
                        val hasTrial = phases.any { it.priceAmountMicros == 0L }
                        val recurringPhase = phases.lastOrNull { it.priceAmountMicros > 0L } ?: phases.lastOrNull()
                        val livePrice = recurringPhase?.formattedPrice ?: plan.fallbackPrice
                        val subline = when {
                            hasTrial && plan == VeeryaProPlanId.ANNUAL -> "7-day free trial · Auto-renews yearly"
                            hasTrial -> "7-day free trial · Cancel anytime"
                            else -> plan.fallbackSubline
                        }
                        updatedOffers[plan] = PlanOfferDisplay(
                            plan = plan,
                            formattedPrice = livePrice,
                            periodSuffix = plan.periodSuffix,
                            subline = subline,
                            hasTrialOffer = hasTrial,
                            isLiveFromPlayStore = true
                        )
                    }
                }
                _catalogState.update {
                    it.copy(
                        hasLivePlayProducts = liveProductDetails.isNotEmpty(),
                        offers = updatedOffers
                    )
                }
            }
        }
    }

    private fun queryLifetimeProduct() {
        val client = billingClient ?: return
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(VeeryaProPlanId.LIFETIME.sku)
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(product))
            .build()

        client.queryProductDetailsAsync(params) { result, detailsList ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK && detailsList.isNotEmpty()) {
                val updatedOffers = _catalogState.value.offers.toMutableMap()
                detailsList.forEach { details ->
                    val plan = VeeryaProPlanId.fromSku(details.productId) ?: return@forEach
                    liveProductDetails[plan] = details
                    val livePrice = details.oneTimePurchaseOfferDetails?.formattedPrice ?: plan.fallbackPrice
                    updatedOffers[plan] = PlanOfferDisplay(
                        plan = plan,
                        formattedPrice = livePrice,
                        periodSuffix = plan.periodSuffix,
                        subline = plan.fallbackSubline,
                        hasTrialOffer = false,
                        isLiveFromPlayStore = true
                    )
                }
                _catalogState.update {
                    it.copy(
                        hasLivePlayProducts = liveProductDetails.isNotEmpty(),
                        offers = updatedOffers
                    )
                }
            }
        }
    }

    fun launchPurchase(activity: Activity, plan: VeeryaProPlanId): PurchaseLaunchResult {
        val client = billingClient
        if (!BuildConfig.PLAY_BILLING_ENABLED || client == null) {
            return PurchaseLaunchResult.StoreNotConfigured
        }
        if (!client.isReady) {
            startConnection()
            return PurchaseLaunchResult.StoreNotConfigured
        }
        val details = liveProductDetails[plan] ?: return PurchaseLaunchResult.StoreNotConfigured

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (plan.isSubscription) {
            val token = liveOfferTokens[plan]
            if (token.isNullOrBlank()) {
                return PurchaseLaunchResult.StoreNotConfigured
            }
            productParamsBuilder.setOfferToken(token)
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        val result = client.launchBillingFlow(activity, flowParams)
        return if (result.responseCode == BillingClient.BillingResponseCode.OK) {
            PurchaseLaunchResult.Launched
        } else {
            PurchaseLaunchResult.Error(result.debugMessage.ifBlank { "Unable to open Google Play checkout." })
        }
    }

    fun restorePurchases() {
        val client = billingClient
        if (!BuildConfig.PLAY_BILLING_ENABLED || client == null) {
            return
        }
        if (!client.isReady) {
            startConnection()
            onStatusMessage("Connecting to Google Play to check purchases...")
            return
        }
        queryActivePurchases(userInitiatedRestore = true)
    }

    private fun queryActivePurchases(userInitiatedRestore: Boolean) {
        val client = billingClient ?: return
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        val inAppParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        client.queryPurchasesAsync(subsParams) { subsResult, subsPurchases ->
            val activeSub = if (subsResult.responseCode == BillingClient.BillingResponseCode.OK) {
                subsPurchases.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
            } else null

            if (activeSub != null) {
                handlePurchasedItem(activeSub, userInitiatedRestore)
                return@queryPurchasesAsync
            }

            client.queryPurchasesAsync(inAppParams) { inAppResult, inAppPurchases ->
                val activeLifetime = if (inAppResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    inAppPurchases.firstOrNull {
                        it.purchaseState == Purchase.PurchaseState.PURCHASED &&
                            VeeryaProPlanId.LIFETIME.sku in it.products
                    }
                } else null

                if (activeLifetime != null) {
                    handlePurchasedItem(activeLifetime, userInitiatedRestore)
                } else {
                    if (userInitiatedRestore) {
                        onStatusMessage("No active Veerya Pro Play purchases found for this Google account.")
                    }
                }
            }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases.orEmpty().forEach { purchase ->
                    when (purchase.purchaseState) {
                        Purchase.PurchaseState.PURCHASED -> handlePurchasedItem(purchase, userInitiatedRestore = false)
                        Purchase.PurchaseState.PENDING -> onStatusMessage("Purchase pending confirmation on Google Play.")
                        else -> Unit
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                onStatusMessage("Checkout canceled.")
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryActivePurchases(userInitiatedRestore = true)
            }
            else -> {
                onStatusMessage(billingResult.debugMessage.ifBlank { "Google Play Billing returned code ${billingResult.responseCode}." })
            }
        }
    }

    private fun handlePurchasedItem(purchase: Purchase, userInitiatedRestore: Boolean) {
        val matchedPlan = purchase.products.firstNotNullOfOrNull { VeeryaProPlanId.fromSku(it) }
            ?: VeeryaProPlanId.ANNUAL

        if (!purchase.isAcknowledged) {
            val client = billingClient ?: return
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            client.acknowledgePurchase(ackParams) { ackResult ->
                if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    onEntitlementResolved(true, matchedPlan.tierKey, matchedPlan.sku)
                    onStatusMessage(
                        if (userInitiatedRestore) "Veerya Pro (${matchedPlan.title}) restored."
                        else "Welcome to Veerya Pro (${matchedPlan.title})!"
                    )
                } else if (BuildConfig.DEBUG) {
                    Log.w(TAG, "Acknowledge failed: ${ackResult.debugMessage}")
                }
            }
        } else {
            onEntitlementResolved(true, matchedPlan.tierKey, matchedPlan.sku)
            if (userInitiatedRestore) {
                onStatusMessage("Veerya Pro (${matchedPlan.title}) restored from Google Play.")
            }
        }
    }

    fun destroy() {
        try {
            val client = billingClient ?: return
            if (client.isReady) {
                client.endConnection()
            }
        } catch (_: Exception) {
        }
    }
}
