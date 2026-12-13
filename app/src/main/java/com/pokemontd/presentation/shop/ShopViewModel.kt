package com.pokemontd.presentation.shop

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.pokemontd.data.repository.LocalDataStore
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ShopViewModel @Inject constructor(
    private val billingClient: BillingClient,
    private val localDataStore: LocalDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShopUiState())
    val uiState = _uiState.asStateFlow()

    private val purchaseChannel = Channel<Purchase>(Channel.UNLIMITED)
    private var isBillingReady = false
    private var cachedProducts: List<ProductDetails> = emptyList()

    init {
        initializeBilling()
        loadOwnedItems()
        observePurchases()
    }

    private fun initializeBilling() {
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    isBillingReady = true
                    queryProducts()
                    queryPurchases()
                } else {
                    _uiState.update { it.copy(billingError = "Shop unavailable: ${billingResult.debugMessage}") }
                }
            }

            override fun onBillingServiceDisconnected() {
                isBillingReady = false
                // Attempt to reconnect
                initializeBilling()
            }
        })
    }

    private fun queryProducts() {
        val productIds = listOf(
            "skin_pikachu_santa",
            "skin_charizard_shiny",
            "theme_gen1_crt",
            "particle_sparkle",
            "bundle_starter"
        )

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                productIds.map { id ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(id)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                }
            )
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsList ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                cachedProducts = productDetailsList
                val products = productDetailsList.map { pd ->
                    ShopProduct(
                        id = pd.productId,
                        name = pd.name,
                        description = pd.description,
                        price = pd.oneTimePurchaseOfferDetails?.formattedPrice ?: "FREE",
                        type = pd.productType,
                        iconUrl = pd.iconUrl?.toString() ?: ""
                    )
                }
                _uiState.update { it.copy(products = products, isLoading = false) }
            } else {
                _uiState.update { it.copy(isLoading = false, billingError = "Failed to load shop") }
            }
        }
    }

    private fun queryPurchases() {
        if (!isBillingReady) return
        
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases.forEach { purchase ->
                    purchaseChannel.trySend(purchase)
                }
            }
        }
    }

    private fun loadOwnedItems() {
        viewModelScope.launch {
            val owned = localDataStore.getOwnedCosmetics()
            _uiState.update { it.copy(ownedItems = owned) }
        }
    }

    private fun observePurchases() {
        viewModelScope.launch {
            for (purchase in purchaseChannel) {
                viewModelScope.launch { handlePurchase(purchase) }
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        val productId = purchase.products.firstOrNull() ?: return
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            if (!purchase.isAcknowledged) {
                val params = com.android.billingclient.api.AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(params) { _ -> }
            }
            _uiState.update { it.copy(ownedItems = it.ownedItems + productId) }
            localDataStore.addOwnedCosmetic(productId)
        }
    }

    fun purchaseProduct(productId: String, activity: Activity) {
        if (!isBillingReady) {
            _uiState.update { it.copy(billingError = "Shop not ready - try again in a moment") }
            return
        }
        
        if (!isNetworkAvailable(activity)) {
            _uiState.update { it.copy(billingError = "Purchase requires internet connection") }
            return
        }

        val productDetails = cachedProducts.find { it.productId == productId } ?: return
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(productDetails)
                    .build())
            )
            .build()
        billingClient.launchBillingFlow(activity, params)
    }

    fun onProductClick(product: ShopProduct) {
        _uiState.update { it.copy(selectedProduct = product, showProductDetail = true) }
    }

    fun onCloseDetail() {
        _uiState.update { it.copy(selectedProduct = null, showProductDetail = false) }
    }

    fun onClose() {
        // Navigation handled by Activity
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

data class ShopUiState(
    val products: List<ShopProduct> = emptyList(),
    val ownedItems: Set<String> = emptySet(),
    val selectedProduct: ShopProduct? = null,
    val showProductDetail: Boolean = false,
    val isLoading: Boolean = true,
    val billingError: String? = null
)

data class ShopProduct(
    val id: String,
    val name: String,
    val description: String,
    val price: String,
    val type: String,
    val iconUrl: String
)