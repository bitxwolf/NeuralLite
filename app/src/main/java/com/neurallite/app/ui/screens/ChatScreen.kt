package com.neurallite.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.neurallite.app.models.ModelCatalog
import com.neurallite.app.models.ModelState
import com.neurallite.app.ui.components.ObsidianSurfaceCard
import com.neurallite.app.ui.components.StatusPill
import com.neurallite.app.ui.components.StatusTone
import com.neurallite.app.ui.theme.NeuralliteColors
import com.neurallite.app.ui.theme.NeuralliteMono
import com.neurallite.app.ui.theme.NeuralliteMotion
import com.neurallite.app.ui.theme.NeuralliteSpace
import com.neurallite.app.viewmodel.ChatMessageUi
import com.neurallite.app.viewmodel.NeuralliteViewModel

internal sealed interface MessageSegment {
    data class Prose(val text: String) : MessageSegment
    data class Code(val language: String, val code: String) : MessageSegment
}

internal fun parseMessageSegments(content: String): List<MessageSegment> {
    if (!content.contains("```")) return listOf(MessageSegment.Prose(content))
    val segments = mutableListOf<MessageSegment>()
    var cursor = 0
    while (cursor < content.length) {
        val openIdx = content.indexOf("```", cursor)
        if (openIdx < 0) {
            val tail = content.substring(cursor).trim()
            if (tail.isNotEmpty()) segments += MessageSegment.Prose(tail)
            break
        }
        if (openIdx > cursor) {
            val prose = content.substring(cursor, openIdx).trim()
            if (prose.isNotEmpty()) segments += MessageSegment.Prose(prose)
        }
        val afterOpen = openIdx + 3
        val closeIdx = content.indexOf("```", afterOpen)
        val blockEnd = if (closeIdx >= 0) closeIdx else content.length
        val inner = content.substring(afterOpen, blockEnd)
        val newlineIdx = inner.indexOf('\n')
        val (lang, code) = if (newlineIdx >= 0) {
            val header = inner.substring(0, newlineIdx).trim()
            val body = inner.substring(newlineIdx + 1).trimEnd('\n', '\r')
            header to body
        } else if (closeIdx < 0) {
            inner.trim() to ""
        } else {
            "" to inner.trim()
        }
        if (code.isNotEmpty() || lang.isNotEmpty()) {
            segments += MessageSegment.Code(lang, code)
        }
        cursor = if (closeIdx >= 0) closeIdx + 3 else content.length
    }
    return segments.ifEmpty { listOf(MessageSegment.Prose(content)) }
}

private val STARTER_PROMPTS = listOf(
    "Explain GGUF quantization simply",
    "Write a Kotlin debounce helper",
    "Why run LLMs locally on-device?"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    viewModel: NeuralliteViewModel,
    showModelSelector: Boolean,
    onOpenModelSelector: () -> Unit,
    onDismissModelSelector: () -> Unit,
    onNavigateToModels: () -> Unit,
) {
    val context = LocalContext.current
    val messages by viewModel.chatMessages.collectAsState()
    val isGenerating by viewModel.isChatGenerating.collectAsState()
    val isQueued by viewModel.isChatQueued.collectAsState()
    val chatError by viewModel.chatError.collectAsState()
    val activeModelId by viewModel.activeModelId.collectAsState()
    val modelStates by viewModel.modelStates.collectAsState()
    val config by viewModel.config.collectAsState()

    val activeModel = activeModelId?.let { ModelCatalog.getModelById(it) }
    val downloadedModels = remember(modelStates) {
        ModelCatalog.models.filter { model ->
            val st = modelStates[model.id]
            st is ModelState.Downloaded || st is ModelState.Loaded || st is ModelState.Loading
        }
    }
    val isAnyModelLoading = modelStates.values.any { it is ModelState.Loading }

    var inputText by rememberSaveable { mutableStateOf("") }
    var composerFocused by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val lastContentLen = messages.lastOrNull()?.content?.length ?: 0
    val isImeVisible = WindowInsets.isImeVisible
    LaunchedEffect(messages.size, lastContentLen, isImeVisible) {
        if (messages.isNotEmpty()) {
            val bottomAnchorIdx = messages.size
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            if (bottomAnchorIdx - lastVisible <= 2 || messages.size <= 2) {
                listState.scrollToItem(bottomAnchorIdx)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NeuralliteColors.canvas)
            .imePadding()
    ) {
        // ── Queued Behind Server Banner ────────────────────────────────────
        if (isQueued) {
            ObsidianSurfaceCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NeuralliteSpace.lg, vertical = NeuralliteSpace.sm),
                containerColor = NeuralliteColors.amberContainer,
                borderColor = NeuralliteColors.amberBorder,
                shape = MaterialTheme.shapes.medium,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = NeuralliteSpace.md, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.sm),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = NeuralliteColors.amber,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Queued — waiting for active HTTP server request…",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeuralliteColors.amber,
                    )
                }
            }
        }

        // ── Chat Error Banner ──────────────────────────────────────────────
        chatError?.let { err ->
            ObsidianSurfaceCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NeuralliteSpace.lg, vertical = NeuralliteSpace.sm),
                containerColor = NeuralliteColors.roseContainer,
                borderColor = NeuralliteColors.roseBorder,
                shape = MaterialTheme.shapes.medium,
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
                        onClick = { viewModel.clearChatError() },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Dismiss chat error",
                            tint = NeuralliteColors.rose,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // ── Message Stream or Empty Onboarding ─────────────────────────────
        Box(modifier = Modifier.weight(1f)) {
            if (messages.isEmpty()) {
                ChatEmptyState(
                    activeModel = activeModel,
                    contextWindow = config.contextWindow,
                    downloadedModels = downloadedModels,
                    isAnyModelLoading = isAnyModelLoading,
                    onLoadModel = { viewModel.loadModel(it) },
                    onOpenModelSelector = onOpenModelSelector,
                    onNavigateToModels = onNavigateToModels,
                    onSelectPrompt = { prompt ->
                        viewModel.sendChatMessage(prompt)
                    },
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        horizontal = NeuralliteSpace.lg,
                        vertical = NeuralliteSpace.md,
                    ),
                    verticalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
                ) {
                    items(messages, key = { it.id }, contentType = { it.role }) { msg ->
                        if (msg.role == "user") {
                            UserChatBubble(content = msg.content)
                        } else {
                            AssistantChatCard(
                                message = msg,
                                onCopy = {
                                    copyMessageToClipboard(context, msg.content)
                                },
                            )
                        }
                    }

                    item(key = "chat_bottom_anchor", contentType = "spacer") {
                        Spacer(modifier = Modifier.height(1.dp))
                    }
                }
            }
        }

        // ── Thumb-Zone Composer ────────────────────────────────────────────
        HorizontalDivider(thickness = 1.dp, color = NeuralliteColors.borderHairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(NeuralliteColors.surfaceLevel1)
                .padding(horizontal = NeuralliteSpace.md, vertical = NeuralliteSpace.sm),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.sm),
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.large,
                color = NeuralliteColors.surfaceLevel2,
                border = BorderStroke(
                    1.dp,
                    if (composerFocused) NeuralliteColors.borderStrong else NeuralliteColors.borderHairline
                ),
            ) {
                TextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = if (activeModel != null) {
                                "Message ${activeModel.displayName}…"
                            } else {
                                "Load a model to start chatting…"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = NeuralliteColors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = NeuralliteColors.textPrimary),
                    maxLines = 5,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = NeuralliteColors.primary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { composerFocused = it.isFocused },
                )
            }

            if (isGenerating) {
                Surface(
                    onClick = { viewModel.stopChatGeneration() },
                    shape = CircleShape,
                    color = NeuralliteColors.roseContainer,
                    border = BorderStroke(1.dp, NeuralliteColors.roseBorder),
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = "Stop generation",
                            tint = NeuralliteColors.rose,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            } else {
                val canSend = activeModel != null && inputText.isNotBlank()
                Surface(
                    onClick = {
                        if (canSend) {
                            val outgoing = inputText
                            inputText = ""
                            viewModel.sendChatMessage(outgoing)
                        }
                    },
                    enabled = canSend,
                    shape = CircleShape,
                    color = if (canSend) NeuralliteColors.primary else NeuralliteColors.surfaceLevel3,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message",
                            tint = if (canSend) NeuralliteColors.onPrimary else NeuralliteColors.textMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }

    // ── Active Model Selector Sheet ────────────────────────────────────────
    if (showModelSelector) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissModelSelector,
            sheetState = sheetState,
            containerColor = NeuralliteColors.surfaceLevel1,
            contentColor = NeuralliteColors.textPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = NeuralliteSpace.lg)
                    .padding(bottom = NeuralliteSpace.xxl),
                verticalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
            ) {
                Text(
                    text = "Local Chat Model",
                    style = MaterialTheme.typography.titleLarge,
                    color = NeuralliteColors.textPrimary,
                )

                if (downloadedModels.isEmpty()) {
                    ObsidianSurfaceCard(
                        containerColor = NeuralliteColors.surfaceLevel2,
                        borderColor = NeuralliteColors.borderHairline,
                    ) {
                        Column(
                            modifier = Modifier.padding(NeuralliteSpace.lg),
                            verticalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
                        ) {
                            Text(
                                text = "No downloaded GGUF models found on disk.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NeuralliteColors.textSecondary,
                            )
                            Button(
                                onClick = {
                                    onDismissModelSelector()
                                    onNavigateToModels()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeuralliteColors.primary,
                                    contentColor = NeuralliteColors.onPrimary,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                            ) {
                                Text("Browse Models", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else {
                    downloadedModels.forEach { model ->
                        val state = modelStates[model.id]
                        val isLoaded = state is ModelState.Loaded
                        val isLoading = state is ModelState.Loading
                        ObsidianSurfaceCard(
                            containerColor = NeuralliteColors.surfaceLevel2,
                            borderColor = if (isLoaded) NeuralliteColors.emeraldBorder else NeuralliteColors.borderHairline,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(NeuralliteSpace.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = model.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = NeuralliteColors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (isLoaded) {
                                            StatusPill(label = "Active", tone = StatusTone.EMERALD, showDot = true)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${model.parameterSize} · ${model.quantization} · ${model.contextLength} ctx",
                                        style = NeuralliteMono.monoLabel,
                                        color = NeuralliteColors.textSecondary,
                                    )
                                }

                                if (isLoaded) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.unloadModel()
                                            onDismissModelSelector()
                                        },
                                        border = BorderStroke(1.dp, NeuralliteColors.borderStrong),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = NeuralliteColors.textPrimary,
                                        ),
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text("Unload")
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            if (activeModelId != null) {
                                                viewModel.switchModel(model.id)
                                            } else {
                                                viewModel.loadModel(model.id)
                                            }
                                            onDismissModelSelector()
                                        },
                                        enabled = !isAnyModelLoading && !isLoading,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NeuralliteColors.primary,
                                            contentColor = NeuralliteColors.onPrimary,
                                        ),
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text(if (isLoading) "Loading…" else "Load")
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onDismissModelSelector()
                            onNavigateToModels()
                        },
                        border = BorderStroke(1.dp, NeuralliteColors.borderStrong),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeuralliteColors.textPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Text("Browse Models")
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatEmptyState(
    activeModel: com.neurallite.app.models.ModelInfo?,
    contextWindow: Int,
    downloadedModels: List<com.neurallite.app.models.ModelInfo>,
    isAnyModelLoading: Boolean,
    onLoadModel: (String) -> Unit,
    onOpenModelSelector: () -> Unit,
    onNavigateToModels: () -> Unit,
    onSelectPrompt: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(NeuralliteSpace.lg),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (activeModel == null) {
            ObsidianSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = NeuralliteColors.surfaceLevel1,
                borderColor = NeuralliteColors.borderHairline,
            ) {
                Column(
                    modifier = Modifier.padding(NeuralliteSpace.xl),
                    verticalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = NeuralliteColors.surfaceLevel2,
                            border = BorderStroke(1.dp, NeuralliteColors.borderHairline),
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = NeuralliteColors.textSecondary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "On-Device Chat",
                                style = MaterialTheme.typography.titleMedium,
                                color = NeuralliteColors.textPrimary,
                            )
                            Text(
                                text = "No model loaded",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeuralliteColors.textSecondary,
                            )
                        }
                    }

                    if (downloadedModels.isEmpty()) {
                        Text(
                            text = "Download a GGUF model in Models to chat locally without internet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NeuralliteColors.textSecondary,
                        )
                        Button(
                            onClick = onNavigateToModels,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeuralliteColors.primary,
                                contentColor = NeuralliteColors.onPrimary,
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Text("Browse Models", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Text(
                            text = "Load a downloaded model to start chatting offline:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NeuralliteColors.textSecondary,
                        )
                        downloadedModels.take(3).forEach { model ->
                            OutlinedButton(
                                onClick = { onLoadModel(model.id) },
                                enabled = !isAnyModelLoading,
                                border = BorderStroke(1.dp, NeuralliteColors.borderStrong),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = NeuralliteColors.surfaceLevel2,
                                    contentColor = NeuralliteColors.textPrimary,
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                            ) {
                                Text(
                                    text = "Load ${model.displayName} (${model.quantization})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (downloadedModels.size > 3) {
                            OutlinedButton(
                                onClick = onOpenModelSelector,
                                border = BorderStroke(1.dp, NeuralliteColors.borderHairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                            ) {
                                Text("View All Downloaded Models")
                            }
                        }
                    }
                }
            }
        } else {
            ObsidianSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = NeuralliteColors.surfaceLevel1,
                borderColor = NeuralliteColors.borderHairline,
            ) {
                Column(
                    modifier = Modifier.padding(NeuralliteSpace.xl),
                    verticalArrangement = Arrangement.spacedBy(NeuralliteSpace.md),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = activeModel.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = NeuralliteColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(NeuralliteSpace.sm))
                        StatusPill(label = "Ready", tone = StatusTone.EMERALD, showDot = true)
                    }

                    Text(
                        text = "${activeModel.quantization} · $contextWindow ctx · ~${activeModel.estimatedTokensPerSec} tok/s",
                        style = NeuralliteMono.monoSmall,
                        color = NeuralliteColors.textSecondary,
                    )

                    HorizontalDivider(thickness = 1.dp, color = NeuralliteColors.borderHairline)

                    Text(
                        text = "Try a prompt",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeuralliteColors.textMuted,
                    )

                    STARTER_PROMPTS.forEach { prompt ->
                        Surface(
                            onClick = { onSelectPrompt(prompt) },
                            shape = MaterialTheme.shapes.medium,
                            color = NeuralliteColors.surfaceLevel2,
                            border = BorderStroke(1.dp, NeuralliteColors.borderHairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = NeuralliteSpace.md, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NeuralliteColors.textPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserChatBubble(content: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 312.dp),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp),
            color = NeuralliteColors.surfaceLevel3,
            border = BorderStroke(1.dp, NeuralliteColors.borderStrong),
        ) {
            Text(
                text = content,
                style = MaterialTheme.typography.bodyMedium,
                color = NeuralliteColors.textPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun AssistantChatCard(
    message: ChatMessageUi,
    onCopy: () -> Unit,
) {
    val segments = remember(message.content) {
        parseMessageSegments(message.content)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp),
            color = NeuralliteColors.surfaceLevel1,
            border = BorderStroke(
                1.dp,
                if (message.isError) NeuralliteColors.roseBorder else NeuralliteColors.borderHairline
            ),
        ) {
            Column(
                modifier = Modifier.padding(
                    start = NeuralliteSpace.lg,
                    end = NeuralliteSpace.sm,
                    top = NeuralliteSpace.sm,
                    bottom = NeuralliteSpace.md,
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (message.isStreaming) {
                        val pulse = rememberInfiniteTransition(label = "streamDot")
                        val alpha by pulse.animateFloat(
                            initialValue = 0.35f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(NeuralliteMotion.STANDARD_MS * 3, easing = EaseInOutCubic),
                                repeatMode = RepeatMode.Reverse,
                            ),
                            label = "streamDotAlpha",
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .graphicsLayer { this.alpha = alpha }
                                .clip(CircleShape)
                                .background(NeuralliteColors.emerald)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    Text(
                        text = if (message.isStreaming) "Assistant · Streaming" else "Assistant",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.isStreaming) NeuralliteColors.emerald else NeuralliteColors.textSecondary,
                        modifier = Modifier.weight(1f),
                    )

                    if (message.content.isNotBlank()) {
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy reply",
                                tint = NeuralliteColors.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                if (message.content.isBlank() && message.isStreaming) {
                    Text(
                        text = "Thinking…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NeuralliteColors.textMuted,
                        modifier = Modifier.padding(end = NeuralliteSpace.sm),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = NeuralliteSpace.sm),
                        verticalArrangement = Arrangement.spacedBy(NeuralliteSpace.sm),
                    ) {
                        segments.forEach { seg ->
                            when (seg) {
                                is MessageSegment.Prose -> {
                                    Text(
                                        text = seg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NeuralliteColors.textPrimary,
                                    )
                                }
                                is MessageSegment.Code -> {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = NeuralliteColors.codeSurface,
                                        border = BorderStroke(1.dp, NeuralliteColors.borderHairline),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.padding(NeuralliteSpace.md)) {
                                            if (seg.language.isNotEmpty()) {
                                                Text(
                                                    text = seg.language,
                                                    style = NeuralliteMono.monoLabel,
                                                    color = NeuralliteColors.textMuted,
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                            }
                                            Text(
                                                text = seg.code,
                                                style = NeuralliteMono.monoSmall,
                                                color = NeuralliteColors.textPrimary,
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val tokSec = message.tokensPerSec
                val compTokens = message.completionTokens
                if (!message.isStreaming && (tokSec != null || compTokens != null)) {
                    Spacer(modifier = Modifier.height(NeuralliteSpace.sm))
                    val metricParts = buildList {
                        if (tokSec != null) add("%.1f tok/s".format(tokSec))
                        if (compTokens != null) add("$compTokens tok")
                    }
                    Text(
                        text = metricParts.joinToString(" · "),
                        style = NeuralliteMono.monoLabel,
                        color = NeuralliteColors.textMuted,
                        modifier = Modifier.padding(end = NeuralliteSpace.sm),
                    )
                }
            }
        }
    }
}

private fun copyMessageToClipboard(context: Context, text: String) {
    val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clip.setPrimaryClip(ClipData.newPlainText("Assistant Reply", text))
    Toast.makeText(context, "Reply copied", Toast.LENGTH_SHORT).show()
}
