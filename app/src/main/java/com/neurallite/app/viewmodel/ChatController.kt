package com.neurallite.app.viewmodel

import com.neurallite.app.models.ChatMessage
import com.neurallite.app.models.PromptTemplate
import com.neurallite.app.server.InferenceBackend
import com.neurallite.app.server.StopSequenceFilter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

data class ChatMessageUi(
    val id: String = UUID.randomUUID().toString(),
    val role: String,
    val content: String,
    val tokensPerSec: Float? = null,
    val completionTokens: Int? = null,
    val durationMs: Long? = null,
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

/**
 * Pure-Kotlin multi-turn streaming chat coordinator backed directly by [InferenceBackend].
 * Never writes to HTTP server logs/telemetry and cancels only its own token via
 * [InferenceBackend.stopInferenceIfMatching].
 */
internal class ChatController(
    private val backend: InferenceBackend,
    private val engineInferring: StateFlow<Boolean>,
    private val scope: CoroutineScope,
    private val flushIntervalMs: Long = 25L,
    private val activeEngineToken: StateFlow<AtomicBoolean?>? = null
) {
    private val _messages = MutableStateFlow<List<ChatMessageUi>>(emptyList())
    val messages: StateFlow<List<ChatMessageUi>> = _messages.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _isQueued = MutableStateFlow(false)
    val isQueued: StateFlow<Boolean> = _isQueued.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val stateLock = Any()
    private val generationEpoch = AtomicLong(0L)
    private var activeCancelToken: AtomicBoolean? = null
    private val cancellingTokens = mutableListOf<AtomicBoolean>()
    private var activeJob: Job? = null

    fun isChatToken(token: AtomicBoolean?): Boolean {
        if (token == null) return false
        return synchronized(stateLock) {
            token === activeCancelToken || cancellingTokens.any { it === token }
        }
    }

    fun sendMessage(rawText: String, temperature: Float, maxTokens: Int) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return

        val assistantMsgId: String
        val prompt: String
        val template: PromptTemplate
        val cancelToken: AtomicBoolean
        val epoch: Long
        val previousJob: Job?

        val jobToStart: Job
        synchronized(stateLock) {
            if (_isGenerating.value) return
            if (!backend.isLoaded) {
                _chatError.value = "No model loaded. Select or load a model first."
                return
            }

            epoch = generationEpoch.get()
            previousJob = activeJob
            val history = _messages.value
                .filter { !it.isError && it.content.isNotBlank() }
                .map { ChatMessage(role = it.role, content = it.content) } +
                ChatMessage(role = "user", content = trimmed)

            template = backend.activeModel?.promptTemplate ?: PromptTemplate.ZEPHYR
            prompt = template.formatChat(history)

            val userMsg = ChatMessageUi(role = "user", content = trimmed)
            assistantMsgId = UUID.randomUUID().toString()
            val placeholder = ChatMessageUi(
                id = assistantMsgId,
                role = "assistant",
                content = "",
                isStreaming = true
            )
            _messages.update { it + userMsg + placeholder }
            _chatError.value = null

            cancelToken = AtomicBoolean(false)
            activeCancelToken = cancelToken
            _isGenerating.value = true
            val engineToken = activeEngineToken?.value
            val busyByOther = engineInferring.value &&
                engineToken !== cancelToken &&
                !cancellingTokens.any { it === engineToken }
            _isQueued.value = busyByOther

            val job = scope.launch(start = CoroutineStart.LAZY) {
                runChatTurn(
                    epoch = epoch,
                    previousJob = previousJob,
                    assistantMsgId = assistantMsgId,
                    prompt = prompt,
                    template = template,
                    temperature = temperature,
                    maxTokens = maxTokens,
                    cancelToken = cancelToken
                )
            }
            activeJob = job
            job.invokeOnCompletion { cause ->
                synchronized(stateLock) {
                    cancellingTokens.removeAll { it === cancelToken }
                    if (activeJob === job) {
                        activeJob = null
                    }
                    if (activeCancelToken === cancelToken) {
                        activeCancelToken = null
                        _isQueued.value = false
                        _isGenerating.value = false
                    }
                }
                if (cause is CancellationException && epoch == generationEpoch.get()) {
                    val current = _messages.value.firstOrNull { it.id == assistantMsgId }
                    if (current != null && current.isStreaming) {
                        if (current.content.isBlank()) {
                            removeMessage(assistantMsgId)
                        } else {
                            updateAssistantMessage(assistantMsgId) {
                                it.copy(isStreaming = false)
                            }
                        }
                    }
                }
            }
            jobToStart = job
        }
        jobToStart.start()
    }

    private suspend fun runChatTurn(
        epoch: Long,
        previousJob: Job?,
        assistantMsgId: String,
        prompt: String,
        template: PromptTemplate,
        temperature: Float,
        maxTokens: Int,
        cancelToken: AtomicBoolean
    ) {
        val thisJob = currentCoroutineContext()[Job]
        previousJob?.join()

        val chatAcquiredEngine = AtomicBoolean(false)
        val queueWatcher = if (activeEngineToken != null) {
            scope.launch {
                combine(engineInferring, activeEngineToken) { busy, activeTok ->
                    (activeTok === cancelToken) to (busy && !isChatToken(activeTok))
                }.collect { (isMine, queuedBehindOther) ->
                    if (isMine) {
                        chatAcquiredEngine.set(true)
                        if (epoch == generationEpoch.get()) {
                            _isQueued.value = false
                        }
                        coroutineContext.cancel()
                    } else if (!chatAcquiredEngine.get() && epoch == generationEpoch.get()) {
                        _isQueued.value = queuedBehindOther
                    }
                }
            }
        } else {
            scope.launch {
                engineInferring.collect { busy ->
                    if (!chatAcquiredEngine.get() && epoch == generationEpoch.get()) {
                        _isQueued.value = busy
                    }
                }
            }
        }

        val filter = StopSequenceFilter(template.stopStrings)
        val bufferLock = Any()
        val accumulated = StringBuilder()
        var stoppedBySequence = false
        var sawAnyToken = false
        var streamStartMs = 0L
        val requestStartMs = System.currentTimeMillis()

        val flushJob = scope.launch {
            var lastLength = 0
            while (isActive) {
                delay(flushIntervalMs)
                val snapshot = synchronized(bufferLock) {
                    if (accumulated.length != lastLength) {
                        lastLength = accumulated.length
                        accumulated.toString()
                    } else null
                }
                if (snapshot != null && epoch == generationEpoch.get()) {
                    updateAssistantMessage(assistantMsgId) {
                        it.copy(content = snapshot, isStreaming = true)
                    }
                }
            }
        }

        try {
            if (cancelToken.get() || epoch != generationEpoch.get()) {
                if (epoch == generationEpoch.get()) {
                    removeMessage(assistantMsgId)
                }
                return
            }

            val result = backend.runInference(
                prompt = prompt,
                maxTokens = maxTokens,
                temperature = temperature,
                parseSpecial = template.parseSpecial,
                cancelToken = cancelToken
            ) { token ->
                chatAcquiredEngine.set(true)
                queueWatcher.cancel()
                val filtered = filter.push(token)
                synchronized(bufferLock) {
                    if (streamStartMs == 0L) {
                        streamStartMs = System.currentTimeMillis()
                    }
                    sawAnyToken = true
                    if (filtered.textToEmit.isNotEmpty()) {
                        accumulated.append(filtered.textToEmit)
                    }
                    if (filtered.matchedStop) {
                        stoppedBySequence = true
                    }
                }
                if (epoch == generationEpoch.get()) {
                    _isQueued.value = false
                }
                if (filtered.matchedStop) {
                    backend.stopInferenceIfMatching(cancelToken)
                }
            }

            flushJob.cancel()
            queueWatcher.cancel()
            if (epoch == generationEpoch.get()) {
                _isQueued.value = false
            }

            val (wasStoppedBySeq, hadAnyToken, firstTokenMs) = synchronized(bufferLock) {
                Triple(stoppedBySequence, sawAnyToken, streamStartMs)
            }

            if (!wasStoppedBySeq &&
                result.finishReason !in setOf("cancelled", "error", "context_overflow")
            ) {
                if (!hadAnyToken && result.text.isNotEmpty()) {
                    val filtered = filter.push(result.text)
                    synchronized(bufferLock) {
                        if (filtered.textToEmit.isNotEmpty()) {
                            accumulated.append(filtered.textToEmit)
                        }
                        if (!filtered.matchedStop) {
                            accumulated.append(filter.flush())
                        }
                    }
                } else {
                    val tail = filter.flush()
                    if (tail.isNotEmpty()) {
                        synchronized(bufferLock) {
                            accumulated.append(tail)
                        }
                    }
                }
            }

            val finalText = synchronized(bufferLock) { accumulated.toString() }
            val elapsedMs = (System.currentTimeMillis() -
                if (firstTokenMs > 0L) firstTokenMs else requestStartMs).coerceAtLeast(1L)
            val tokPerSec = if (result.completionTokens > 0) {
                result.completionTokens.toFloat() / (elapsedMs / 1000f)
            } else null

            if (epoch == generationEpoch.get()) {
                when (result.finishReason) {
                    "context_overflow" -> {
                        _chatError.value =
                            "Prompt (${result.promptTokens} tokens) exceeds context window. Clear chat or increase Context Window in Config."
                        removeOrMarkError(assistantMsgId, finalText)
                    }
                    "error" -> {
                        _chatError.value = "Inference failed. Ensure a model is loaded and try again."
                        removeOrMarkError(assistantMsgId, finalText)
                    }
                    "cancelled" -> {
                        if (finalText.isBlank()) {
                            removeMessage(assistantMsgId)
                        } else {
                            updateAssistantMessage(assistantMsgId) {
                                it.copy(
                                    content = finalText,
                                    isStreaming = false,
                                    completionTokens = result.completionTokens.takeIf { c -> c > 0 },
                                    tokensPerSec = tokPerSec,
                                    durationMs = elapsedMs
                                )
                            }
                        }
                    }
                    else -> {
                        updateAssistantMessage(assistantMsgId) {
                            it.copy(
                                content = finalText,
                                isStreaming = false,
                                completionTokens = result.completionTokens,
                                tokensPerSec = tokPerSec,
                                durationMs = elapsedMs
                            )
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            if (epoch == generationEpoch.get()) {
                val partial = synchronized(bufferLock) { accumulated.toString() }
                if (partial.isBlank()) {
                    removeMessage(assistantMsgId)
                } else {
                    updateAssistantMessage(assistantMsgId) {
                        it.copy(content = partial, isStreaming = false)
                    }
                }
            }
            throw e
        } catch (e: Exception) {
            if (epoch == generationEpoch.get()) {
                _chatError.value = e.message ?: "Chat inference failed"
                val partial = synchronized(bufferLock) { accumulated.toString() }
                removeOrMarkError(assistantMsgId, partial)
            }
        } finally {
            flushJob.cancel()
            queueWatcher.cancel()
            synchronized(stateLock) {
                cancellingTokens.removeAll { it === cancelToken }
                if (activeJob === thisJob) {
                    activeJob = null
                }
                if (activeCancelToken === cancelToken) {
                    activeCancelToken = null
                    _isQueued.value = false
                    _isGenerating.value = false
                }
            }
        }
    }

    fun stopGeneration() {
        val tokenToCancel: AtomicBoolean?
        val jobToCancelIfQueued: Job?
        synchronized(stateLock) {
            tokenToCancel = activeCancelToken
            val notOwningEngine = _isQueued.value ||
                (activeEngineToken != null && activeCancelToken != null && activeEngineToken.value !== activeCancelToken)
            jobToCancelIfQueued = if (notOwningEngine) activeJob else null
        }
        tokenToCancel?.let { backend.stopInferenceIfMatching(it) }
        if (jobToCancelIfQueued != null) {
            _isQueued.value = false
            jobToCancelIfQueued.cancel()
        }
    }

    fun clearChat() {
        val tokenToCancel: AtomicBoolean?
        val jobToCancelIfQueued: Job?
        synchronized(stateLock) {
            generationEpoch.incrementAndGet()
            tokenToCancel = activeCancelToken
            if (tokenToCancel != null) {
                cancellingTokens.add(tokenToCancel)
            }
            val notOwningEngine = _isQueued.value ||
                (activeEngineToken != null && tokenToCancel != null && activeEngineToken.value !== tokenToCancel)
            jobToCancelIfQueued = if (notOwningEngine) activeJob else null
            activeCancelToken = null
            _isQueued.value = false
            _isGenerating.value = false
        }
        tokenToCancel?.let { backend.stopInferenceIfMatching(it) }
        jobToCancelIfQueued?.cancel()
        _messages.value = emptyList()
        _chatError.value = null
    }

    fun clearError() {
        _chatError.value = null
    }

    private fun updateAssistantMessage(
        id: String,
        transform: (ChatMessageUi) -> ChatMessageUi
    ) {
        _messages.update { list ->
            list.map { msg -> if (msg.id == id) transform(msg) else msg }
        }
    }

    private fun removeMessage(id: String) {
        _messages.update { list -> list.filterNot { it.id == id } }
    }

    private fun removeOrMarkError(id: String, partialText: String) {
        if (partialText.isBlank()) {
            removeMessage(id)
        } else {
            updateAssistantMessage(id) {
                it.copy(content = partialText, isStreaming = false, isError = true)
            }
        }
    }
}
