package com.example.data.billing

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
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
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.example.domain.model.SubscriptionTier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BillingConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    UNAVAILABLE
}

data class PlaySubscriptionOffer(
    val productId: String,
    val formattedPrice: String,
    val billingPeriod: String,
    val offerToken: String,
    val productDetails: ProductDetails
)

data class PlayBillingUiState(
    val connectionState: BillingConnectionState = BillingConnectionState.DISCONNECTED,
    val productOffers: Map<String, PlaySubscriptionOffer> = emptyMap(),
    val activePlayProductId: String? = null,
    val activePurchaseToken: String? = null,
    val hasPendingPurchase: Boolean = false,
    val isLoadingProducts: Boolean = false,
    val isRestoring: Boolean = false,
    val statusMessage: String? = null
) {
    fun displayPriceFor(tier: SubscriptionTier): String {
        val productId = tier.playProductId ?: return tier.priceNgn
        val offer = productOffers[productId] ?: return tier.priceNgn
        val periodSuffix = formatIsoBillingPeriod(offer.billingPeriod)
        return if (periodSuffix.isNotBlank()) "${offer.formattedPrice} / $periodSuffix" else offer.formattedPrice
    }

    companion object {
        fun formatIsoBillingPeriod(isoPeriod: String?): String = when (isoPeriod?.uppercase()) {
            "P1W" -> "week"
            "P1M" -> "month"
            "P3M" -> "3 months"
            "P6M" -> "6 months"
            "P1Y" -> "year"
            else -> ""
        }
    }
}

class PlayBillingManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(PlayBillingUiState())
    val state: StateFlow<PlayBillingUiState> = _state.asStateFlow()

    private val _verifiedEntitledTier = MutableSharedFlow<SubscriptionTier>(extraBufferCapacity = 4)
    val verifiedEntitledTier: SharedFlow<SubscriptionTier> = _verifiedEntitledTier.asSharedFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    scope.launch {
                        processPurchases(purchases, notifySuccess = true)
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.update { it.copy(statusMessage = "Google Play purchase cancelled.") }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _state.update { it.copy(statusMessage = "You already own this plan. Restoring your Google Play subscription...") }
                refreshPurchases(userInitiated = true)
            }
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> {
                _state.update {
                    it.copy(
                        connectionState = BillingConnectionState.UNAVAILABLE,
                        statusMessage = "Google Play Billing is unavailable on this device."
                    )
                }
            }
            else -> {
                val msg = billingResult.debugMessage.ifBlank { "Google Play purchase could not be completed (code ${billingResult.responseCode})." }
                _state.update { it.copy(statusMessage = msg) }
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            scope.launch {
                querySubscriptionProducts()
                queryActiveSubscriptions(userInitiated = false)
            }
            return
        }
        if (_state.value.connectionState == BillingConnectionState.CONNECTING) return

        _state.update {
            it.copy(
                connectionState = BillingConnectionState.CONNECTING,
                isLoadingProducts = true
            )
        }

        try {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _state.update { it.copy(connectionState = BillingConnectionState.CONNECTED) }
                        scope.launch {
                            querySubscriptionProducts()
                            queryActiveSubscriptions(userInitiated = false)
                        }
                    } else {
                        Log.w(TAG, "Play Billing setup failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
                        _state.update {
                            it.copy(
                                connectionState = BillingConnectionState.UNAVAILABLE,
                                isLoadingProducts = false
                            )
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _state.update {
                        it.copy(
                            connectionState = BillingConnectionState.DISCONNECTED,
                            isLoadingProducts = false
                        )
                    }
                }
            })
        } catch (e: Exception) {
            Log.w(TAG, "Unable to start Play Billing connection", e)
            _state.update {
                it.copy(
                    connectionState = BillingConnectionState.UNAVAILABLE,
                    isLoadingProducts = false
                )
            }
        }
    }

    fun refreshPurchases(userInitiated: Boolean = false) {
        if (!billingClient.isReady) {
            if (userInitiated) {
                _state.update { it.copy(statusMessage = "Connecting to Google Play...") }
            }
            startConnection()
            return
        }
        scope.launch {
            if (userInitiated) {
                _state.update { it.copy(isRestoring = true) }
            }
            querySubscriptionProducts()
            queryActiveSubscriptions(userInitiated = userInitiated)
            if (userInitiated) {
                _state.update { it.copy(isRestoring = false) }
            }
        }
    }

    fun launchSubscriptionPurchase(
        activity: Activity,
        tier: SubscriptionTier,
        obfuscatedAccountId: String? = null
    ) {
        val productId = tier.playProductId
        if (productId == null) {
            openPlaySubscriptionsManagement(activity, _state.value.activePlayProductId)
            return
        }

        if (!billingClient.isReady) {
            _state.update {
                it.copy(statusMessage = "Google Play Billing is not connected yet. Please make sure Play Store is available and try again.")
            }
            startConnection()
            return
        }

        val offer = _state.value.productOffers[productId]
        if (offer == null) {
            _state.update {
                it.copy(
                    statusMessage = "Plan \"$productId\" is not published in Google Play Console yet. Create subscription \"$productId\" in Play Console to enable checkout."
                )
            }
            scope.launch { querySubscriptionProducts() }
            return
        }

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(offer.productDetails)
            .setOfferToken(offer.offerToken)
            .build()

        val flowBuilder = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))

        if (!obfuscatedAccountId.isNullOrBlank()) {
            flowBuilder.setObfuscatedAccountId(obfuscatedAccountId)
        }

        val existingToken = _state.value.activePurchaseToken
        val existingProductId = _state.value.activePlayProductId
        if (!existingToken.isNullOrBlank() && existingProductId != null && existingProductId != productId) {
            val updateParams = BillingFlowParams.SubscriptionUpdateParams.newBuilder()
                .setOldPurchaseToken(existingToken)
                .setSubscriptionReplacementMode(
                    BillingFlowParams.SubscriptionUpdateParams.ReplacementMode.WITH_TIME_PRORATION
                )
                .build()
            flowBuilder.setSubscriptionUpdateParams(updateParams)
        }

        val result = billingClient.launchBillingFlow(activity, flowBuilder.build())
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.update {
                it.copy(
                    statusMessage = result.debugMessage.ifBlank {
                        "Unable to open Google Play checkout (code ${result.responseCode})."
                    }
                )
            }
        }
    }

    fun openPlaySubscriptionsManagement(context: Context, productId: String? = null) {
        val uri = if (!productId.isNullOrBlank()) {
            Uri.parse("https://play.google.com/store/account/subscriptions?sku=$productId&package=${context.packageName}")
        } else {
            Uri.parse("https://play.google.com/store/account/subscriptions")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Open Google Play Store → Payments & subscriptions to manage your plan.", Toast.LENGTH_LONG).show()
        }
    }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    private suspend fun querySubscriptionProducts() {
        if (!billingClient.isReady) return
        _state.update { it.copy(isLoadingProducts = true) }

        val productList = SubscriptionTier.paidProductIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        val result = billingClient.queryProductDetails(params)
        if (result.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            val offers = linkedMapOf<String, PlaySubscriptionOffer>()
            result.productDetailsList.orEmpty().forEach { details ->
                val offerDetails = details.subscriptionOfferDetails?.firstOrNull() ?: return@forEach
                val pricingPhase = offerDetails.pricingPhases.pricingPhaseList.lastOrNull() ?: return@forEach
                offers[details.productId] = PlaySubscriptionOffer(
                    productId = details.productId,
                    formattedPrice = pricingPhase.formattedPrice,
                    billingPeriod = pricingPhase.billingPeriod,
                    offerToken = offerDetails.offerToken,
                    productDetails = details
                )
            }
            _state.update {
                it.copy(
                    productOffers = offers,
                    isLoadingProducts = false
                )
            }
        } else {
            Log.w(TAG, "queryProductDetails failed: ${result.billingResult.responseCode} ${result.billingResult.debugMessage}")
            _state.update { it.copy(isLoadingProducts = false) }
        }
    }

    private suspend fun queryActiveSubscriptions(userInitiated: Boolean) {
        if (!billingClient.isReady) return
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        val result = billingClient.queryPurchasesAsync(params)
        if (result.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            processPurchases(result.purchasesList, notifySuccess = userInitiated)
        } else if (userInitiated) {
            _state.update {
                it.copy(statusMessage = "Unable to check Google Play purchases right now.")
            }
        }
    }

    private suspend fun processPurchases(purchases: List<Purchase>, notifySuccess: Boolean) {
        var hasPending = false
        val activeProductIds = mutableListOf<String>()
        var latestToken: String? = null

        for (purchase in purchases) {
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    if (!purchase.isAcknowledged) {
                        val ackParams = AcknowledgePurchaseParams.newBuilder()
                            .setPurchaseToken(purchase.purchaseToken)
                            .build()
                        val ackResult = billingClient.acknowledgePurchase(ackParams)
                        if (ackResult.responseCode != BillingClient.BillingResponseCode.OK) {
                            Log.w(TAG, "Failed to acknowledge purchase: ${ackResult.responseCode} ${ackResult.debugMessage}")
                            continue
                        }
                    }
                    activeProductIds.addAll(purchase.products)
                    latestToken = purchase.purchaseToken
                }
                Purchase.PurchaseState.PENDING -> {
                    hasPending = true
                }
                else -> Unit
            }
        }

        val resolvedTier = resolveHighestTier(activeProductIds)
        _state.update {
            it.copy(
                activePlayProductId = resolvedTier.playProductId,
                activePurchaseToken = if (resolvedTier.isPaid) latestToken else null,
                hasPendingPurchase = hasPending,
                statusMessage = when {
                    hasPending && notifySuccess -> "Your Google Play payment is pending confirmation."
                    resolvedTier.isPaid && notifySuccess -> "${resolvedTier.title} is active via Google Play."
                    notifySuccess -> "No active Google Play subscription found for this account."
                    else -> it.statusMessage
                }
            )
        }

        if (resolvedTier.isPaid || notifySuccess) {
            _verifiedEntitledTier.tryEmit(resolvedTier)
        }
    }

    companion object {
        private const val TAG = "PlayBillingManager"

        fun resolveHighestTier(productIds: Collection<String>): SubscriptionTier {
            val matched = productIds.mapNotNull { SubscriptionTier.fromPlayProductId(it) }
            return when {
                matched.contains(SubscriptionTier.PLUS) -> SubscriptionTier.PLUS
                else -> SubscriptionTier.FREE
            }
        }
    }
}
