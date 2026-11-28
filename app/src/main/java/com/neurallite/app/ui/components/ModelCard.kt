package com.neurallite.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.neurallite.app.models.ModelInfo
import com.neurallite.app.models.ModelState
import com.neurallite.app.ui.theme.NeuralliteColors
import com.neurallite.app.ui.theme.NeuralliteMono
import com.neurallite.app.ui.theme.NeuralliteSpace

/**
 * Obsidian card displaying model metadata, compatibility pills, and state-driven actions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModelCard(
    model: ModelInfo,
    state: ModelState,
    isRecommended: Boolean,
    isRamWarning: Boolean,
    isAnyModelLoading: Boolean = false,
    onDownload: () -> Unit,
    onLoad: () -> Unit,
    onUnload: () -> Unit = {},
    onDelete: () -> Unit,
    onCancel: () -> Unit,
) {
    val isLoaded = state is ModelState.Loaded
    ObsidianSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = NeuralliteColors.surfaceLevel1,
        borderColor = if (isLoaded) NeuralliteColors.emeraldBorder else NeuralliteColors.borderHairline,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(modifier = Modifier.padding(NeuralliteSpace.lg)) {

            // ── Header: name + param size + Active/Best Match pill ─────────
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = model.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NeuralliteColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(NeuralliteSpace.sm))
                    Text(
                        text = model.parameterSize,
                        style = NeuralliteMono.monoSmall,
                        color = NeuralliteColors.textSecondary,
                    )
                }

                if (isLoaded) {
                    Spacer(modifier = Modifier.width(NeuralliteSpace.sm))
                    StatusPill(label = "Active", tone = StatusTone.EMERALD, showDot = true)
                } else if (isRecommended) {
                    Spacer(modifier = Modifier.width(NeuralliteSpace.sm))
                    StatusPill(label = "Best Match", tone = StatusTone.EMERALD)
                }
            }

            Spacer(modifier = Modifier.height(NeuralliteSpace.sm))

            // ── Quantization & non-blocking RAM warning badges ─────────────
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.sm),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = model.quantization,
                    style = NeuralliteMono.monoLabel,
                    color = NeuralliteColors.textPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(NeuralliteColors.surfaceLevel2)
                        .border(1.dp, NeuralliteColors.borderHairline, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )

                if (isRamWarning) {
                    StatusPill(
                        label = "Low RAM (%.1f GB req)".format(model.ramRequiredGB),
                        tone = StatusTone.AMBER,
                        icon = Icons.Default.Warning,
                    )
                }
            }

            Spacer(modifier = Modifier.height(NeuralliteSpace.md))

            // ── Monospace specs row: size · tok/s · context ────────────────
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.lg),
                verticalArrangement = Arrangement.spacedBy(NeuralliteSpace.sm),
            ) {
                ModelSpecItem(label = "Size", value = "%.1f GB".format(model.fileSizeGB))
                ModelSpecItem(label = "Speed", value = "${model.estimatedTokensPerSec} tok/s")
                ModelSpecItem(label = "Context", value = "${model.contextLength}")
            }

            // ── Tags ───────────────────────────────────────────────────────
            if (model.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    model.tags.forEach { tag ->
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = NeuralliteColors.textSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(NeuralliteColors.surfaceLevel2)
                                .border(1.dp, NeuralliteColors.borderHairline, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // ── State-dependent action area ────────────────────────────────
            AnimatedContent(
                targetState = state,
                contentKey = { it::class },
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "model_state_transition",
            ) { currentState ->
                when (currentState) {
                    is ModelState.NotDownloaded -> {
                        Button(
                            onClick = onDownload,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeuralliteColors.primary,
                                contentColor = NeuralliteColors.onPrimary,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    is ModelState.Downloading -> {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.sm),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val pct = (currentState.progress * 100).toInt()
                                Text(
                                    text = currentState.statusNote?.let { "$it ($pct%)" } ?: "$pct%",
                                    style = NeuralliteMono.monoSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = NeuralliteColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = onCancel,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text(
                                        "Cancel",
                                        color = NeuralliteColors.textSecondary,
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { currentState.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = NeuralliteColors.primary,
                                trackColor = NeuralliteColors.surfaceLevel3,
                            )
                        }
                    }

                    is ModelState.Downloaded -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Button(
                                onClick = onLoad,
                                enabled = !isAnyModelLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeuralliteColors.primary,
                                    contentColor = NeuralliteColors.onPrimary,
                                    disabledContainerColor = NeuralliteColors.surfaceLevel3,
                                    disabledContentColor = NeuralliteColors.textMuted,
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Text("Load Model", fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(modifier = Modifier.width(NeuralliteSpace.sm))
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete model",
                                    tint = NeuralliteColors.rose,
                                )
                            }
                        }
                    }

                    is ModelState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = NeuralliteColors.primary,
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Loading…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NeuralliteColors.textSecondary,
                            )
                        }
                    }

                    is ModelState.Loaded -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedButton(
                                onClick = onUnload,
                                border = BorderStroke(1.dp, NeuralliteColors.borderStrong),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = NeuralliteColors.surfaceLevel2,
                                    contentColor = NeuralliteColors.textPrimary,
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Text("Unload", fontWeight = FontWeight.Medium)
                            }
                            Spacer(modifier = Modifier.width(NeuralliteSpace.sm))
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete model",
                                    tint = NeuralliteColors.rose,
                                )
                            }
                        }
                    }

                    is ModelState.Error -> {
                        Column {
                            Text(
                                text = currentState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = NeuralliteColors.rose,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Button(
                                    onClick = onDownload,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeuralliteColors.roseContainer,
                                        contentColor = NeuralliteColors.rose,
                                    ),
                                    border = BorderStroke(1.dp, NeuralliteColors.roseBorder),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry", fontWeight = FontWeight.SemiBold)
                                }
                                Spacer(modifier = Modifier.width(NeuralliteSpace.sm))
                                IconButton(
                                    onClick = onDelete,
                                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete model",
                                        tint = NeuralliteColors.rose,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelSpecItem(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = NeuralliteColors.textMuted,
        )
        Text(
            text = value,
            style = NeuralliteMono.monoSmall,
            fontWeight = FontWeight.Medium,
            color = NeuralliteColors.textPrimary,
        )
    }
}
