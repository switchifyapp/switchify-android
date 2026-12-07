package com.enaboapps.switchify.backend.iap

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import com.enaboapps.switchify.BuildConfig
import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.utils.DeviceLockObserver
import com.enaboapps.switchify.service.utils.ServiceUtils
import com.enaboapps.switchify.service.window.MessageSeverity
import com.enaboapps.switchify.service.window.ServiceMessageHUD
import com.enaboapps.switchify.utils.LogEvent
import com.enaboapps.switchify.utils.Logger
import com.revenuecat.purchases.CustomerInfo
import com.revenuecat.purchases.Offerings
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration
import com.revenuecat.purchases.PurchasesError
import com.revenuecat.purchases.PurchasesErrorCode
import com.revenuecat.purchases.interfaces.ReceiveCustomerInfoCallback
import com.revenuecat.purchases.interfaces.ReceiveOfferingsCallback
import com.revenuecat.purchases.interfaces.UpdatedCustomerInfoListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * This object handles in-app purchases using RevenueCat.
 * It provides functionality for purchasing, restoring purchases,
 * and checking subscription status.
 */
object IAPHandler {
    private const val TAG = "IAPHandler"
    const val ENTITLEMENT = "pro"
    private var isRevenueCatInitialized = false

    // StateFlow for CustomerInfo - the single source of truth for subscription status
    private val _customerInfo = MutableStateFlow<CustomerInfo?>(null)
    val customerInfo: StateFlow<CustomerInfo?> = _customerInfo

    // StateFlow to observe purchase state changes
    private val _purchaseState = MutableStateFlow<PurchaseState>(PurchaseState.Initial)
    val purchaseState: StateFlow<PurchaseState> = _purchaseState

    // StateFlow to observe purchase capability changes
    private val _purchaseCapability =
        MutableStateFlow<PurchaseCapability>(PurchaseCapability.Unknown)
    val purchaseCapability: StateFlow<PurchaseCapability> = _purchaseCapability

    // Listener for real-time CustomerInfo updates
    private val customerInfoListener = UpdatedCustomerInfoListener { info ->
        Log.d(TAG, "CustomerInfo updated via listener")
        updateCustomerInfo(info)
    }

    /**
     * Represents different states of the purchase process
     */
    sealed class PurchaseState {
        object Initial : PurchaseState()
        object Success : PurchaseState()
        object Error : PurchaseState()
    }

    /**
     * Represents the capability to make purchases
     */
    sealed class PurchaseCapability {
        object Available : PurchaseCapability()
        object Unavailable : PurchaseCapability()
        object Restricted : PurchaseCapability()
        object Unknown : PurchaseCapability()
    }

    /**
     * The user's pro purchase status, as shown on the account screen
     */
    enum class ProStatus(@StringRes val messageRes: Int, val hasPro: Boolean) {
        Subscribed(R.string.pro_status_subscribed, true),
        Purchased(R.string.pro_status_purchased, true),
        NotPurchased(R.string.pro_status_not_purchased, false),
        Unavailable(R.string.pro_status_unavailable, false)
    }

    /**
     * Checks if the handler has been initialized
     *
     * @return true if initialized, false otherwise
     */
    private fun isConnectedToRevenueCat(): Boolean {
        if (!isRevenueCatInitialized) {
            Log.e(
                TAG,
                "IAPHandler must be connected to RevenueCat before use. Call connect() first."
            )
            Logger.log(
                LogEvent.IapLifecycle,
                data = mapOf(
                    "result" to "failure",
                    "reason" to "not_initialized",
                    "stage" to "precondition_check"
                )
            )
            return false
        }
        return true
    }

    /**
     * Updates CustomerInfo and derives pro status from it.
     * This is the single point where CustomerInfo changes are processed.
     */
    private fun updateCustomerInfo(info: CustomerInfo) {
        _customerInfo.value = info
        val hasPro = info.entitlements[ENTITLEMENT]?.isActive == true
        val isSubscribed = info.activeSubscriptions.isNotEmpty()

        Logger.log(
            LogEvent.ProCheckResult,
            data = mapOf(
                "result" to "success",
                "has_pro" to hasPro,
                "source" to when {
                    isSubscribed -> "subscription"
                    hasPro -> "purchase"
                    else -> "none"
                }
            )
        )

        _purchaseState.value = if (hasPro) PurchaseState.Success else PurchaseState.Initial
        Log.d(TAG, "Pro status updated: $hasPro")
    }

    /**
     * Checks if the user has pro entitlement based on current CustomerInfo.
     * Uses RevenueCat's cached CustomerInfo as the source of truth.
     *
     * @return True if user has active pro entitlement, false otherwise
     */
    fun isPro(): Boolean {
        return _customerInfo.value?.entitlements?.get(ENTITLEMENT)?.isActive == true
    }

    /**
     * Initializes the IAP handler.
     * This method should be called when the app starts.
     *
     * @param context The application context.
     * @param connectToRevenueCat Whether to connect to RevenueCat
     * @param debugLogsEnabled Enable debug logs for RevenueCat
     * @param onInitialized Callback to be called when initialization is complete
     */
    fun initialize(
        context: Context,
        connectToRevenueCat: Boolean = true,
        debugLogsEnabled: Boolean = BuildConfig.DEBUG,
        onInitialized: () -> Unit = {}
    ) {
        Logger.log(
            LogEvent.IapLifecycle,
            data = mapOf(
                "result" to "started",
                "stage" to "initialize",
                "connect_to_revenuecat" to connectToRevenueCat
            )
        )
        if (isRevenueCatInitialized) {
            Log.e(TAG, "IAPHandler is already initialized")
            Logger.log(
                LogEvent.IapLifecycle,
                data = mapOf(
                    "result" to "skipped",
                    "reason" to "already_initialized",
                    "stage" to "initialize"
                )
            )
            onInitialized()
            return
        }
        if (connectToRevenueCat) {
            connect(context, debugLogsEnabled) {
                onInitialized()
            }
        } else {
            onInitialized()
        }

        Log.d(TAG, "Initialized IAP handler")
        Logger.log(
            LogEvent.IapLifecycle,
            data = mapOf(
                "result" to "success",
                "stage" to "initialize",
                "connected" to isRevenueCatInitialized
            )
        )
    }

    /**
     * Initializes RevenueCat if needed. Safe to call multiple times.
     * Use this in paywall/purchase screens before doing any purchase operations.
     *
     * @param context The context to use for initialization
     * @param onInitialized Callback called when RevenueCat is ready
     */
    fun initIfNeeded(context: Context, onInitialized: () -> Unit = {}) {
        if (isRevenueCatInitialized) {
            onInitialized()
            return
        }

        Log.d(TAG, "Initializing RevenueCat on demand")
        connect(context, BuildConfig.DEBUG, onInitialized)
    }

    /**
     * Connects to RevenueCat
     *
     * @param context The application context
     * @param debugLogsEnabled Enable debug logs for RevenueCat
     * @param onInitialized Callback to be called when initialization is complete
     */
    fun connect(
        context: Context,
        debugLogsEnabled: Boolean = BuildConfig.DEBUG,
        onInitialized: () -> Unit = {}
    ) {
        Logger.log(
            LogEvent.IapLifecycle,
            data = mapOf(
                "result" to "started",
                "stage" to "connect",
                "debug_logs_enabled" to debugLogsEnabled
            )
        )
        if (isRevenueCatInitialized) {
            Log.e(TAG, "RevenueCat is already initialized")
            Logger.log(
                LogEvent.IapLifecycle,
                data = mapOf(
                    "result" to "skipped",
                    "reason" to "already_initialized",
                    "stage" to "connect"
                )
            )
            onInitialized()
            return
        }

        try {
            val config = PurchasesConfiguration.Builder(context, BuildConfig.REVENUECAT_PUBLIC_KEY)
                .apply {
                    diagnosticsEnabled(debugLogsEnabled)
                }
                .build()
            Purchases.configure(config)

            // Verify singleton is actually accessible after configuration
            // This prevents crashes in RevenueCat UI components on sideloaded apps
            try {
                val purchases = Purchases.sharedInstance
                // Attach listener for real-time CustomerInfo updates
                purchases.updatedCustomerInfoListener = customerInfoListener
                isRevenueCatInitialized = true
                refreshPurchaseStatus()
                checkPurchaseCapability()
                Logger.log(
                    LogEvent.IapLifecycle,
                    data = mapOf(
                        "result" to "success",
                        "stage" to "connect"
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "RevenueCat singleton not accessible after configuration: ${e.message}", e)
                _purchaseCapability.value = PurchaseCapability.Unavailable
                isRevenueCatInitialized = false
                Logger.log(
                    LogEvent.IapLifecycle,
                    data = mapOf(
                        "result" to "failure",
                        "reason" to "shared_instance_unavailable",
                        "stage" to "connect"
                    ),
                    throwable = e
                )
            }
            onInitialized()
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing RevenueCat: ${e.message}", e)
            // Mark as unavailable if initialization fails
            _purchaseCapability.value = PurchaseCapability.Unavailable
            isRevenueCatInitialized = false
            Logger.log(
                LogEvent.IapLifecycle,
                data = mapOf(
                    "result" to "failure",
                    "reason" to "configure_exception",
                    "stage" to "connect"
                ),
                throwable = e
            )
            onInitialized()
        }
    }

    /**
     * Refreshes the current purchase status from RevenueCat.
     * Safe to call frequently - RevenueCat handles caching (5 minute validity).
     *
     * @param completion The completion block to be called when the status is refreshed
     */
    fun refreshPurchaseStatus(completion: ((Boolean) -> Unit)? = null) {
        if (!isConnectedToRevenueCat()) {
            completion?.invoke(false)
            return
        }
        Logger.log(
            LogEvent.ProCheckResult,
            data = mapOf(
                "result" to "started"
            )
        )
        try {
            Purchases.sharedInstance.getCustomerInfo(
                object : ReceiveCustomerInfoCallback {
                    override fun onError(error: PurchasesError) {
                        Log.e(TAG, "Error refreshing status: ${error.message}")
                        Logger.log(
                            LogEvent.ProCheckResult,
                            data = mapOf(
                                "result" to "failure",
                                "reason" to "revenuecat_error",
                                "error_code" to error.code.name
                            )
                        )
                        _purchaseState.value = PurchaseState.Error
                        completion?.invoke(isPro())
                    }

                    override fun onReceived(customerInfo: CustomerInfo) {
                        updateCustomerInfo(customerInfo)
                        completion?.invoke(isPro())
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Exception refreshing purchase status: ${e.message}", e)
            Logger.log(
                LogEvent.ProCheckResult,
                data = mapOf(
                    "result" to "failure",
                    "reason" to "exception"
                ),
                throwable = e
            )
            _purchaseState.value = PurchaseState.Error
            completion?.invoke(isPro())
        }
    }

    /**
     * Runs a block of code if the user has purchased the pro version
     * If the user has not purchased the pro version, a pro feature message is shown and the user is redirected to the pro upgrade screen
     * If we are in direct boot mode, the block is run immediately
     *
     * @param context The application context
     * @param block The block of code to run if the user has purchased the pro version
     * @return The result of the block
     */
    fun runIfProPurchased(context: Context, block: () -> Unit): Boolean {
        if (!DeviceLockObserver(context).isUserUnlocked()) {
            block()
            return true
        }

        if (isPro()) {
            block()
            return true
        } else {
            ServiceMessageHUD.instance.showMessage(
                R.string.pro_feature_message,
                ServiceMessageHUD.MessageType.DISAPPEARING,
                severity = MessageSeverity.Info
            )
            ServiceUtils().openProUpgrade(context)
        }
        return false
    }

    /**
     * Gets the current status of the pro purchase
     */
    fun getProStatus(completion: (ProStatus) -> Unit) {
        if (!isConnectedToRevenueCat()) {
            Log.e(TAG, "Pro status requested before RevenueCat was connected")
            completion(ProStatus.Unavailable)
            return
        }
        try {
            Purchases.sharedInstance.getCustomerInfo(
                object : ReceiveCustomerInfoCallback {
                    override fun onError(error: PurchasesError) {
                        Log.e(TAG, "Error getting pro status: ${error.message}")
                        completion(ProStatus.Unavailable)
                    }

                    override fun onReceived(customerInfo: CustomerInfo) {
                        val hasPro = customerInfo.entitlements[ENTITLEMENT]?.isActive == true
                        val isSubscribed = customerInfo.activeSubscriptions.isNotEmpty()
                        completion(
                            when {
                                isSubscribed -> ProStatus.Subscribed
                                hasPro -> ProStatus.Purchased
                                else -> ProStatus.NotPurchased
                            }
                        )
                    }
                })
        } catch (e: Exception) {
            Log.e(TAG, "Exception getting pro status: ${e.message}", e)
            completion(ProStatus.Unavailable)
        }
    }

    /**
     * Checks if the user can make purchases
     *
     * @return True if purchases are available, false otherwise
     */
    fun canMakePurchases(): Boolean {
        return when (_purchaseCapability.value) {
            is PurchaseCapability.Available -> true
            else -> false
        }
    }

    /**
     * Gets the current purchase capability
     *
     * @return Current PurchaseCapability state
     */
    fun getCurrentPurchaseCapability(): PurchaseCapability {
        return _purchaseCapability.value
    }

    /**
     * Gets a human-readable reason for purchase unavailability
     *
     * @return String resource describing why purchases are unavailable, or null if available
     */
    @StringRes
    fun getPurchaseCapabilityReason(): Int? {
        return when (_purchaseCapability.value) {
            is PurchaseCapability.Available -> null
            is PurchaseCapability.Unavailable -> R.string.purchase_capability_unavailable
            is PurchaseCapability.Restricted -> R.string.purchase_capability_restricted
            is PurchaseCapability.Unknown -> R.string.purchase_capability_unknown
        }
    }

    /**
     * Checks purchase capability by attempting to fetch offerings
     * This determines if billing is available and working
     */
    fun checkPurchaseCapability() {
        if (!isRevenueCatInitialized) {
            _purchaseCapability.value = PurchaseCapability.Unavailable
            Logger.log(
                LogEvent.PurchaseCapabilityChecked,
                data = mapOf(
                    "result" to "unavailable",
                    "reason" to "not_initialized"
                )
            )
            return
        }

        try {
            Purchases.sharedInstance.getOfferings(object : ReceiveOfferingsCallback {
                override fun onReceived(offerings: Offerings) {
                    if (offerings.all.isEmpty()) {
                        _purchaseCapability.value = PurchaseCapability.Unavailable
                        Log.w(TAG, "No offerings available - purchases unavailable")
                        Logger.log(
                            LogEvent.PurchaseCapabilityChecked,
                            data = mapOf(
                                "result" to "unavailable",
                                "reason" to "no_offerings"
                            )
                        )
                    } else {
                        _purchaseCapability.value = PurchaseCapability.Available
                        Log.d(TAG, "Purchase capability: Available")
                        Logger.log(
                            LogEvent.PurchaseCapabilityChecked,
                            data = mapOf(
                                "result" to "available",
                                "reason" to "offerings_available",
                                "offering_count" to offerings.all.size
                            )
                        )
                    }
                }

                override fun onError(error: PurchasesError) {
                    val capability = when (error.code) {
                        PurchasesErrorCode.PurchaseNotAllowedError -> {
                            Log.w(TAG, "Billing restricted: ${error.message}")
                            PurchaseCapability.Restricted
                        }

                        PurchasesErrorCode.ConfigurationError,
                        PurchasesErrorCode.UnsupportedError,
                        PurchasesErrorCode.StoreProblemError -> {
                            Log.w(TAG, "Billing unavailable: ${error.message}")
                            PurchaseCapability.Unavailable
                        }

                        PurchasesErrorCode.NetworkError,
                        PurchasesErrorCode.UnknownError -> {
                            Log.e(TAG, "Store/network error checking capability: ${error.message}")
                            PurchaseCapability.Unknown
                        }

                        else -> {
                            Log.e(TAG, "Error checking purchase capability: ${error.message}")
                            PurchaseCapability.Unknown
                        }
                    }
                    _purchaseCapability.value = capability
                    Logger.log(
                        LogEvent.PurchaseCapabilityChecked,
                        data = mapOf(
                            "result" to when (capability) {
                                is PurchaseCapability.Available -> "available"
                                is PurchaseCapability.Unavailable -> "unavailable"
                                is PurchaseCapability.Restricted -> "restricted"
                                is PurchaseCapability.Unknown -> "unknown"
                            },
                            "reason" to "offerings_error",
                            "error_code" to error.code.name
                        )
                    )
                }
            })
        } catch (e: Exception) {
            // Catch ProxyBillingActivity NPE and other exceptions that can occur
            // when the app is sideloaded or billing is not properly configured
            Log.e(TAG, "Exception checking purchase capability: ${e.message}", e)
            _purchaseCapability.value = PurchaseCapability.Unavailable
            Logger.log(
                LogEvent.PurchaseCapabilityChecked,
                data = mapOf(
                    "result" to "unavailable",
                    "reason" to "exception"
                ),
                throwable = e
            )
        }
    }
}
