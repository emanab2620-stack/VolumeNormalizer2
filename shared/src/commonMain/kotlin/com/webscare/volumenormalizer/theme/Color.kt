package com.webscare.volumenormalizer.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color


object AppColors {
    /** Set by AppTheme. */
    var isDark by mutableStateOf(false)
        internal set

    private fun pick(light: Long, dark: Long): Color = Color(if (isDark) dark else light)

    // Page and surfaces            light         dark
    val Background: Color get() = pick(0xFFF5F6F1, 0xFF0C1112)   // --bg
    val Surface: Color get() = pick(0xFFFFFFFF, 0xFF151C1D)      // --surface
    val Raised: Color get() = pick(0xFFECEEE7, 0xFF222B2C)       // --raised
    val Line: Color get() = pick(0xFFE2E5DC, 0xFF25302F)         // --line
    val Track: Color get() = pick(0xFFDCE0D5, 0xFF2C3637)        // --track
    val Grab: Color get() = pick(0xFFC9CFC6, 0xFF3A4647)         // --grab (sheet handle)
    val Scrim: Color get() = pick(0x52111819, 0x99000000)        // --scrim (.32 / .6 alpha)

    // Text
    val Text: Color get() = pick(0xFF111819, 0xFFF2F5F4)         // --text
    val Muted: Color get() = pick(0xFF5E6A6B, 0xFF9BA5A6)        // --muted


    val Accent: Color get() = pick(0xFF56701A, 0xFFD8EE8C)       // --accent / --lime
    val AccentFill: Color get() = pick(0xFFCBE86F, 0xFFD8EE8C)   // --accent-fill
    val OnAccent: Color get() = pick(0xFF111819, 0xFF0C1112)     // --on-accent / --on-lime

    // Dialog card: Surface in light, Raised in dark (.dialog / .screen.day .dialog)
    val DialogFill: Color get() = pick(0xFFFFFFFF, 0xFF222B2C)

    // Status
    val Danger: Color get() = pick(0xFFC8382B, 0xFFFF7A6E)       // --danger

    // Tool colours (round tool buttons on Home: Boost, Balance, Batch/Equalize)
    val ToolBoost: Color get() = pick(0xFF0B7FC0, 0xFF26B6FF)
    val ToolBalance: Color get() = pick(0xFFC1620A, 0xFFFF9A26)
    val ToolPurple: Color get() = pick(0xFF7E3FD9, 0xFFA45AFF)


    val DialInner: Color get() = pick(0xFFEEF0EA, 0xFF1B2324)

    val TintGlow: Color get() = pick(0x66CBE86F, 0x33D8EE8C)
}