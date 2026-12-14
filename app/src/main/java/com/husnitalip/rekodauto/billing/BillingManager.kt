package com.husnitalip.rekodauto.billing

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
import com.husnitalip.rekodauto.BuildConfig
import com.husnitalip.rekodauto.data.repo.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

data class ProProduct(
    val id: String,
    val title: String,
    val price: String,
    val isSubscription: Boolean,
    val details: ProductDetails,
)

/**
 * Google Play Billing wrapper.
 *
 * Create these products in Play Console → Monetize:
 *  - Subscription  id [SUB_MONTHLY]  (base plan "monthly", RM2.45)
 *  - Subscription  id [SUB_YEARLY]   (base plan "yearly", RM19.95)
 *  - One-time      id [LIFETIME]     (purchase option "lifetime", RM39.95)
 */
@Singleton
class BillingManager @Inject constructor(
    @ApplicationContext context: Context,
    private val settings: SettingsRepository,
) : PurchasesUpdatedListener {

    companion object {
        const val SUB_MONTHLY = "rekodauto_pro_monthly"
        const val SUB_YEARLY = "rekodauto_pro_yearly"
        const val LIFETIME = "rekodauto_pro_lifetime"
        private val PRO_IDS = setOf(SUB_MONTHLY, SUB_YEARLY, LIFETIME)
        private const val TAG = "Billing"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val client = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    private val _products = MutableStateFlow<List<ProProduct>>(emptyList())
    val products: StateFlow<List<ProProduct>> = _products.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    /** True when the user owns Pro (cached so it works offline). */
    val isPro: StateFlow<Boolean> = combine(settings.proCache, settings.debugPro) { cached, debug ->
        cached || (BuildConfig.DEBUG && debug)
    }.stateIn(scope, SharingStarted.Eagerly, false)

    fun connect() {
        if (client.isReady) { refresh(); return }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) refresh()
                else Log.w(TAG, "Billing setup failed: ${result.debugMessage}")
            }
            override fun onBillingServiceDisconnected() = Unit
        })
    }

    fun refresh() {
        queryProducts()
        queryOwned()
    }

    private fun queryProducts() {
        fun query(type: String, ids: List<String>, onDone: (List<ProductDetails>) -> Unit) {
            val params = QueryProductDetailsParams.newBuilder().setProductList(
                ids.map {
                    QueryProductDetailsParams.Product.newBuilder().setProductId(it).setProductType(type).build()
                },
            ).build()
            client.queryProductDetailsAsync(params) { result, details ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) onDone(details.productDetailsList)
                else onDone(emptyList())
            }
        }
        query(BillingClient.ProductType.SUBS, listOf(SUB_MONTHLY, SUB_YEARLY)) { subs ->
            query(BillingClient.ProductType.INAPP, listOf(LIFETIME)) { inapp ->
                val list = (subs + inapp).mapNotNull { it.toPro() }
                    .sortedBy { listOf(SUB_YEARLY, SUB_MONTHLY, LIFETIME).indexOf(it.id) }
                _products.value = list
            }
        }
    }

    private fun ProductDetails.toPro(): ProProduct? {
        val isSub = productType == BillingClient.ProductType.SUBS
        val price = if (isSub) {
            subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.lastOrNull()?.formattedPrice
        } else {
            oneTimePurchaseOfferDetails?.formattedPrice
        } ?: return null
        val label = when (productId) {
            SUB_MONTHLY -> "Monthly"
            SUB_YEARLY -> "Yearly"
            LIFETIME -> "Lifetime"
            else -> name
        }
        return ProProduct(productId, label, price, isSub, this)
    }

    private fun queryOwned() {
        val owned = mutableListOf<Purchase>()
        var pending = 2
        var ok = true
        fun done() {
            if (--pending > 0) return
            if (!ok) return // keep cached state when Play is unreachable
            owned.forEach { acknowledge(it) }
            val pro = owned.any { p -> p.purchaseState == Purchase.PurchaseState.PURCHASED && p.products.any { it in PRO_IDS } }
            scope.launch { settings.setProCache(pro) }
        }
        listOf(BillingClient.ProductType.SUBS, BillingClient.ProductType.INAPP).forEach { type ->
            client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(type).build()) { r, list ->
                if (r.responseCode == BillingClient.BillingResponseCode.OK) owned += list else ok = false
                scope.launch { done() }
            }
        }
    }

    fun launch(activity: Activity, product: ProProduct) {
        val builder = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(product.details)
        if (product.isSubscription) {
            val token = product.details.subscriptionOfferDetails?.firstOrNull()?.offerToken ?: return
            builder.setOfferToken(token)
        }
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(builder.build())).build()
        client.launchBillingFlow(activity, params)
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> purchases.orEmpty().forEach { p ->
                if (p.purchaseState == Purchase.PurchaseState.PURCHASED && p.products.any { it in PRO_IDS }) {
                    acknowledge(p)
                    scope.launch { settings.setProCache(true) }
                    _message.value = "Welcome to RekodAuto Pro!"
                } else if (p.purchaseState == Purchase.PurchaseState.PENDING) {
                    _message.value = "Payment pending — Pro unlocks once it completes."
                }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryOwned(); _message.value = "Pro restored."
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            else -> _message.value = "Purchase failed: ${result.debugMessage}"
        }
    }

    private fun acknowledge(p: Purchase) {
        if (p.purchaseState != Purchase.PurchaseState.PURCHASED || p.isAcknowledged) return
        client.acknowledgePurchase(
            AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build(),
        ) { r -> Log.d(TAG, "ack ${r.responseCode}") }
    }

    fun consumeMessage() { _message.value = null }
}
