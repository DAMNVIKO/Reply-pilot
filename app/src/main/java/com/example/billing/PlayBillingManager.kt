package com.example.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.data.model.AiPlan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Collections

enum class AiCreditTopUpPack(
    val productId: String,
    val credits: Long,
    val title: String,
    val fallbackPriceLabel: String,
    val badgeLabel: String
) {
    PACK_100(
        productId = "replypilot_credits_100",
        credits = 100L,
        title = "100 AI Credits Pack",
        fallbackPriceLabel = "₦3,500",
        badgeLabel = "Quick Boost"
    ),
    PACK_500(
        productId = "replypilot_credits_500",
        credits = 500L,
        title = "500 AI Credits Pack",
        fallbackPriceLabel = "₦12,000",
        badgeLabel = "Most Popular"
    ),
    PACK_1500(
        productId = "replypilot_credits_1500",
        credits = 1500L,
        title = "1,500 AI Credits Pack",
        fallbackPriceLabel = "₦28,000",
        badgeLabel = "Best Value"
    );

    companion object {
        fun fromProductId(id: String?): AiCreditTopUpPack? =
            entries.firstOrNull { it.productId == id }
    }
}

data class PlayBillingUiState(
    val isConnected: Boolean = false,
    val isStoreAvailable: Boolean = false,
    val isLoadingCatalog: Boolean = false,
    val statusMessage: String = "Connecting to Google Play Billing…",
    val planPrices: Map<AiPlan, String> = emptyMap(),
    val topUpPrices: Map<AiCreditTopUpPack, String> = emptyMap(),
    val activePlaySubscriptionPlan: AiPlan? = null,
    val serverVerificationNote: String? = null
)

class PlayBillingManager(
    context: Context,
    private val onSubscriptionGranted: (plan: AiPlan, purchaseToken: String, orderId: String?) -> Unit,
    private val onTopUpConsumed: (pack: AiCreditTopUpPack, purchaseToken: String, orderId: String?) -> Unit,
    private val onStatusFeedback: (String, Boolean) -> Unit
) {
    companion object {
        private const val TAG = "PlayBillingManager"
        const val SUB_STARTER_PRODUCT_ID = "replypilot_starter_monthly"
        const val SUB_PRO_PRODUCT_ID = "replypilot_pro_monthly"

        fun productIdForPlan(plan: AiPlan): String? = when (plan) {
            AiPlan.FREE -> null
            AiPlan.STARTER -> SUB_STARTER_PRODUCT_ID
            AiPlan.PRO -> SUB_PRO_PRODUCT_ID
        }

        fun planForProductId(productId: String?): AiPlan? = when (productId) {
            SUB_STARTER_PRODUCT_ID -> AiPlan.STARTER
            SUB_PRO_PRODUCT_ID -> AiPlan.PRO
            else -> null
        }
    }

    private val appContext = context.applicationContext
    private val productDetailsCache = Collections.synchronizedMap(mutableMapOf<String, ProductDetails>())
    private val processedPurchaseTokens = Collections.synchronizedSet(mutableSetOf<String>())

    private val _uiState = MutableStateFlow(PlayBillingUiState())
    val uiState: StateFlow<PlayBillingUiState> = _uiState.asStateFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingResponseCode.OK -> {
                purchases?.forEach { handlePurchase(it, fromRestore = false) }
            }
            BillingResponseCode.USER_CANCELED -> {
                onStatusFeedback("Google Play checkout cancelled.", false)
            }
            BillingResponseCode.ITEM_ALREADY_OWNED -> {
                onStatusFeedback("Item already owned — restoring Play Store purchases.", false)
                restorePurchases()
            }
            BillingResponseCode.BILLING_UNAVAILABLE,
            BillingResponseCode.SERVICE_UNAVAILABLE -> {
                _uiState.update {
                    it.copy(
                        isStoreAvailable = false,
                        statusMessage = "Google Play Billing is unavailable on this device (${billingResult.debugMessage.ifBlank { "Play Store not signed in or sideloaded" }})."
                    )
                }
                onStatusFeedback("Google Play Billing is unavailable on this device.", true)
            }
            else -> {
                val msg = billingResult.debugMessage.ifBlank { "Billing error (${billingResult.responseCode})" }
                onStatusFeedback(msg, true)
            }
        }
    }

    private var billingClient: BillingClient? = null

    fun connect() {
        val current = billingClient
        if (current != null && current.isReady) {
            refreshCatalog()
            restorePurchases()
            return
        }
        runCatching {
            val client = BillingClient.newBuilder(appContext)
                .setListener(purchasesUpdatedListener)
                .enablePendingPurchases(
                    PendingPurchasesParams.newBuilder()
                        .enableOneTimeProducts()
                        .enablePrepaidPlans()
                        .build()
                )
                .enableAutoServiceReconnection()
                .build()
            billingClient = client
            _uiState.update { it.copy(isLoadingCatalog = true, statusMessage = "Connecting to Google Play Billing…") }
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingResponseCode.OK) {
                        _uiState.update {
                            it.copy(
                                isConnected = true,
                                isStoreAvailable = true,
                                statusMessage = "Connected to Google Play Billing"
                            )
                        }
                        refreshCatalog()
                        restorePurchases()
                    } else {
                        val reason = billingResult.debugMessage.ifBlank {
                            when (billingResult.responseCode) {
                                BillingResponseCode.BILLING_UNAVAILABLE -> "Play Store account or billing service unavailable on this device"
                                BillingResponseCode.SERVICE_DISCONNECTED -> "Play Billing service disconnected"
                                else -> "Response code ${billingResult.responseCode}"
                            }
                        }
                        _uiState.update {
                            it.copy(
                                isConnected = false,
                                isStoreAvailable = false,
                                isLoadingCatalog = false,
                                statusMessage = "Google Play Billing unavailable: $reason"
                            )
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _uiState.update {
                        it.copy(
                            isConnected = false,
                            statusMessage = "Google Play Billing disconnected — reconnecting automatically…"
                        )
                    }
                }
            })
        }.onFailure { err ->
            Log.w(TAG, "BillingClient setup failed safely", err)
            _uiState.update {
                it.copy(
                    isConnected = false,
                    isStoreAvailable = false,
                    isLoadingCatalog = false,
                    statusMessage = "Google Play Billing unavailable on this environment."
                )
            }
        }
    }

    fun refreshCatalog() {
        val client = billingClient ?: return
        if (!client.isReady) return
        _uiState.update { it.copy(isLoadingCatalog = true) }

        val subsProducts = listOf(SUB_STARTER_PRODUCT_ID, SUB_PRO_PRODUCT_ID).map { pid ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(pid)
                .setProductType(ProductType.SUBS)
                .build()
        }
        val subsParams = QueryProductDetailsParams.newBuilder()
            .setProductList(subsProducts)
            .build()

        client.queryProductDetailsAsync(subsParams) { result, detailsResult ->
            if (result.responseCode == BillingResponseCode.OK) {
                val priceMap = mutableMapOf<AiPlan, String>()
                detailsResult.productDetailsList.forEach { pd ->
                    productDetailsCache[pd.productId] = pd
                    val plan = planForProductId(pd.productId)
                    val formatted = pd.subscriptionOfferDetails
                        ?.firstOrNull()
                        ?.pricingPhases
                        ?.pricingPhaseList
                        ?.firstOrNull()
                        ?.formattedPrice
                    if (plan != null && !formatted.isNullOrBlank()) {
                        priceMap[plan] = "$formatted / month"
                    }
                }
                _uiState.update {
                    it.copy(
                        planPrices = priceMap,
                        isLoadingCatalog = false,
                        statusMessage = if (priceMap.isNotEmpty() || it.topUpPrices.isNotEmpty()) {
                            "Google Play Billing active · Live Play Store pricing loaded"
                        } else {
                            "Connected to Google Play Billing · Store SKU catalog pending Play Console activation"
                        }
                    )
                }
            } else {
                _uiState.update { it.copy(isLoadingCatalog = false) }
            }
        }

        val inAppProducts = AiCreditTopUpPack.entries.map { pack ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(pack.productId)
                .setProductType(ProductType.INAPP)
                .build()
        }
        val inAppParams = QueryProductDetailsParams.newBuilder()
            .setProductList(inAppProducts)
            .build()

        client.queryProductDetailsAsync(inAppParams) { result, detailsResult ->
            if (result.responseCode == BillingResponseCode.OK) {
                val topUpMap = mutableMapOf<AiCreditTopUpPack, String>()
                detailsResult.productDetailsList.forEach { pd ->
                    productDetailsCache[pd.productId] = pd
                    val pack = AiCreditTopUpPack.fromProductId(pd.productId)
                    val formatted = pd.oneTimePurchaseOfferDetailsList
                        ?.firstOrNull()
                        ?.formattedPrice
                        ?: pd.oneTimePurchaseOfferDetails?.formattedPrice
                    if (pack != null && !formatted.isNullOrBlank()) {
                        topUpMap[pack] = formatted
                    }
                }
                _uiState.update {
                    it.copy(
                        topUpPrices = topUpMap,
                        isLoadingCatalog = false,
                        statusMessage = if (topUpMap.isNotEmpty() || it.planPrices.isNotEmpty()) {
                            "Google Play Billing active · Live Play Store pricing loaded"
                        } else {
                            it.statusMessage
                        }
                    )
                }
            }
        }
    }

    fun restorePurchases() {
        val client = billingClient ?: return
        if (!client.isReady) {
            onStatusFeedback("Google Play Billing is not connected yet.", true)
            return
        }

        client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(ProductType.SUBS).build()
        ) { result, purchases ->
            if (result.responseCode == BillingResponseCode.OK) {
                var foundPlan: AiPlan? = null
                purchases.forEach { purchase ->
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        val matchedPlan = purchase.products.firstNotNullOfOrNull { planForProductId(it) }
                        if (matchedPlan == AiPlan.PRO || (matchedPlan == AiPlan.STARTER && foundPlan != AiPlan.PRO)) {
                            foundPlan = matchedPlan
                        }
                        handlePurchase(purchase, fromRestore = true)
                    }
                }
                _uiState.update { it.copy(activePlaySubscriptionPlan = foundPlan) }
                if (foundPlan != null) {
                    onStatusFeedback("Restored ${foundPlan?.displayName} Play subscription.", false)
                }
            }
        }

        client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build()
        ) { result, purchases ->
            if (result.responseCode == BillingResponseCode.OK) {
                purchases.forEach { purchase ->
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        handlePurchase(purchase, fromRestore = true)
                    }
                }
            }
        }
    }

    fun launchSubscriptionPurchase(activity: Activity?, plan: AiPlan) {
        if (plan == AiPlan.FREE) {
            onStatusFeedback("Manage or cancel paid subscriptions inside Google Play Store.", false)
            return
        }
        val productId = productIdForPlan(plan) ?: return
        if (activity == null) {
            onStatusFeedback("Unable to start Play Billing outside an active screen.", true)
            return
        }
        val client = billingClient
        if (client == null || !client.isReady) {
            onStatusFeedback("Google Play Billing is unavailable on this device. Sign in to Play Store to subscribe.", true)
            return
        }
        val pd = productDetailsCache[productId]
        val offerToken = pd?.subscriptionOfferDetails?.firstOrNull()?.offerToken
        if (pd == null || offerToken.isNullOrBlank()) {
            refreshCatalog()
            onStatusFeedback(
                "Subscription SKU \"$productId\" is not active in Play Console for this build yet. Configure it under Play Console Monetization.",
                true
            )
            return
        }

        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(pd)
                        .setOfferToken(offerToken)
                        .build()
                )
            )
            .build()
        val launchResult = client.launchBillingFlow(activity, params)
        if (launchResult.responseCode != BillingResponseCode.OK) {
            onStatusFeedback(
                launchResult.debugMessage.ifBlank { "Could not open Play Billing checkout (${launchResult.responseCode})." },
                true
            )
        }
    }

    fun launchTopUpPurchase(activity: Activity?, pack: AiCreditTopUpPack) {
        if (activity == null) {
            onStatusFeedback("Unable to start Play Billing outside an active screen.", true)
            return
        }
        val client = billingClient
        if (client == null || !client.isReady) {
            onStatusFeedback("Google Play Billing is unavailable on this device. Sign in to Play Store to buy credit packs.", true)
            return
        }
        val pd = productDetailsCache[pack.productId]
        if (pd == null) {
            refreshCatalog()
            onStatusFeedback(
                "Credit pack SKU \"${pack.productId}\" is not active in Play Console for this build yet.",
                true
            )
            return
        }

        val pdBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(pd)
        val otpOfferToken = pd.oneTimePurchaseOfferDetailsList?.firstOrNull()?.offerToken
        if (!otpOfferToken.isNullOrBlank()) {
            pdBuilder.setOfferToken(otpOfferToken)
        }

        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(pdBuilder.build()))
            .build()
        val launchResult = client.launchBillingFlow(activity, params)
        if (launchResult.responseCode != BillingResponseCode.OK) {
            onStatusFeedback(
                launchResult.debugMessage.ifBlank { "Could not launch credit pack checkout (${launchResult.responseCode})." },
                true
            )
        }
    }

    private fun handlePurchase(purchase: Purchase, fromRestore: Boolean) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PENDING -> {
                onStatusFeedback("Payment is pending in Google Play. Credits activate automatically once cleared.", false)
                return
            }
            Purchase.PurchaseState.PURCHASED -> Unit
            else -> return
        }

        val productIds = purchase.products
        val matchedSubPlan = productIds.firstNotNullOfOrNull { planForProductId(it) }
        val matchedPack = productIds.firstNotNullOfOrNull { AiCreditTopUpPack.fromProductId(it) }

        if (matchedPack != null) {
            if (!processedPurchaseTokens.add(purchase.purchaseToken)) return
            val consumeParams = ConsumeParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient?.consumeAsync(consumeParams) { result, _ ->
                if (result.responseCode == BillingResponseCode.OK) {
                    onTopUpConsumed(matchedPack, purchase.purchaseToken, purchase.orderId)
                } else {
                    processedPurchaseTokens.remove(purchase.purchaseToken)
                    if (!fromRestore) {
                        onStatusFeedback("Failed to consume Play Store credit pack: ${result.debugMessage}", true)
                    }
                }
            }
            return
        }

        if (matchedSubPlan != null) {
            if (purchase.isAcknowledged) {
                if (processedPurchaseTokens.add("ack:${purchase.purchaseToken}")) {
                    _uiState.update { it.copy(activePlaySubscriptionPlan = matchedSubPlan) }
                    onSubscriptionGranted(matchedSubPlan, purchase.purchaseToken, purchase.orderId)
                }
            } else {
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient?.acknowledgePurchase(ackParams) { result ->
                    if (result.responseCode == BillingResponseCode.OK) {
                        processedPurchaseTokens.add("ack:${purchase.purchaseToken}")
                        _uiState.update { it.copy(activePlaySubscriptionPlan = matchedSubPlan) }
                        onSubscriptionGranted(matchedSubPlan, purchase.purchaseToken, purchase.orderId)
                    } else if (!fromRestore) {
                        onStatusFeedback("Failed to acknowledge Play subscription: ${result.debugMessage}", true)
                    }
                }
            }
        }
    }

    fun endConnection() {
        runCatching { billingClient?.endConnection() }
        billingClient = null
    }
}
