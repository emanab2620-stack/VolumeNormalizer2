package com.webscare.volumenormalizer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.webscare.volumenormalizer.theme.AppColors

// The chevron glyph is drawn about 8dp inside its 24dp icon box. In the large header the back
// button is pulled left by this amount, so the visible arrow sits exactly above the first letter
// of the title. If the arrow looks a little too far left or right, change this value.
private val LargeHeaderBackInset = 8.dp

/**
 * Prototype .icon-btn: 48x48 round, no background, Raised colour while pressed.
 * Icons inside are 24dp.
 */
@Composable
fun AppIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = AppColors.Text
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (pressed) AppColors.Raised else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
    }
}

/**
 * Header of every inner screen (prototype: .top with a back icon-btn, .t-title and an optional
 * .t-label muted subtitle such as the file name). Pass title = null for a header with only the
 * back button, like the Editor.
 *
 * Prototype padding is 40 / 8 / 4 with min-height 96. The 40 is the phone status bar drawn inside
 * the mock-up, so here it comes from statusBarsPadding(); the rest is 2 + 48 button + 6.
 */
@Composable
fun AppHeader(
    title: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconButton(
            icon = AppIcons.ChevronLeft,
            contentDescription = "Back",
            onClick = onBack
        )

        if (title != null) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = AppColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }

        trailing?.invoke()
    }
}

/**
 * Header with a large title (prototype .appbar): the back button on its own row and the title
 * (24/32) under it, with 8dp sides, 12dp of text padding and no space below. Used by My files and
 * Settings.
 *
 * The back arrow and the title share the same left edge: the button is pulled left by
 * [LargeHeaderBackInset] so the visible arrow lines up with the first letter of the title.
 */
@Composable
fun AppLargeHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 8.dp, end = 8.dp)
    ) {
        AppIconButton(
            icon = AppIcons.ChevronLeft,
            contentDescription = "Back",
            onClick = onBack,
            modifier = Modifier.offset(x = -LargeHeaderBackInset)
        )
        Text(
            text = title,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.titleLarge,
            color = AppColors.Text
        )
    }
}

/**
 * Home header: 5-bar logo, "Volume Normalizer", then My files and Settings icon buttons.
 * Prototype: padding-left 20, logo 22x20 with 8 margin, gap 4.
 */
@Composable
fun HomeHeader(
    onMyFiles: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 8.dp, top = 2.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LogoBars(color = AppColors.Accent)
        Spacer(Modifier.width(8.dp))

        Text(
            text = "Volume Normalizer",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            color = AppColors.Text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        AppIconButton(AppIcons.Folder, "My files", onMyFiles)
        AppIconButton(AppIcons.Settings, "Settings", onSettings)
    }
}

/** The five rounded bars, drawn from the prototype's 34x32 viewBox into a 22x20 box. */
@Composable
private fun LogoBars(color: Color) {
    Canvas(modifier = Modifier.size(width = 22.dp, height = 20.dp)) {
        // SVG "meet": uniform scale, centred.
        val scale = minOf(size.width / 34f, size.height / 32f)
        val dx = (size.width - 34f * scale) / 2f
        val dy = (size.height - 32f * scale) / 2f

        // x, y, height of each bar; width 4 and corner radius 2 in viewBox units.
        val bars = listOf(
            Triple(0f, 11f, 10f),
            Triple(7.5f, 5f, 22f),
            Triple(15f, 0f, 32f),
            Triple(22.5f, 5f, 22f),
            Triple(30f, 11f, 10f)
        )
        bars.forEach { (x, y, h) ->
            drawRoundRect(
                color = color,
                topLeft = Offset(dx + x * scale, dy + y * scale),
                size = Size(4f * scale, h * scale),
                cornerRadius = CornerRadius(2f * scale, 2f * scale)
            )
        }
    }
}