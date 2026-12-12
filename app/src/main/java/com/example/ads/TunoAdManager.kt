package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.BuildConfig
import com.startapp.sdk.ads.nativead.NativeAdDetails
import com.startapp.sdk.ads.nativead.NativeAdPreferences
import com.startapp.sdk.ads.nativead.StartAppNativeAd
import com.startapp.sdk.adsbase.Ad
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.StartAppSDK
import com.startapp.sdk.adsbase.adlisteners.AdDisplayListener
import com.startapp.sdk.adsbase.adlisteners.AdEventListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages Start.io SDK initialization, Banner readiness, Rewarded Video Ads (with
 * full-screen Automatic Interstitial fallback for high fill rate on new App IDs),
 * and Native Ads for the Tuno Home feed.
 *
 * Works seamlessly for direct/sideloaded APKs without requiring Google Play Store.
 * Debug builds automatically enable Start.io Test Ads for publisher account safety;
 * Release builds automatically serve live paying Start.io ads.
 */
object TunoAdManager {
    private const val TAG = "TunoAdManager"
    private const val START_IO_APP_ID = "211567541"
    private const val MAX_RETRY_ATTEMPTS = 3
    private const val RETRY_DELAY_MS = 5_000L

    private val mainHandler = Handler(Looper.getMainLooper())

    val isEmulator: Boolean by lazy { detectEmulator() }

    @Volatile
    private var isInitialized = false
    @Volatile
    private var isLoadingDownloadAd = false
    @Volatile
    private var isLoadingNative = false
    @Volatile
    private var downloadAdRetryCount = 0
    @Volatile
    private var nativeRetryCount = 0

    private var cachedDownloadAd: StartAppAd? = null
    private var cachedDownloadAdIsRewardedVideo = true
    private var activeNativeAdLoader: StartAppNativeAd? = null

    private val _isSdkInitialized = MutableStateFlow(false)
    val isSdkInitialized: StateFlow<Boolean> = _isSdkInitialized.asStateFlow()

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    private val _isRewardedLoading = MutableStateFlow(false)
    val isRewardedLoading: StateFlow<Boolean> = _isRewardedLoading.asStateFlow()

    private val _homeNativeAd = MutableStateFlow<NativeAdDetails?>(null)
    val homeNativeAd: StateFlow<NativeAdDetails?> = _homeNativeAd.asStateFlow()

    private fun detectEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        val hardware = Build.HARDWARE.lowercase()
        val product = Build.PRODUCT.lowercase()
        val brand = Build.BRAND.lowercase()
        val device = Build.DEVICE.lowercase()
        val board = Build.BOARD.lowercase()
        val manufacturer = Build.MANUFACTURER.lowercase()
        return fingerprint.startsWith("generic") ||
            fingerprint.contains("emulator") ||
            fingerprint.contains("cuttlefish") ||
            fingerprint.contains("vsoc") ||
            model.contains("emulator") ||
            model.contains("android sdk built for") ||
            model.contains("cuttlefish") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu") ||
            hardware.contains("cutf") ||
            hardware.contains("qemu") ||
            product.contains("sdk") ||
            product.contains("emulator") ||
            product.contains("cuttlefish") ||
            product.contains("cf_x86") ||
            product.contains("cf_arm") ||
            device.contains("vsoc") ||
            device.contains("emu64") ||
            board.contains("cutf") ||
            manufacturer.contains("genymotion") ||
            (brand.startsWith("generic") && device.startsWith("generic"))
    }

    fun initialize(context: Context) {
        if (isEmulator) return
        val appContext = context.applicationContext
        if (isInitialized) {
            refreshIfNeeded(appContext)
            return
        }
        isInitialized = true
        mainHandler.post {
            try {
                StartAppSDK.initParams(appContext, START_IO_APP_ID)
                    .setReturnAdsEnabled(false)
                    .setCallback {
                        mainHandler.post {
                            try {
                                StartAppSDK.setTestAdsEnabled(BuildConfig.DEBUG)
                                StartAppSDK.setUserConsent(
                                    appContext,
                                    "pas",
                                    System.currentTimeMillis(),
                                    true
                                )
                            } catch (e: Exception) {
                                Log.w(TAG, "Start.io post-init config warning: ${e.localizedMessage}")
                            }
                            _isSdkInitialized.value = true
                            preloadRewardedAd(appContext)
                            loadHomeNativeAd(appContext)
                        }
                    }
                    .init()
            } catch (e: Exception) {
                isInitialized = false
                Log.w(TAG, "Start.io initialization deferred: ${e.localizedMessage}")
            }
        }
    }

    fun refreshIfNeeded(context: Context) {
        if (isEmulator) return
        val appContext = context.applicationContext
        if (!isInitialized) {
            initialize(appContext)
            return
        }
        if (!_isSdkInitialized.value) return
        if (cachedDownloadAd == null && !isLoadingDownloadAd) {
            downloadAdRetryCount = 0
            preloadRewardedAd(appContext)
        }
        if (_homeNativeAd.value == null && !isLoadingNative) {
            nativeRetryCount = 0
            loadHomeNativeAd(appContext)
        }
    }

    fun preloadRewardedAd(context: Context) {
        if (isEmulator || !_isSdkInitialized.value) return
        val appContext = context.applicationContext
        mainHandler.post {
            if (cachedDownloadAd != null || isLoadingDownloadAd) return@post
            isLoadingDownloadAd = true
            _isRewardedLoading.value = true
            loadDownloadAdMode(appContext, StartAppAd.AdMode.REWARDED_VIDEO, allowInterstitialFallback = true)
        }
    }

    private fun loadDownloadAdMode(
        appContext: Context,
        mode: StartAppAd.AdMode,
        allowInterstitialFallback: Boolean
    ) {
        try {
            val adInstance = StartAppAd(appContext)
            adInstance.loadAd(
                mode,
                object : AdEventListener {
                    override fun onReceiveAd(ad: Ad) {
                        isLoadingDownloadAd = false
                        _isRewardedLoading.value = false
                        downloadAdRetryCount = 0
                        cachedDownloadAd = adInstance
                        cachedDownloadAdIsRewardedVideo = (mode == StartAppAd.AdMode.REWARDED_VIDEO)
                        _isRewardedReady.value = true
                        Log.i(TAG, "Start.io download ad loaded (mode=$mode)")
                    }

                    override fun onFailedToReceiveAd(ad: Ad?) {
                        Log.w(TAG, "Start.io $mode failed: ${ad?.errorMessage}")
                        if (allowInterstitialFallback && mode == StartAppAd.AdMode.REWARDED_VIDEO) {
                            // Fall back to Start.io Automatic Interstitial (much higher fill on new App IDs)
                            loadDownloadAdMode(
                                appContext,
                                StartAppAd.AdMode.AUTOMATIC,
                                allowInterstitialFallback = false
                            )
                            return
                        }
                        isLoadingDownloadAd = false
                        _isRewardedLoading.value = false
                        cachedDownloadAd = null
                        _isRewardedReady.value = false
                        if (downloadAdRetryCount < MAX_RETRY_ATTEMPTS) {
                            downloadAdRetryCount++
                            mainHandler.postDelayed({ preloadRewardedAd(appContext) }, RETRY_DELAY_MS)
                        }
                    }
                }
            )
        } catch (e: Exception) {
            isLoadingDownloadAd = false
            _isRewardedLoading.value = false
            Log.w(TAG, "Start.io download ad load error: ${e.localizedMessage}")
        }
    }

    fun loadHomeNativeAd(context: Context) {
        if (isEmulator || !_isSdkInitialized.value) return
        val appContext = context.applicationContext
        mainHandler.post {
            if (isLoadingNative) return@post
            isLoadingNative = true

            try {
                val nativeAd = StartAppNativeAd(appContext)
                activeNativeAdLoader = nativeAd
                val prefs = NativeAdPreferences()
                    .setAdsNumber(1)
                    .setAutoBitmapDownload(true)
                    .setPrimaryImageSize(2)

                nativeAd.loadAd(
                    prefs,
                    object : AdEventListener {
                        override fun onReceiveAd(ad: Ad) {
                            isLoadingNative = false
                            nativeRetryCount = 0
                            val details = nativeAd.nativeAds?.firstOrNull()
                            _homeNativeAd.value = details
                            Log.i(TAG, "Start.io Native ad loaded: ${details?.title}")
                        }

                        override fun onFailedToReceiveAd(ad: Ad?) {
                            isLoadingNative = false
                            Log.w(TAG, "Start.io Native ad failed: ${ad?.errorMessage}")
                            if (nativeRetryCount < MAX_RETRY_ATTEMPTS) {
                                nativeRetryCount++
                                mainHandler.postDelayed({ loadHomeNativeAd(appContext) }, RETRY_DELAY_MS)
                            }
                        }
                    }
                )
            } catch (e: Exception) {
                isLoadingNative = false
                Log.w(TAG, "Start.io Native load error: ${e.localizedMessage}")
            }
        }
    }

    /**
     * Shows a preloaded Start.io Rewarded Video (or Automatic Interstitial fallback) before
     * starting a song download. If no ad is filled (e.g., offline), invokes [onUnavailable]
     * gracefully so downloads are never blocked on a dead-end button.
     */
    fun showRewardedAdForDownload(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onDismissedWithoutReward: () -> Unit,
        onUnavailable: () -> Unit,
        onFinished: () -> Unit
    ) {
        mainHandler.post {
            val ad = cachedDownloadAd
            val isRewardedVideo = cachedDownloadAdIsRewardedVideo
            if (ad == null) {
                _isRewardedReady.value = false
                downloadAdRetryCount = 0
                preloadRewardedAd(activity.applicationContext)
                onUnavailable()
                onFinished()
                return@post
            }

            cachedDownloadAd = null
            _isRewardedReady.value = false
            var rewardGranted = false
            var finishedCalled = false

            fun grantRewardOnce() {
                if (!rewardGranted) {
                    rewardGranted = true
                    onRewardEarned()
                }
            }

            fun finishOnce() {
                if (!finishedCalled) {
                    finishedCalled = true
                    onFinished()
                }
            }

            if (isRewardedVideo) {
                ad.setVideoListener {
                    grantRewardOnce()
                }
            }

            val shown = ad.showAd(
                object : AdDisplayListener {
                    override fun adHidden(displayedAd: Ad) {
                        downloadAdRetryCount = 0
                        preloadRewardedAd(activity.applicationContext)
                        if (!isRewardedVideo) {
                            grantRewardOnce()
                        } else if (!rewardGranted) {
                            onDismissedWithoutReward()
                        }
                        finishOnce()
                    }

                    override fun adDisplayed(displayedAd: Ad) {
                        // Ad is now visible on screen
                    }

                    override fun adClicked(displayedAd: Ad) {
                        // User tapped advertiser CTA
                    }

                    override fun adNotDisplayed(displayedAd: Ad) {
                        Log.w(TAG, "Start.io download ad not displayed: ${displayedAd.errorMessage}")
                        downloadAdRetryCount = 0
                        preloadRewardedAd(activity.applicationContext)
                        if (!rewardGranted) {
                            onUnavailable()
                        }
                        finishOnce()
                    }
                }
            )

            if (!shown) {
                downloadAdRetryCount = 0
                preloadRewardedAd(activity.applicationContext)
                onUnavailable()
                finishOnce()
            }
        }
    }

    fun destroyNativeAd() {
        mainHandler.removeCallbacksAndMessages(null)
        activeNativeAdLoader = null
        _homeNativeAd.value = null
    }
}
