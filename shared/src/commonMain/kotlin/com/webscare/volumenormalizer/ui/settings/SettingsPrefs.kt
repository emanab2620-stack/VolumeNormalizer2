
package com.webscare.volumenormalizer.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.russhwolf.settings.Settings
import com.webscare.volumenormalizer.platform.SaveFolder

object SettingsPrefs {

    private const val KEY_APPEARANCE = "appearance"
    private const val KEY_BIT_DEPTH = "bit_depth"
    private const val KEY_EXPORT_BITRATE = "export_bitrate"
    private const val KEY_PEAK_PROTECTION = "peak_protection"
    private const val KEY_FOLDER_URI = "save_folder_uri"
    private const val KEY_FOLDER_LABEL = "save_folder_label"
    private const val KEY_INTRO_SEEN = "intro_seen"

    private val store: Settings by lazy { Settings() }

    private var appearanceState by mutableStateOf(readAppearance())
    private var bitDepthState by mutableStateOf(store.getInt(KEY_BIT_DEPTH, 16))
    private var exportBitrateState by mutableStateOf(
        store.getInt(KEY_EXPORT_BITRATE, 192)
    )
    private var peakProtectionState by mutableStateOf(
        store.getBoolean(KEY_PEAK_PROTECTION, true)
    )
    private var saveFolderState by mutableStateOf(readSaveFolder())
    private var introSeenState by mutableStateOf(
        store.getBoolean(KEY_INTRO_SEEN, false)
    )

    var appearance: AppearanceOption
        get() = appearanceState
        set(value) {
            appearanceState = value
            store.putString(KEY_APPEARANCE, value.name)
        }

    var bitDepth: Int
        get() = bitDepthState
        set(value) {
            if (value != 16 && value != 24) return
            bitDepthState = value
            store.putInt(KEY_BIT_DEPTH, value)
        }

    var exportBitrateKbps: Int
        get() = exportBitrateState
        set(value) {
            if (value !in listOf(128, 192, 256, 320)) return
            exportBitrateState = value
            store.putInt(KEY_EXPORT_BITRATE, value)
        }

    var peakProtection: Boolean
        get() = peakProtectionState
        set(value) {
            peakProtectionState = value
            store.putBoolean(KEY_PEAK_PROTECTION, value)
        }

    var saveFolder: SaveFolder?
        get() = saveFolderState
        set(value) {
            saveFolderState = value
            if (value == null) {
                store.remove(KEY_FOLDER_URI)
                store.remove(KEY_FOLDER_LABEL)
            } else {
                store.putString(KEY_FOLDER_URI, value.uri)
                store.putString(KEY_FOLDER_LABEL, value.label)
            }
        }

    var introSeen: Boolean
        get() = introSeenState
        set(value) {
            introSeenState = value
            store.putBoolean(KEY_INTRO_SEEN, value)
        }

    private fun readAppearance(): AppearanceOption {
        val saved = store.getStringOrNull(KEY_APPEARANCE)
        return AppearanceOption.entries.firstOrNull { it.name == saved }
            ?: AppearanceOption.Light
    }

    private fun readSaveFolder(): SaveFolder? {
        val uri = store.getStringOrNull(KEY_FOLDER_URI) ?: return null
        return SaveFolder(
            uri = uri,
            label = store.getString(KEY_FOLDER_LABEL, uri)
        )
    }
}
