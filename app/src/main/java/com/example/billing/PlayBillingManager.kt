package com.example.billing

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
import com.example.domain.model.SubscriptionPlan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BillingStatusState(
    val isReady: Boolean = false,
    val activeTier: String? = null,
    val statusMessage: String? = null,
    val availablePrices: Map<String, String> = emptyMap(),
)

class PlayBillingManager(
    context: Context,
    private val onEntitlementUpdated: (tierId: String, message: String) -> Unit,
) {
    private val appContext = context.applicationContext

    private val _state = MutableStateFlow(BillingStatusState())
    val state: StateFlow<BillingStatusState> = _state.asStateFlow()

    private val cachedProducts = HashMap<String, ProductDetails>()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && !purchases.isNullOrEmpty()) {
            purchases.forEach(::handlePurchase)
        } else if (billingResult.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
            _state.value = _state.value.copy(statusMessage = "Purchase canceled")
        } else {
            _state.value = _state.value.copy(statusMessage = "Play Billing: ${billingResult.debugMessage}")
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    fun connectAndQuery() {
        if (billingClient.isReady) {
            queryProductsAndActivePurchases()
            return
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _state.value = _state.value.copy(isReady = true)
                    queryProductsAndActivePurchases()
                } else {
                    Log.w("PlayBilling", "Billing setup response ${result.responseCode}: ${result.debugMessage}")
                    _state.value = _state.value.copy(
                        isReady = false,
                        statusMessage = "Google Play Billing unavailable in sideloaded build",
                    )
                }
            }

            override fun onBillingServiceDisconnected() {
                _state.value = _state.value.copy(isReady = false)
            }
        })
    }

    private fun queryProductsAndActivePurchases() {
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_PRO_MONTHLY)
                .setProductType(BillingClient.ProductType.SUBS)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_PRO_YEARLY)
                .setProductType(BillingClient.ProductType.SUBS)
                .build(),
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { result, detailsList ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val priceMap = HashMap<String, String>()
                detailsList.forEach { pd ->
                    cachedProducts[pd.productId] = pd
                    val price = pd.subscriptionOfferDetails
                        ?.firstOrNull()
                        ?.pricingPhases
                        ?.pricingPhaseList
                        ?.firstOrNull()
                        ?.formattedPrice
                    if (!price.isNullOrBlank()) {
                        priceMap[pd.productId] = price
                    }
                }
                _state.value = _state.value.copy(availablePrices = priceMap)
            }
        }
        restoreSubscriptions()
    }

    fun launchSubscriptionFlow(activity: Activity?, plan: SubscriptionPlan): Boolean {
        val productId = if (plan == SubscriptionPlan.YEARLY) PRODUCT_PRO_YEARLY else PRODUCT_PRO_MONTHLY
        val productDetails = cachedProducts[productId]
        val offerToken = productDetails?.subscriptionOfferDetails?.firstOrNull()?.offerToken

        if (activity == null || !billingClient.isReady || productDetails == null || offerToken == null) {
            return false
        }

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .setOfferToken(offerToken)
            .build()

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        return result.responseCode == BillingClient.BillingResponseCode.OK
    }

    fun restoreSubscriptions() {
        if (!billingClient.isReady) return
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases.forEach(::handlePurchase)
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        if (!purchase.isAcknowledged) {
            val ack = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(ack) { /* handled asynchronously */ }
        }
        val tier = when {
            purchase.products.contains(PRODUCT_PRO_YEARLY) -> "yearly"
            purchase.products.contains(PRODUCT_PRO_MONTHLY) -> "monthly"
            else -> "yearly"
        }
        _state.value = _state.value.copy(activeTier = tier, statusMessage = "Callix Pro ($tier) verified via Google Play")
        onEntitlementUpdated(tier, "Callix Pro ($tier) active via Google Play")
    }

    fun release() {
        runCatching { billingClient.endConnection() }
    }

    companion object {
        const val PRODUCT_PRO_MONTHLY = "callix_pro_monthly"
        const val PRODUCT_PRO_YEARLY = "callix_pro_yearly"
    }
}
