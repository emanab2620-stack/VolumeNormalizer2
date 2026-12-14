package com.webscare.volumenormalizer

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.webscare.ads.WebsCareAds

class AndroidAdsController(private val activity: ComponentActivity) : AdsController {

    override fun runSplashAd(onFinished: () -> Unit) {
        WebsCareAds.checkConsent(activity) {
            WebsCareAds.loadAndShowAppOpen(
                activity = activity,
                placement = "splash_app_open",
                timeoutMs = 4_000L
            ) {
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
                    WebsCareAds.loadBanner(activity, container, "home_banner")
                }
            },
            modifier = modifier
        )
    }
}