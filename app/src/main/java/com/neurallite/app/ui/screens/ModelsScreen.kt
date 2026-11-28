package com.neurallite.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.neurallite.app.models.ModelCatalog
import com.neurallite.app.models.ModelInfo
import com.neurallite.app.models.ModelState
import com.neurallite.app.ui.components.ModelCard
import com.neurallite.app.ui.components.ObsidianSurfaceCard
import com.neurallite.app.ui.theme.NeuralliteColors
import com.neurallite.app.ui.theme.NeuralliteMono
import com.neurallite.app.ui.theme.NeuralliteSpace
import com.neurallite.app.viewmodel.NeuralliteViewModel

private enum class ModelFilter(val label: String) {
    ALL("All"),
    DOWNLOADED("Downloaded"),
    COMPATIBLE("Compatible"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModelsScreen(
    viewModel: NeuralliteViewModel,
    onOpenHardwareDrawer: () -> Unit = {},
) {
    val modelStates by viewModel.modelStates.collectAsState()
    val activeModelId by viewModel.activeModelId.collectAsState()
    val profile by viewModel.hardwareProfile.collectAsState()
    val storageInfo by viewModel.storageInfo.collectAsState()
    val modelError by viewModel.modelError.collectAsState()

    val tier = profile?.tier ?: 4
    val availRamGB = profile?.let { it.availRamBytes / 1_073_741_824.0 }

    var selectedFilter by rememberSaveable { mutableStateOf(ModelFilter.ALL) }

    val sortedModels = remember(tier) {
        ModelCatalog.models.sortedWith(
            compareByDescending<ModelInfo> { tier in it.recommendedForTiers }
                .thenBy { it.fileSizeGB }
        )
    }

    val filteredModels = remember(sortedModels, selectedFilter, modelStates, tier) {
        when (selectedFilter) {
            ModelFilter.ALL -> sortedModels
            ModelFilter.DOWNLOADED -> sortedModels.filter { model ->
                val st = modelStates[model.id]
                st is ModelState.Downloaded || st is ModelState.Loaded || st is ModelState.Loading
            }
            ModelFilter.COMPATIBLE -> sortedModels.filter { model ->
                tier in model.recommendedForTiers
            }
        }
    }

    val usedGB = storageInfo.first / 1_073_741_824.0
    val freeGB = storageInfo.second / 1_073_741_824.0
    val totalGB = usedGB + freeGB
    val usedFraction = if (totalGB > 0) (usedGB / totalGB).toFloat().coerceIn(0f, 1f) else 0f

    val isAnyModelLoading = modelStates.values.any { it is ModelState.Loading }

    var pendingSwitchModelId by rememberSaveable { mutableStateOf<String?>(null) }
    var showDeleteDialog by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeuralliteColors.canvas)
    ) {
        // ── Storage Summary ────────────────────────────────────────────────
        ObsidianSurfaceCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NeuralliteSpace.lg, vertical = NeuralliteSpace.md),
            containerColor = NeuralliteColors.surfaceLevel1,
            borderColor = NeuralliteColors.borderHairline,
        ) {
            Column(modifier = Modifier.padding(NeuralliteSpace.lg)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Model Storage",
                        style = MaterialTheme.typography.titleSmall,
                        color = NeuralliteColors.textPrimary,
                        modifier = Modifier.weight(0.45f),
                    )
                    Text(
                        text = "%.1f GB used · %.1f GB free".format(usedGB, freeGB),
                        style = NeuralliteMono.monoSmall,
                        color = NeuralliteColors.textSecondary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.55f),
                    )
                }
                Spacer(modifier = Modifier.height(NeuralliteSpace.sm))
                LinearProgressIndicator(
                    progress = { usedFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = NeuralliteColors.primary,
                    trackColor = NeuralliteColors.surfaceLevel3,
                )
            }
        }

        // ── Filter Chips ───────────────────────────────────────────────────
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NeuralliteSpace.lg)
                .padding(bottom = NeuralliteSpace.sm),
            horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.sm),
            verticalArrangement = Arrangement.spacedBy(NeuralliteSpace.sm),
        ) {
            ModelFilter.entries.forEach { filter ->
                val isSelected = selectedFilter == filter
                Surface(
                    onClick = { selectedFilter = filter },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) NeuralliteColors.primary else NeuralliteColors.surfaceLevel2,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) NeuralliteColors.primary else NeuralliteColors.borderHairline
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) NeuralliteColors.onPrimary else NeuralliteColors.textSecondary,
                        )
                    }
                }
            }
        }

        // ── Hardware Scan Prompt (clickable to Hardware Drawer) ────────────
        if (profile == null) {
            ObsidianSurfaceCard(
                onClick = onOpenHardwareDrawer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NeuralliteSpace.lg)
                    .padding(bottom = NeuralliteSpace.sm),
                containerColor = NeuralliteColors.surfaceLevel2,
                borderColor = NeuralliteColors.borderStrong,
                shape = MaterialTheme.shapes.medium,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = NeuralliteSpace.md, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = NeuralliteColors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(NeuralliteSpace.sm))
                    Text(
                        text = "Tap to run Hardware Scan for RAM & tier compatibility.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeuralliteColors.textSecondary,
                    )
                }
            }
        }

        // ── Native Load / Engine Error Banner ──────────────────────────────
        modelError?.let { errorMsg ->
            ObsidianSurfaceCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NeuralliteSpace.lg)
                    .padding(bottom = NeuralliteSpace.sm),
                containerColor = NeuralliteColors.roseContainer,
                borderColor = NeuralliteColors.roseBorder,
                shape = MaterialTheme.shapes.medium,
            ) {
                Row(
                    modifier = Modifier.padding(start = NeuralliteSpace.md, top = 4.dp, bottom = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = NeuralliteColors.rose,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { viewModel.clearModelError() },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss error",
                            tint = NeuralliteColors.rose,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // ── Model List or Empty Filter Card ────────────────────────────────
        if (filteredModels.isEmpty()) {
            ObsidianSurfaceCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NeuralliteSpace.lg, vertical = NeuralliteSpace.sm),
                containerColor = NeuralliteColors.surfaceLevel1,
                borderColor = NeuralliteColors.borderHairline,
            ) {
                Column(
                    modifier = Modifier.padding(NeuralliteSpace.xl),
                    verticalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
                ) {
                    Text(
                        text = "No models match \"${selectedFilter.label}\"",
                        style = MaterialTheme.typography.titleSmall,
                        color = NeuralliteColors.textPrimary,
                    )
                    Text(
                        text = if (selectedFilter == ModelFilter.DOWNLOADED) {
                            "Download a GGUF model from All to run chat or server inference."
                        } else {
                            "No models matched the selected filter."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = NeuralliteColors.textSecondary,
                    )
                    OutlinedButton(
                        onClick = { selectedFilter = ModelFilter.ALL },
                        border = BorderStroke(1.dp, NeuralliteColors.borderStrong),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Show All Models", color = NeuralliteColors.textPrimary)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = NeuralliteSpace.lg, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
            ) {
                items(filteredModels, key = { it.id }, contentType = { "model_card" }) { model ->
                    val state = modelStates[model.id] ?: ModelState.NotDownloaded
                    val isRecommended = profile != null && tier in model.recommendedForTiers
                    val isRamWarning = availRamGB != null && model.ramRequiredGB > availRamGB

                    ModelCard(
                        model = model,
                        state = state,
                        isRecommended = isRecommended,
                        isRamWarning = isRamWarning,
                        isAnyModelLoading = isAnyModelLoading,
                        onDownload = { viewModel.downloadModel(model) },
                        onLoad = {
                            if (!isAnyModelLoading) {
                                if (activeModelId != null && activeModelId != model.id) {
                                    pendingSwitchModelId = model.id
                                } else {
                                    viewModel.loadModel(model.id)
                                }
                            }
                        },
                        onUnload = { viewModel.unloadModel() },
                        onDelete = { showDeleteDialog = model.id },
                        onCancel = { viewModel.cancelDownload(model.id) },
                    )
                }

                item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(NeuralliteSpace.lg)) }
            }
        }
    }

    // ── Unload + Load Confirmation Dialog ──────────────────────────────────
    pendingSwitchModelId?.let { newModelId ->
        val currentName = activeModelId?.let { ModelCatalog.getModelById(it)?.displayName }
            ?: "current model"
        val newName = ModelCatalog.getModelById(newModelId)?.displayName ?: newModelId
        AlertDialog(
            onDismissRequest = { pendingSwitchModelId = null },
            title = { Text("Switch Model", color = NeuralliteColors.textPrimary) },
            text = {
                Text(
                    "Unload \"$currentName\" and load \"$newName\"?",
                    color = NeuralliteColors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isAnyModelLoading,
                    onClick = {
                        pendingSwitchModelId = null
                        viewModel.switchModel(newModelId)
                    },
                ) {
                    Text(
                        "Switch",
                        color = if (isAnyModelLoading) NeuralliteColors.textMuted else NeuralliteColors.primary,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSwitchModelId = null }) {
                    Text("Cancel", color = NeuralliteColors.textSecondary)
                }
            },
            containerColor = NeuralliteColors.surfaceLevel1,
        )
    }

    // ── Delete Confirmation Dialog ─────────────────────────────────────────
    showDeleteDialog?.let { modelId ->
        val modelName = ModelCatalog.getModelById(modelId)?.displayName ?: modelId
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("Delete Model", color = NeuralliteColors.textPrimary) },
            text = {
                Text(
                    "Delete \"$modelName\"? This cannot be undone.",
                    color = NeuralliteColors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = null
                    viewModel.deleteModel(modelId)
                }) {
                    Text("Delete", color = NeuralliteColors.rose)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("Cancel", color = NeuralliteColors.textSecondary)
                }
            },
            containerColor = NeuralliteColors.surfaceLevel1,
        )
    }
}
