package com.webscare.volumenormalizer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

/**
 * App.kt (commonMain) sirf is interface se baat karti hai.
 * Asli ads ka code androidApp mein AndroidAdsController mein hai.
 */
interface AdsController {
    /** Consent ke baad splash_app_open dikhata hai; ad ho ya na ho, aakhir mein onFinished chalta hai. */
    fun runSplashAd(onFinished: () -> Unit)

    /** export_interstitial dikhata hai; ad ho ya na ho, aakhir mein onFinished chalta hai. */
    fun showExportInterstitial(onFinished: () -> Unit)

    /** File picker / save picker / share sheet kholne se pehle call karo. */
    fun suppressNextReturnAppOpen()

    /**
     * unlock_rewarded: rewarded ad dikhata hai. Reward SIRF onRewarded se milta hai.
     * Ad na aaye / reward ke baghair band ho to onUnavailable chalta hai (feature locked rehta hai).
     */
    fun showRewardedUnlock(onRewarded: () -> Unit, onUnavailable: () -> Unit)

    /** Settings mein "Privacy options" row tab dikhani hai jab ye true ho. */
    fun isPrivacyOptionsRequired(): Boolean

    /** Privacy options / consent form dobara kholta hai. */
    fun showPrivacyOptions()

    /**
     * Native ad (saved_native, myfiles_native). Ad na aaye to jagah collapse ho jati hai
     * (height wrap-content hai, isliye khali container ki height 0 rehti hai).
     */
    @Composable
    fun NativeAd(placement: String, modifier: Modifier)

    /** home_banner ki jagah (Home screen ke neeche). */
    @Composable
    fun HomeBanner(modifier: Modifier)
}

/** Ads na hon (jaise iOS ya preview) to ye chalta hai: kuch nahi dikhata, seedha aage barhta hai. */
object NoOpAdsController : AdsController {
    override fun runSplashAd(onFinished: () -> Unit) = onFinished()
    override fun showExportInterstitial(onFinished: () -> Unit) = onFinished()
    override fun suppressNextReturnAppOpen() = Unit
    override fun showRewardedUnlock(onRewarded: () -> Unit, onUnavailable: () -> Unit) = onUnavailable()
    override fun isPrivacyOptionsRequired(): Boolean = false
    override fun showPrivacyOptions() = Unit

    @Composable
    override fun NativeAd(placement: String, modifier: Modifier) = Unit

    @Composable
    override fun HomeBanner(modifier: Modifier) = Unit
}

val LocalAdsController = staticCompositionLocalOf<AdsController> { NoOpAdsController }

/** App.kt screen badalne par isay update karti hai; Application class return_app_open ke liye isay padhti hai. */
object AdEligibilityTracker {
    var isEligibleForReturnAd: Boolean = true
}