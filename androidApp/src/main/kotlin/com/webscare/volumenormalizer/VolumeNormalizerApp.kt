package com.webscare.volumenormalizer

import android.app.Application
import com.webscare.ads.WebsCareAds
import com.webscare.ads.admob.AdMobAdapter
import volume.normalizer.BuildConfig

class VolumeNormalizerApp : Application() {

    override fun onCreate() {
        super.onCreate()

        // 1. WebsCareAds initialize karein
        WebsCareAds.init(
            application = this,
            adapters = listOf(AdMobAdapter()),
            isDebug = BuildConfig.DEBUG
        ) {
            // Subscription abhi implement nahi hui, isliye premium = false
            premiumCheck = { false }
        }

        // 2. Background se wapas aane par App Open Ad (30s+ baad)
        WebsCareAds.enableAutoAppOpen(
            placement = "return_app_open",
            minBackgroundSeconds = 30
        )


        WebsCareAds.setReturnAppOpenEligibility { _ ->
            AdEligibilityTracker.isEligibleForReturnAd
        }
    }
}