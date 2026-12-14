package com.webscare.volumenormalizer.ui.components


import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.webscare.volumenormalizer.theme.AppColors
import com.webscare.volumenormalizer.theme.AppRadius

/**
 * Prototype .name-input: 56dp tall, 12dp corners, a 2dp Accent border, Surface fill, padding
 * 0 8 0 16 and 4dp between its parts. The text is 15 / semibold in the Text colour with an Accent
 * cursor. [suffix] is the muted file extension (e.g. ".mp3") and the clear button empties the field.
 */
@Composable
fun AppNameField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    clearDescription: String = "Clear file name"
) {
    val shape = RoundedCornerShape(AppRadius.Sm)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .background(AppColors.Surface)
            .border(2.dp, AppColors.Accent, shape)
            .padding(start = 16.dp, end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.Text
            ),
            cursorBrush = SolidColor(AppColors.Accent),
            modifier = Modifier.weight(1f)
        )

        if (suffix != null) {
            Text(
                text = suffix,
                style = MaterialTheme.typography.bodyLarge,
                color = AppColors.Muted
            )
        }

        // margin-right -8: the clear button sits against the border.
        Box(modifier = Modifier.offset(x = 8.dp)) {
            AppIconButton(
                icon = AppIcons.Close,
                contentDescription = clearDescription,
                onClick = { onValueChange("") },
                tint = AppColors.Muted
            )
        }
    }
}