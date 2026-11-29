package com.neurallite.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.neurallite.app.ui.theme.NeuralliteColors
import com.neurallite.app.ui.theme.NeuralliteMono
import com.neurallite.app.ui.theme.NeuralliteSpace
import com.neurallite.app.viewmodel.NeuralliteViewModel
import kotlin.math.roundToInt

enum class DrawerTab(val label: String) {
    HARDWARE("Hardware"),
    CONFIG("Config"),
}

@Composable
fun DrawerContent(
    viewModel: NeuralliteViewModel,
    activeTab: DrawerTab,
    onSelectTab: (DrawerTab) -> Unit,
    onClose: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize().background(NeuralliteColors.canvas)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // ── Segmented Drawer Header [Hardware | Config] + Close ──────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NeuralliteSpace.md, vertical = NeuralliteSpace.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.sm),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = NeuralliteColors.surfaceLevel1,
                    border = BorderStroke(1.dp, NeuralliteColors.borderHairline),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        DrawerTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) NeuralliteColors.surfaceLevel3 else NeuralliteColors.surfaceLevel1,
                                border = if (selected) BorderStroke(1.dp, NeuralliteColors.borderStrong) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onSelectTab(tab) },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) NeuralliteColors.textPrimary else NeuralliteColors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close drawer",
                        tint = NeuralliteColors.textPrimary,
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = NeuralliteColors.borderHairline)

            when (activeTab) {
                DrawerTab.HARDWARE -> HardwarePanel(viewModel = viewModel)
                DrawerTab.CONFIG -> ConfigPanel(viewModel = viewModel)
            }
        }

        // Right structural hairline border
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(NeuralliteColors.borderHairline)
        )
    }
}

@Composable
private fun HardwarePanel(viewModel: NeuralliteViewModel) {
    val profile by viewModel.hardwareProfile.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(NeuralliteSpace.lg),
        verticalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
    ) {
        Text(
            text = "Hardware Detection",
            style = MaterialTheme.typography.headlineSmall,
            color = NeuralliteColors.textPrimary,
        )
        Text(
            text = "Scan your device to determine model compatibility",
            style = MaterialTheme.typography.bodySmall,
            color = NeuralliteColors.textSecondary,
        )

        Button(
            onClick = { viewModel.scanHardware() },
            enabled = !isScanning,
            colors = ButtonDefaults.buttonColors(
                containerColor = NeuralliteColors.primary,
                contentColor = NeuralliteColors.onPrimary,
                disabledContainerColor = NeuralliteColors.surfaceLevel3,
                disabledContentColor = NeuralliteColors.textSecondary,
            ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .semantics { contentDescription = "Scan" },
        ) {
            Icon(
                imageVector = Icons.Filled.Memory,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(NeuralliteSpace.sm))
            Text(
                text = if (isScanning) "Scanning…" else "Run Hardware Scan",
                fontWeight = FontWeight.SemiBold,
            )
        }

        profile?.let { hw ->
            val (tierTone, tierLabel) = when (hw.tier) {
                1 -> StatusTone.EMERALD to "TIER 1 — Flagship"
                2 -> StatusTone.NEUTRAL to "TIER 2 — Mid-range"
                3 -> StatusTone.AMBER to "TIER 3 — Entry"
                else -> StatusTone.ROSE to "TIER 4 — Minimal"
            }

            StatusPill(
                label = tierLabel,
                tone = tierTone,
                showDot = true,
            )

            // 2x2 grid strictly for short numeric telemetry
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
            ) {
                MetricCard(
                    title = "Total RAM",
                    value = "%.1f GB".format(hw.totalRamBytes / 1_073_741_824.0),
                    icon = Icons.Filled.Memory,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                MetricCard(
                    title = "CPU Cores",
                    value = "${hw.cpuCores}",
                    icon = Icons.Filled.Speed,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
            ) {
                MetricCard(
                    title = "Available RAM",
                    value = "%.1f GB".format(hw.availRamBytes / 1_073_741_824.0),
                    icon = Icons.Filled.Memory,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                MetricCard(
                    title = "Free Storage",
                    value = "%.1f GB".format(hw.freeStorageBytes / 1_073_741_824.0),
                    icon = Icons.Filled.Storage,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }

            // Full-width GPU card so long renderer names never truncate awkwardly
            MetricCard(
                title = "GPU",
                value = hw.gpuRenderer,
                icon = Icons.Filled.Memory,
                maxValueLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "Model Capability Range",
                style = MaterialTheme.typography.titleSmall,
                color = NeuralliteColors.textSecondary,
            )

            CapabilityBar(tier = hw.tier)

            ObsidianSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(NeuralliteSpace.lg)) {
                    Text(
                        text = "Device Specs",
                        style = MaterialTheme.typography.titleSmall,
                        color = NeuralliteColors.textSecondary,
                    )
                    Spacer(modifier = Modifier.height(NeuralliteSpace.sm))
                    HardwareInfoRow("ABI", hw.cpuAbi)
                    HardwareInfoRow("API Level", "${hw.apiLevel}")
                }
            }
        }
    }
}

@Composable
private fun HardwareInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = NeuralliteColors.textSecondary,
            modifier = Modifier.weight(0.45f),
        )
        Text(
            text = value,
            style = NeuralliteMono.monoSmall,
            color = NeuralliteColors.textPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.55f),
        )
    }
}

@Composable
private fun CapabilityBar(tier: Int) {
    val models = listOf(
        "TinyLlama" to 4,
        "Phi-2" to 3,
        "Mistral-7B" to 2,
        "Llama 3 8B" to 1,
    )

    ObsidianSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(NeuralliteSpace.lg)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(NeuralliteColors.surfaceLevel3)
            ) {
                val fillFraction = when (tier) {
                    1 -> 1f
                    2 -> 0.75f
                    3 -> 0.50f
                    else -> 0.25f
                }
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fillFraction)
                        .clip(RoundedCornerShape(4.dp))
                        .background(NeuralliteColors.emerald)
                )
            }

            Spacer(modifier = Modifier.height(NeuralliteSpace.md))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                models.forEach { (name, reqTier) ->
                    val reachable = tier <= reqTier
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (reachable) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (reachable) NeuralliteColors.emerald else NeuralliteColors.textMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfigPanel(viewModel: NeuralliteViewModel) {
    val config by viewModel.config.collectAsState()
    val activeModelId by viewModel.activeModelId.collectAsState()
    val loadedModelConfig by viewModel.loadedModelConfig.collectAsState()
    val serverRunning by viewModel.serverRunning.collectAsState()
    val activePort by viewModel.activePort.collectAsState()

    var showClearDialog by rememberSaveable { mutableStateOf(false) }

    val availableCores = remember { Runtime.getRuntime().availableProcessors() }
    val threadOptions = remember(availableCores, config.threadCount) {
        val base = listOf(-1) + listOf(2, 4, 6, 8).filter { it <= availableCores }
        if (config.threadCount > 0 && config.threadCount !in base) {
            base + config.threadCount
        } else {
            base
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(NeuralliteSpace.lg),
        verticalArrangement = Arrangement.spacedBy(NeuralliteSpace.lg),
    ) {
        Text(
            text = "Configuration",
            style = MaterialTheme.typography.headlineSmall,
            color = NeuralliteColors.textPrimary,
        )

        // ── Inference Settings ─────────────────────────────────────────────
        ConfigSectionCard(title = "Inference") {
            DropdownSetting(
                label = "Context Window",
                options = listOf(512, 1024, 2048, 4096),
                selected = config.contextWindow,
                onSelect = { viewModel.updateConfig(config.copy(contextWindow = it)) },
                format = { "$it tok" },
            )

            Spacer(modifier = Modifier.height(NeuralliteSpace.sm))

            DropdownSetting(
                label = "CPU Threads",
                options = threadOptions,
                selected = config.threadCount,
                onSelect = { viewModel.updateConfig(config.copy(threadCount = it)) },
                format = { if (it == -1) "Auto" else "$it" },
            )

            Spacer(modifier = Modifier.height(NeuralliteSpace.sm))

            var sliderTemperature by remember(config.temperature) {
                mutableFloatStateOf(config.temperature)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Temperature",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NeuralliteColors.textPrimary,
                )
                Text(
                    text = "%.1f".format(sliderTemperature),
                    style = NeuralliteMono.monoMedium,
                    color = NeuralliteColors.textPrimary,
                )
            }
            Slider(
                value = sliderTemperature,
                onValueChange = { raw ->
                    sliderTemperature = (raw * 10f).roundToInt() / 10f
                },
                onValueChangeFinished = {
                    if (sliderTemperature != config.temperature) {
                        viewModel.updateConfig(config.copy(temperature = sliderTemperature))
                    }
                },
                valueRange = 0f..2f,
                steps = 19,
                colors = SliderDefaults.colors(
                    thumbColor = NeuralliteColors.primary,
                    activeTrackColor = NeuralliteColors.primary,
                    inactiveTrackColor = NeuralliteColors.surfaceLevel3,
                ),
            )

            Spacer(modifier = Modifier.height(NeuralliteSpace.sm))

            DropdownSetting(
                label = "Max Tokens",
                options = listOf(256, 512, 1024, 2048),
                selected = config.maxTokens,
                onSelect = { viewModel.updateConfig(config.copy(maxTokens = it)) },
                format = { "$it" },
            )

            val resolvedThreads = viewModel.resolvedThreadCount(config.threadCount)
            val modelReloadNeeded = activeModelId != null && (
                loadedModelConfig == null ||
                    loadedModelConfig?.first != config.contextWindow ||
                    loadedModelConfig?.second != resolvedThreads
                )
            if (modelReloadNeeded) {
                Spacer(modifier = Modifier.height(NeuralliteSpace.sm))
                Text(
                    text = "Reload the active model to apply Context Window or CPU Thread changes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NeuralliteColors.amber,
                )
            }
        }

        // ── Server Settings ────────────────────────────────────────────────
        ConfigSectionCard(title = "Server") {
            var portText by rememberSaveable { mutableStateOf(config.serverPort.toString()) }
            var lastSyncedPort by rememberSaveable { mutableIntStateOf(config.serverPort) }
            LaunchedEffect(config.serverPort) {
                if (config.serverPort != lastSyncedPort) {
                    lastSyncedPort = config.serverPort
                    if (portText.toIntOrNull() != config.serverPort) {
                        portText = config.serverPort.toString()
                    }
                }
            }
            val parsedPort = portText.toIntOrNull()
            val portInvalid = portText.isEmpty() || parsedPort == null || parsedPort !in 1024..65535

            OutlinedTextField(
                value = portText,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }.take(5)
                    portText = filtered
                    filtered.toIntOrNull()?.let { port ->
                        if (port in 1024..65535) {
                            viewModel.updateConfig(config.copy(serverPort = port))
                        }
                    }
                },
                label = { Text("Port") },
                textStyle = NeuralliteMono.monoMedium.copy(color = NeuralliteColors.textPrimary),
                isError = portInvalid,
                supportingText = if (portInvalid) {
                    { Text("Port must be 1024–65535", color = NeuralliteColors.rose) }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeuralliteColors.primary,
                    unfocusedBorderColor = NeuralliteColors.borderStrong,
                    errorBorderColor = NeuralliteColors.rose,
                    focusedLabelColor = NeuralliteColors.textPrimary,
                    unfocusedLabelColor = NeuralliteColors.textSecondary,
                    cursorColor = NeuralliteColors.primary,
                ),
            )

            Spacer(modifier = Modifier.height(NeuralliteSpace.md))

            ToggleSetting(
                label = "CORS Headers",
                description = "Allow cross-origin requests",
                checked = config.corsEnabled,
                onToggle = { viewModel.updateConfig(config.copy(corsEnabled = it)) },
            )

            ToggleSetting(
                label = "mDNS / Bonjour",
                description = "Advertise server on local network",
                checked = config.mdnsEnabled,
                onToggle = { viewModel.updateConfig(config.copy(mdnsEnabled = it)) },
            )

            ToggleSetting(
                label = "Wake Lock",
                description = "Keep CPU awake while server runs",
                checked = config.wakelockEnabled,
                onToggle = { viewModel.updateConfig(config.copy(wakelockEnabled = it)) },
            )

            if (serverRunning && config.serverPort != activePort) {
                Spacer(modifier = Modifier.height(NeuralliteSpace.sm))
                Text(
                    text = "Restart server to apply Port change ($activePort → ${config.serverPort}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = NeuralliteColors.amber,
                )
            }
        }

        // ── Appearance ─────────────────────────────────────────────────────
        ConfigSectionCard(title = "Appearance") {
            ToggleSetting(
                label = "Dynamic Time-of-Day Icon",
                description = "Shift launcher icon across Morning, Midday, Evening, and Night",
                checked = config.dynamicIconEnabled,
                onToggle = { viewModel.updateConfig(config.copy(dynamicIconEnabled = it)) },
            )
        }

        // ── App Info ───────────────────────────────────────────────────────
        ConfigSectionCard(title = "App Info") {
            ConfigInfoItem(label = "Version", value = "1.2.0")
            ConfigInfoItem(label = "Package", value = "com.neurallite.app")
            ConfigInfoItem(label = "Model Path", value = "Android/data/…/files/models/")
        }

        // ── Danger Zone ────────────────────────────────────────────────────
        ObsidianSurfaceCard(
            containerColor = NeuralliteColors.roseContainer,
            borderColor = NeuralliteColors.roseBorder,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(NeuralliteSpace.lg)) {
                Text(
                    text = "Danger Zone",
                    style = MaterialTheme.typography.titleSmall,
                    color = NeuralliteColors.rose,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(NeuralliteSpace.md))
                Button(
                    onClick = { showClearDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeuralliteColors.rose,
                        contentColor = NeuralliteColors.canvas,
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                    Spacer(modifier = Modifier.width(NeuralliteSpace.sm))
                    Text("Clear All Models", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(NeuralliteSpace.lg))
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear All Models", color = NeuralliteColors.textPrimary) },
            text = {
                Text(
                    "This will delete all downloaded model files. This action cannot be undone.",
                    color = NeuralliteColors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    viewModel.clearAllModels()
                }) {
                    Text("Delete All", color = NeuralliteColors.rose)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = NeuralliteColors.textSecondary)
                }
            },
            containerColor = NeuralliteColors.surfaceLevel1,
        )
    }
}

@Composable
private fun ConfigSectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    ObsidianSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(NeuralliteSpace.lg)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = NeuralliteColors.textSecondary,
            )
            Spacer(modifier = Modifier.height(NeuralliteSpace.md))
            content()
        }
    }
}

@Composable
private fun <T> DropdownSetting(
    label: String,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    format: (T) -> String,
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = NeuralliteColors.textPrimary,
            modifier = Modifier.weight(1f),
        )

        Box {
            TextButton(
                onClick = { expanded = true },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = format(selected),
                    style = NeuralliteMono.monoMedium,
                    color = NeuralliteColors.textPrimary,
                )
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    tint = NeuralliteColors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(NeuralliteColors.surfaceLevel2),
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = format(option),
                                style = NeuralliteMono.monoMedium,
                                color = NeuralliteColors.textPrimary,
                            )
                        },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleSetting(
    label: String,
    description: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = NeuralliteColors.textPrimary,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = NeuralliteColors.textSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NeuralliteColors.canvas,
                checkedTrackColor = NeuralliteColors.emerald,
                uncheckedThumbColor = NeuralliteColors.textSecondary,
                uncheckedTrackColor = NeuralliteColors.surfaceLevel3,
                uncheckedBorderColor = NeuralliteColors.borderStrong,
            ),
        )
    }
}

@Composable
private fun ConfigInfoItem(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = NeuralliteColors.textSecondary,
            modifier = Modifier.weight(0.32f),
        )
        Text(
            text = value,
            style = NeuralliteMono.monoLabel,
            color = NeuralliteColors.textPrimary,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.68f),
        )
    }
}
