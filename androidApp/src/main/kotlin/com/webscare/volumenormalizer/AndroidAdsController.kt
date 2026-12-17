package com.webscare.volumenormalizer

import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.webscare.ads.WebsCareAds

class AndroidAdsController(private val activity: ComponentActivity) : AdsController {

    override fun runSplashAd(onFinished: () -> Unit) {
        Log.d("VN_ADS", "splash: checkConsent start")
        WebsCareAds.checkConsent(activity) {
            Log.d("VN_ADS", "splash: consent done, loading app open")
            WebsCareAds.loadAndShowAppOpen(
                activity = activity,
                placement = "splash_app_open",
                timeoutMs = 4_000L
            ) {
                Log.d("VN_ADS", "splash: app open callback (shown, failed or timed out)")
                onFinished()
            }
        }
    }

    override fun showExportInterstitial(onFinished: () -> Unit) {
        WebsCareAds.showInterstitial(activity, "export_interstitial") { onFinished() }
    }

    override fun suppressNextReturnAppOpen() {
        WebsCareAds.suppressNextReturnAppOpen()
    }

    override fun showRewardedUnlock(onRewarded: () -> Unit, onUnavailable: () -> Unit) {
        showRewardedAd(onRewarded, onUnavailable)
    }

    // Library ka rewarded call. Reward SIRF onRewarded se milta hai.
    private fun showRewardedAd(onRewarded: () -> Unit, onUnavailable: () -> Unit) {
        var rewarded = false
        WebsCareAds.showRewarded(
            activity = activity,
            placement = "unlock_rewarded",
            onRewarded = { _, _ ->
                rewarded = true
                onRewarded()
            },
            onDismissed = {
                if (!rewarded) onUnavailable()
            },
            onNotReady = {
                onUnavailable()
            }
        )
    }

    override fun isPrivacyOptionsRequired(): Boolean = WebsCareAds.isPrivacyOptionsRequired()

    override fun showPrivacyOptions() {
        // TODO: library ka asli "privacy options form kholne" wala function yahan lagana hai.
        // Jab lag jaye to us se pehle WebsCareAds.suppressNextReturnAppOpen() bhi call karna.
    }

    @Composable
    override fun NativeAd(placement: String, modifier: Modifier) {
        AndroidView(
            factory = { ctx ->
                FrameLayout(ctx).also { container ->
                    container.layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    WebsCareAds.loadNative(activity, container, placement)
                }
            },
            modifier = modifier
        )
    }

    @Composable
    override fun HomeBanner(modifier: Modifier) {
        AndroidView(
            factory = { ctx ->
                FrameLayout(ctx).also { container ->
                    container.layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    // Adaptive banner ko container ki width chahiye, isliye layout ke baad load karo
                    var loaded = false
                    container.addOnLayoutChangeListener(object : View.OnLayoutChangeListener {
                        override fun onLayoutChange(
                            v: View, left: Int, top: Int, right: Int, bottom: Int,
                            oldLeft: Int, oldTop: Int, oldRight: Int, oldBottom: Int
                        ) {
                            if (!loaded && right - left > 0) {
                                loaded = true
                                v.removeOnLayoutChangeListener(this)
                                Log.d("VN_ADS", "banner: loading home_banner, width=${right - left}, height=${bottom - top}")
                                WebsCareAds.loadBanner(activity, container, "home_banner")
                            }
                        }
                    })
                }
            },
            modifier = modifier
        )
    }
}