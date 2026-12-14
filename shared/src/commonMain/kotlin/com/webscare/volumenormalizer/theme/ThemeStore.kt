package com.webscare.volumenormalizer.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.russhwolf.settings.Settings
import com.webscare.volumenormalizer.ui.settings.AppearanceOption

private const val KEY_APPEARANCE = "appearance"

/**
 * Keeps the chosen appearance on the device (SharedPreferences on Android, NSUserDefaults on iOS),
 * so dark mode is still on after the app is closed and opened again.
 */
class ThemeStore(private val settings: Settings) {

    fun load(): AppearanceOption {
        val saved = settings.getStringOrNull(KEY_APPEARANCE)
        return AppearanceOption.entries.firstOrNull { it.name == saved } ?: AppearanceOption.Light
    }

    fun save(option: AppearanceOption) {
        settings.putString(KEY_APPEARANCE, option.name)
    }
}

@Composable
fun rememberThemeStore(): ThemeStore = remember { ThemeStore(Settings()) }