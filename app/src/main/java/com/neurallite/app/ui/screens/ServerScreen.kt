package com.neurallite.app.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.neurallite.app.models.ModelCatalog
import com.neurallite.app.ui.components.MetricCard
import com.neurallite.app.ui.components.ObsidianSurfaceCard
import com.neurallite.app.ui.components.RequestLogRow
import com.neurallite.app.ui.components.StatusPill
import com.neurallite.app.ui.components.StatusTone
import com.neurallite.app.ui.theme.NeuralliteColors
import com.neurallite.app.ui.theme.NeuralliteMono
import com.neurallite.app.ui.theme.NeuralliteMotion
import com.neurallite.app.ui.theme.NeuralliteSpace
import com.neurallite.app.viewmodel.NeuralliteViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServerScreen(viewModel: NeuralliteViewModel) {
    val context = LocalContext.current
    val serverRunning by viewModel.serverRunning.collectAsState()
    val activeModelId by viewModel.activeModelId.collectAsState()
    val visibleLogs by viewModel.serverEvents.collectAsState()
    val totalRequests by viewModel.totalRequests.collectAsState()
    val avgTokPerSec by viewModel.avgTokPerSec.collectAsState()
    val isServerInferring by viewModel.isServerInferring.collectAsState()
    val isChatGenerating by viewModel.isChatGenerating.collectAsState()
    val isChatQueued by viewModel.isChatQueued.collectAsState()
    val apiToken by viewModel.apiToken.collectAsState()
    val lanIp by viewModel.lanIp.collectAsState()
    val activePort by viewModel.activePort.collectAsState()
    val serverError by viewModel.serverError.collectAsState()
    val config by viewModel.config.collectAsState()

    var tokenVisible by rememberSaveable { mutableStateOf(false) }
    var showRegenerateDialog by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.startServer(context)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshLanIp()
    }

    val activeModelName = activeModelId?.let { ModelCatalog.getModelById(it)?.displayName } ?: "None"
    val displayPort = if (serverRunning) activePort else config.serverPort

    val listState = rememberLazyListState()
    var lastScrolledEventId by remember { mutableStateOf(visibleLogs.lastOrNull()?.id) }

    LaunchedEffect(visibleLogs.lastOrNull()?.id, serverError) {
        val newestId = visibleLogs.lastOrNull()?.id
        if (newestId != null && newestId != lastScrolledEventId) {
            lastScrolledEventId = newestId
            val headerCount = 5 + if (serverError != null) 1 else 0
            listState.animateScrollToItem((headerCount + visibleLogs.size - 1).coerceAtLeast(0))
        }
    }

    val dotAlpha = if (serverRunning) {
        val infiniteTransition = rememberInfiniteTransition(label = "serverStatusDot")
        infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(NeuralliteMotion.STANDARD_MS * 4, easing = EaseInOutCubic),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "serverStatusAlpha",
        ).value
    } else {
        1f
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(NeuralliteColors.canvas)
            .padding(horizontal = NeuralliteSpace.lg),
        verticalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
        contentPadding = PaddingValues(vertical = NeuralliteSpace.lg),
    ) {
        // ── Compact Horizontal Server Status Card ──────────────────────────
        item(key = "status_card", contentType = "status_card") {
            ObsidianSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = NeuralliteColors.surfaceLevel1,
                borderColor = if (serverRunning) NeuralliteColors.emeraldBorder else NeuralliteColors.borderHairline,
            ) {
                Column(modifier = Modifier.padding(NeuralliteSpace.lg)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .graphicsLayer { alpha = dotAlpha }
                                .clip(CircleShape)
                                .background(
                                    if (serverRunning) NeuralliteColors.emerald else NeuralliteColors.textMuted
                                )
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.sm),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = if (serverRunning) "Server Running" else "Server Stopped",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NeuralliteColors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                )
                                Text(
                                    text = ":$displayPort",
                                    style = NeuralliteMono.monoLabel,
                                    color = if (serverRunning) NeuralliteColors.emerald else NeuralliteColors.textSecondary,
                                    modifier = Modifier.align(Alignment.CenterVertically),
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = "Model: $activeModelName",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeuralliteColors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            if (isChatGenerating && !isChatQueued) {
                                Spacer(modifier = Modifier.height(6.dp))
                                StatusPill(
                                    label = "Chat active",
                                    tone = StatusTone.EMERALD,
                                    showDot = true,
                                )
                            }
                        }

                        val toggleAction = {
                            if (serverRunning) {
                                viewModel.stopServer(context)
                            } else {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.startServer(context)
                                }
                            }
                        }

                        if (serverRunning) {
                            OutlinedButton(
                                onClick = toggleAction,
                                border = BorderStroke(1.dp, NeuralliteColors.borderStrong),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = NeuralliteColors.surfaceLevel2,
                                    contentColor = NeuralliteColors.textPrimary,
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .semantics { contentDescription = "Stop" },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Stop,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Stop", fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Button(
                                onClick = toggleAction,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeuralliteColors.primary,
                                    contentColor = NeuralliteColors.onPrimary,
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .semantics { contentDescription = "Start" },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Start", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    if (isServerInferring) {
                        Spacer(modifier = Modifier.height(NeuralliteSpace.md))
                        Button(
                            onClick = { viewModel.stopInference() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeuralliteColors.roseContainer,
                                contentColor = NeuralliteColors.rose,
                            ),
                            border = BorderStroke(1.dp, NeuralliteColors.roseBorder),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Stop Active Inference", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // ── Server Error Banner ────────────────────────────────────────────
        serverError?.let { err ->
            item(key = "server_error", contentType = "server_error") {
                ObsidianSurfaceCard(
                    containerColor = NeuralliteColors.roseContainer,
                    borderColor = NeuralliteColors.roseBorder,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = NeuralliteSpace.md, top = 4.dp, bottom = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = NeuralliteColors.rose,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { viewModel.clearServerError() },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss error",
                                tint = NeuralliteColors.rose,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // ── Endpoints ──────────────────────────────────────────────────────
        item(key = "endpoints", contentType = "endpoints") {
            ObsidianSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(NeuralliteSpace.lg)) {
                    Text(
                        text = "Endpoints",
                        style = MaterialTheme.typography.titleSmall,
                        color = NeuralliteColors.textSecondary,
                    )

                    Spacer(modifier = Modifier.height(NeuralliteSpace.md))

                    EndpointRow(
                        label = "Local",
                        url = "http://localhost:$displayPort/v1",
                        context = context,
                    )

                    Spacer(modifier = Modifier.height(NeuralliteSpace.xs))

                    EndpointRow(
                        label = "LAN",
                        url = "http://$lanIp:$displayPort/v1",
                        context = context,
                    )
                }
            }
        }

        // ── API Token ──────────────────────────────────────────────────────
        item(key = "api_token", contentType = "api_token") {
            ObsidianSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(NeuralliteSpace.lg)) {
                    Text(
                        text = "API Token",
                        style = MaterialTheme.typography.titleSmall,
                        color = NeuralliteColors.textSecondary,
                    )

                    Spacer(modifier = Modifier.height(NeuralliteSpace.xs))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val tokenDisplay = when {
                            apiToken.isBlank() -> "Generating…"
                            tokenVisible -> apiToken
                            else -> "•".repeat(24)
                        }
                        Text(
                            text = tokenDisplay,
                            style = NeuralliteMono.monoSmall,
                            color = NeuralliteColors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )

                        IconButton(
                            onClick = { tokenVisible = !tokenVisible },
                            enabled = apiToken.isNotBlank(),
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = if (tokenVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle visibility",
                                tint = NeuralliteColors.textSecondary,
                            )
                        }

                        IconButton(
                            onClick = { copyToClipboard(context, "API Token", apiToken) },
                            enabled = apiToken.isNotBlank(),
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy",
                                tint = NeuralliteColors.textSecondary,
                            )
                        }

                        IconButton(
                            onClick = { showRegenerateDialog = true },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Regenerate",
                                tint = NeuralliteColors.textSecondary,
                            )
                        }
                    }
                }
            }
        }

        // ── Live Metrics ───────────────────────────────────────────────────
        item(key = "metrics", contentType = "metrics") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
            ) {
                MetricCard(
                    title = "Requests",
                    value = "$totalRequests",
                    icon = Icons.Filled.Http,
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    title = "Avg tok/s",
                    value = "%.1f".format(avgTokPerSec),
                    icon = Icons.Filled.Speed,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // ── Request Log Header ─────────────────────────────────────────────
        item(key = "log_header", contentType = "log_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Request Log",
                    style = MaterialTheme.typography.titleSmall,
                    color = NeuralliteColors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                if (visibleLogs.isNotEmpty()) {
                    TextButton(
                        onClick = { viewModel.clearServerEvents() },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = "Clear",
                            color = NeuralliteColors.textPrimary,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }

        if (visibleLogs.isEmpty()) {
            item(key = "log_empty", contentType = "log_empty") {
                ObsidianSurfaceCard(
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No requests yet",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeuralliteColors.textMuted,
                        modifier = Modifier.padding(NeuralliteSpace.lg),
                    )
                }
            }
        } else {
            items(visibleLogs, key = { it.id }, contentType = { "log_row" }) { event ->
                RequestLogRow(
                    method = event.method,
                    path = event.path,
                    statusCode = event.statusCode,
                    durationMs = event.durationMs,
                    timestamp = event.timestampMs,
                )
            }
        }

        item(key = "bottom_spacer", contentType = "spacer") { Spacer(modifier = Modifier.height(NeuralliteSpace.sm)) }
    }

    // ── Regenerate Token Dialog ────────────────────────────────────────────
    if (showRegenerateDialog) {
        AlertDialog(
            onDismissRequest = { showRegenerateDialog = false },
            title = { Text("Regenerate API Token", color = NeuralliteColors.textPrimary) },
            text = {
                Text(
                    "This will invalidate the current token. All connected clients will need to update their token.",
                    color = NeuralliteColors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRegenerateDialog = false
                    viewModel.regenerateApiToken(context)
                }) {
                    Text("Regenerate", color = NeuralliteColors.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRegenerateDialog = false }) {
                    Text("Cancel", color = NeuralliteColors.textSecondary)
                }
            },
            containerColor = NeuralliteColors.surfaceLevel1,
        )
    }
}

@Composable
private fun EndpointRow(label: String, url: String, context: Context) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable { copyToClipboard(context, "Endpoint", url) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = NeuralliteColors.textMuted,
            )
            Text(
                text = url,
                style = NeuralliteMono.monoSmall,
                color = NeuralliteColors.textPrimary,
            )
        }
        Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = "Copy $label endpoint",
            modifier = Modifier.size(16.dp),
            tint = NeuralliteColors.textSecondary,
        )
    }
}

private fun copyToClipboard(context: Context, label: String, value: String) {
    val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clip.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}
