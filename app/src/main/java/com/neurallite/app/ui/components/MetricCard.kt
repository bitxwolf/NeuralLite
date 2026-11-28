package com.neurallite.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.neurallite.app.ui.theme.NeuralliteColors
import com.neurallite.app.ui.theme.NeuralliteMono
import com.neurallite.app.ui.theme.NeuralliteSpace

/**
 * Compact hairline-bordered metric card with sans label and monospace telemetry value.
 */
@Composable
fun MetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    valueColor: Color = NeuralliteColors.textPrimary,
    maxValueLines: Int = 1,
) {
    ObsidianSurfaceCard(
        modifier = modifier,
        containerColor = NeuralliteColors.surfaceLevel1,
        borderColor = NeuralliteColors.borderHairline,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(NeuralliteSpace.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = NeuralliteColors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(NeuralliteSpace.sm))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = NeuralliteColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(NeuralliteSpace.sm))

            val isLongValue = value.length > 10 || maxValueLines > 1
            Text(
                text = value,
                style = if (isLongValue) NeuralliteMono.monoMedium else NeuralliteMono.monoLarge,
                color = valueColor,
                maxLines = maxValueLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
