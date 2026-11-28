package com.neurallite.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.neurallite.app.ui.theme.NeuralliteColors
import com.neurallite.app.ui.theme.NeuralliteMono
import com.neurallite.app.ui.theme.NeuralliteSpace

enum class StatusTone {
    NEUTRAL,
    EMERALD,
    AMBER,
    ROSE
}

@Composable
fun ObsidianSurfaceCard(
    modifier: Modifier = Modifier,
    containerColor: Color = NeuralliteColors.surfaceLevel1,
    borderColor: Color = NeuralliteColors.borderHairline,
    shape: Shape = MaterialTheme.shapes.large,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    modifier: Modifier = Modifier,
    tone: StatusTone = StatusTone.NEUTRAL,
    icon: ImageVector? = null,
    showDot: Boolean = false,
) {
    val (bg, border, fg) = when (tone) {
        StatusTone.NEUTRAL -> Triple(
            NeuralliteColors.surfaceLevel2,
            NeuralliteColors.borderHairline,
            NeuralliteColors.textSecondary
        )
        StatusTone.EMERALD -> Triple(
            NeuralliteColors.emeraldContainer,
            NeuralliteColors.emeraldBorder,
            NeuralliteColors.emerald
        )
        StatusTone.AMBER -> Triple(
            NeuralliteColors.amberContainer,
            NeuralliteColors.amberBorder,
            NeuralliteColors.amber
        )
        StatusTone.ROSE -> Triple(
            NeuralliteColors.roseContainer,
            NeuralliteColors.roseBorder,
            NeuralliteColors.rose
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(fg)
                )
            }
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ObsidianTopBar(
    hardwareTier: Int?,
    hubTitle: String,
    isChatHub: Boolean,
    activeModelName: String?,
    showClearChat: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenHardware: () -> Unit,
    onOpenConfig: () -> Unit,
    onModelSelectorClick: () -> Unit,
    onClearChatClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NeuralliteColors.surfaceLevel1)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = NeuralliteSpace.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = "Open navigation drawer",
                    tint = NeuralliteColors.textPrimary,
                )
            }

            if (isChatHub) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = NeuralliteSpace.xs),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val hasModel = activeModelName != null
                    Surface(
                        onClick = onModelSelectorClick,
                        shape = RoundedCornerShape(20.dp),
                        color = NeuralliteColors.surfaceLevel2,
                        border = BorderStroke(
                            1.dp,
                            if (hasModel) NeuralliteColors.emeraldBorder else NeuralliteColors.borderStrong
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (hasModel) NeuralliteColors.emerald else NeuralliteColors.textMuted
                                    )
                            )
                            Text(
                                text = activeModelName ?: "Select Model",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeuralliteColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = "Switch model",
                                tint = NeuralliteColors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = hubTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = NeuralliteColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = NeuralliteSpace.sm)
                )
            }

            // Hardware tier shortcut pill (opens Drawer directly to Hardware)
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenHardware)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (hardwareTier != null) NeuralliteColors.emeraldContainer else NeuralliteColors.surfaceLevel2,
                    border = BorderStroke(
                        1.dp,
                        if (hardwareTier != null) NeuralliteColors.emeraldBorder else NeuralliteColors.borderHairline
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Memory,
                            contentDescription = "Hardware status",
                            tint = if (hardwareTier != null) NeuralliteColors.emerald else NeuralliteColors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = hardwareTier?.let { "T$it" } ?: "HW",
                            style = NeuralliteMono.monoLabel,
                            color = if (hardwareTier != null) NeuralliteColors.emerald else NeuralliteColors.textSecondary,
                        )
                    }
                }
            }

            if (isChatHub && showClearChat) {
                IconButton(
                    onClick = onClearChatClick,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = "Clear chat",
                        tint = NeuralliteColors.textSecondary,
                    )
                }
            }

            IconButton(
                onClick = onOpenConfig,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Open configuration",
                    tint = NeuralliteColors.textPrimary,
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = NeuralliteColors.borderHairline)
    }
}
