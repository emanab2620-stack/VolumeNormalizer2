package com.webscare.volumenormalizer.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import volumenormalizer.shared.generated.resources.Res
import volumenormalizer.shared.generated.resources.manrope_bold
import volumenormalizer.shared.generated.resources.manrope_extrabold
import volumenormalizer.shared.generated.resources.manrope_medium
import volumenormalizer.shared.generated.resources.manrope_regular
import volumenormalizer.shared.generated.resources.manrope_semibold

@Composable
fun appFontFamily(): FontFamily = FontFamily(
    Font(Res.font.manrope_regular, FontWeight.Normal),
    Font(Res.font.manrope_medium, FontWeight.Medium),
    Font(Res.font.manrope_semibold, FontWeight.SemiBold),
    Font(Res.font.manrope_bold, FontWeight.Bold),
    Font(Res.font.manrope_extrabold, FontWeight.ExtraBold)
)

private val CssLineHeight = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

@Composable
fun appTypography(): Typography {
    val family = appFontFamily()

    fun style(size: Int, line: Int, weight: FontWeight, spacing: Double = 0.0) = TextStyle(
        fontFamily = family,
        fontSize = size.sp,
        lineHeight = line.sp,
        fontWeight = weight,
        letterSpacing = spacing.sp,
        lineHeightStyle = CssLineHeight
    )

    val readout = style(36, 44, FontWeight.Bold, -0.72)      // -0.02em of 36
    val display = style(32, 38, FontWeight.ExtraBold, -0.64) // -0.02em of 32
    val titleL = style(24, 32, FontWeight.Bold, -0.24)       // -0.01em of 24
    val title = style(18, 24, FontWeight.Bold)
    val body = style(15, 22, FontWeight.Medium)
    val label = style(14, 20, FontWeight.SemiBold)
    val caption = style(12, 16, FontWeight.SemiBold)

    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = family),
        displayMedium = readout,
        displaySmall = display,
        headlineLarge = base.headlineLarge.copy(fontFamily = family),
        headlineMedium = base.headlineMedium.copy(fontFamily = family),
        headlineSmall = base.headlineSmall.copy(fontFamily = family),
        titleLarge = titleL,
        titleMedium = title,
        titleSmall = label,
        bodyLarge = body,
        bodyMedium = body,
        bodySmall = caption,
        labelLarge = label,
        labelMedium = caption,
        labelSmall = caption
    )
}

/** The small unit text next to a big readout, e.g. the "LUFS" after "-14". */
val Typography.readoutUnit: TextStyle
    get() = titleMedium.copy(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold)