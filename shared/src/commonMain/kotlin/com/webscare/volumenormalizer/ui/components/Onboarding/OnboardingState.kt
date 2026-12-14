package com.webscare.volumenormalizer.ui.components.Onboarding



import com.russhwolf.settings.Settings

private const val KEY_ONBOARDING_SEEN = "onboarding_seen"

/** Remembers on the device whether the intro slides were already shown. */
object OnboardingState {

    private val settings = Settings()

    var seen: Boolean
        get() = settings.getBoolean(KEY_ONBOARDING_SEEN, false)
        set(value) = settings.putBoolean(KEY_ONBOARDING_SEEN, value)
}