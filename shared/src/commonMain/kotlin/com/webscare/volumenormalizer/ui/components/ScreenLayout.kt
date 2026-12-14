package com.webscare.volumenormalizer.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Prototype .body: the content area between the header and the footer. 20dp on the sides, 12dp
 * above, and 28dp between its sections. Give it Modifier.weight(1f) (and verticalScroll if the
 * content can be taller than the screen).
 */
@Composable
fun ScreenBody(
    modifier: Modifier = Modifier,
    spacing: Dp = 28.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content
    )
}

/**
 * Prototype .foot: the bottom area with the main button(s). 20dp on the sides, 16dp above, 28dp
 * below (more if the phone's navigation bar needs it) and 12dp between stacked buttons.
 */
@Composable
fun AppFooter(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = footerBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

/** Prototype .foot.two: two buttons side by side, each taking half. Use Modifier.weight(1f) on both. */
@Composable
fun AppFooterRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = footerBottomPadding()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun footerBottomPadding() =
    maxOf(28.dp, WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())