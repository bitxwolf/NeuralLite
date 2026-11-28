package com.neurallite.app.viewmodel

import com.neurallite.app.engine.InferenceResult
import com.neurallite.app.models.ModelCatalog
import com.neurallite.app.models.ModelInfo
import com.neurallite.app.server.InferenceBackend
import com.neurallite.app.server.NeuralliteServerService
import com.neurallite.app.ui.screens.MessageSegment
import com.neurallite.app.ui.screens.parseMessageSegments
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class ChatControllerTest {

    private class FakeBackend : InferenceBackend {
        override var isLoaded: Boolean = true
        override var modelInfoJson: String? = null
        override var activeModel: ModelInfo? = ModelCatalog.models.first()

        val inferenceMutex = Mutex()
        val capturedPrompts = mutableListOf<String>()
        var lastCancelToken: AtomicBoolean? = null
        var stopCurrentCalls = AtomicInteger(0)
        var stopIfMatchingCalls = AtomicInteger(0)
        var lastStoppedMatchingToken: AtomicBoolean? = null

        var script: suspend (
            prompt: String,
            cancelToken: AtomicBoolean,
            onToken: (String) -> Unit
        ) -> InferenceResult = { _, _, onToken ->
            onToken("Hello")
            onToken(" world")
            InferenceResult("Hello world", promptTokens = 8, completionTokens = 2, finishReason = "stop")
        }

        override suspend fun runInference(
            prompt: String,
            maxTokens: Int,
            temperature: Float,
            parseSpecial: Boolean,
            cancelToken: AtomicBoolean,
            onToken: (String) -> Unit
        ): InferenceResult {
            return inferenceMutex.withLock {
                capturedPrompts.add(prompt)
                lastCancelToken = cancelToken
                script(prompt, cancelToken, onToken)
            }
        }

        override fun stopCurrentInference() {
            stopCurrentCalls.incrementAndGet()
        }

        override fun stopInferenceIfMatching(cancelToken: AtomicBoolean) {
            cancelToken.set(true)
            stopIfMatchingCalls.incrementAndGet()
            lastStoppedMatchingToken = cancelToken
        }
    }

    private lateinit var backend: FakeBackend
    private lateinit var engineInferring: MutableStateFlow<Boolean>
    private lateinit var scope: CoroutineScope
    private lateinit var controller: ChatController

    @Before
    fun setUp() {
        NeuralliteServerService.clearServerEvents()
        backend = FakeBackend()
        engineInferring = MutableStateFlow(false)
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        controller = ChatController(
            backend = backend,
            engineInferring = engineInferring,
            scope = scope,
            flushIntervalMs = 10L
        )
    }

    @After
    fun tearDown() {
        scope.cancel()
        NeuralliteServerService.clearServerEvents()
    }

    private suspend fun awaitNotGenerating() {
        val deadline = System.currentTimeMillis() + 3000L
        while (controller.isGenerating.value && System.currentTimeMillis() < deadline) {
            delay(10)
        }
        assertFalse("ChatController remained generating past timeout", controller.isGenerating.value)
    }

    @Test
    fun `multi-turn chat uses active model PromptTemplate, strips stops, records tok per sec, and emits zero server events`() = runBlocking {
        backend.activeModel = ModelCatalog.getModelById("gemma2b_q4ks")
        backend.script = { _, _, onToken ->
            onToken("On-device ")
            delay(25)
            onToken("answer<end_of_turn>extra")
            InferenceResult("", promptTokens = 10, completionTokens = 4, finishReason = "stop")
        }

        controller.sendMessage("First question", temperature = 0.7f, maxTokens = 256)
        awaitNotGenerating()

        val msgsTurn1 = controller.messages.value
        assertEquals(2, msgsTurn1.size)
        assertEquals("user", msgsTurn1[0].role)
        assertEquals("First question", msgsTurn1[0].content)
        assertEquals("assistant", msgsTurn1[1].role)
        assertEquals("On-device answer", msgsTurn1[1].content)
        assertFalse(msgsTurn1[1].isStreaming)
        assertEquals(4, msgsTurn1[1].completionTokens)
        assertNotNull(msgsTurn1[1].tokensPerSec)
        assertTrue(msgsTurn1[1].tokensPerSec!! > 0f)

        // Second turn includes formatted conversation history
        backend.script = { _, _, onToken ->
            onToken("Follow up ok")
            InferenceResult("", promptTokens = 20, completionTokens = 3, finishReason = "stop")
        }
        controller.sendMessage("Second question", temperature = 0.7f, maxTokens = 256)
        awaitNotGenerating()

        val secondPrompt = backend.capturedPrompts[1]
        assertTrue(secondPrompt.contains("<start_of_turn>user\nFirst question<end_of_turn>"))
        assertTrue(secondPrompt.contains("<start_of_turn>model\nOn-device answer<end_of_turn>"))
        assertTrue(secondPrompt.contains("<start_of_turn>user\nSecond question<end_of_turn>"))
        assertTrue(secondPrompt.endsWith("<start_of_turn>model\n"))

        // Zero collision with HTTP Server Request Log or counters
        assertEquals(0, NeuralliteServerService.totalRequests.value)
        assertTrue(NeuralliteServerService.serverEvents.value.isEmpty())
    }

    @Test
    fun `stopChatGeneration cancels only via stopInferenceIfMatching without calling stopCurrentInference`() = runBlocking {
        val started = CountDownLatch(1)
        backend.script = { _, cancelToken, onToken ->
            onToken("Partial ")
            started.countDown()
            val deadline = System.currentTimeMillis() + 3000L
            while (!cancelToken.get() && System.currentTimeMillis() < deadline) {
                delay(10)
            }
            InferenceResult("Partial ", promptTokens = 5, completionTokens = 1, finishReason = "cancelled")
        }

        controller.sendMessage("Stream something long", temperature = 0.7f, maxTokens = 512)
        assertTrue(started.await(3, TimeUnit.SECONDS))

        controller.stopGeneration()
        awaitNotGenerating()

        assertEquals(0, backend.stopCurrentCalls.get())
        assertTrue(backend.stopIfMatchingCalls.get() >= 1)
        assertEquals(backend.lastCancelToken, backend.lastStoppedMatchingToken)
        val assistant = controller.messages.value.last()
        assertEquals("Partial ", assistant.content)
        assertFalse(assistant.isStreaming)
    }

    @Test
    fun `chat queues cleanly while server holds inference mutex and resumes after server completes`() = runBlocking {
        val serverCancelToken = AtomicBoolean(false)
        val serverStarted = CountDownLatch(1)
        val releaseServer = CountDownLatch(1)

        // Hold backend mutex like an active HTTP server request
        val serverResultFuture = java.util.concurrent.CompletableFuture<InferenceResult>()
        Thread {
            runBlocking {
                val res = backend.runInference("http prompt", 32, 0.7f, false, serverCancelToken) {
                    engineInferring.value = true
                    serverStarted.countDown()
                    releaseServer.await(3, TimeUnit.SECONDS)
                    engineInferring.value = false
                }
                serverResultFuture.complete(res)
            }
        }.start()
        assertTrue(serverStarted.await(3, TimeUnit.SECONDS))

        // Send Chat prompt while server holds the engine
        controller.sendMessage("Queued prompt", temperature = 0.7f, maxTokens = 128)
        assertTrue(controller.isGenerating.value)
        assertTrue(controller.isQueued.value)

        // Release server request; server token was NOT cancelled
        releaseServer.countDown()
        val serverRes = serverResultFuture.get(3, TimeUnit.SECONDS)
        assertEquals("stop", serverRes.finishReason)
        assertFalse(serverCancelToken.get())

        awaitNotGenerating()
        assertFalse(controller.isQueued.value)
        assertEquals("Hello world", controller.messages.value.last().content)
    }

    @Test
    fun `unloaded model and context_overflow surface friendly errors without leaving stuck state`() = runBlocking {
        backend.isLoaded = false
        controller.sendMessage("Hello?", temperature = 0.7f, maxTokens = 128)
        assertFalse(controller.isGenerating.value)
        assertTrue(controller.messages.value.isEmpty())
        assertTrue(controller.chatError.value?.contains("No model loaded") == true)

        controller.clearError()
        assertNull(controller.chatError.value)

        backend.isLoaded = true
        backend.script = { _, _, _ ->
            InferenceResult("", promptTokens = 2048, completionTokens = 0, finishReason = "context_overflow")
        }
        controller.sendMessage("Too long prompt", temperature = 0.7f, maxTokens = 128)
        awaitNotGenerating()
        assertTrue(controller.chatError.value?.contains("exceeds context window") == true)
        // Only user message remains; empty assistant placeholder is removed
        assertEquals(1, controller.messages.value.size)
        assertEquals("user", controller.messages.value[0].role)
    }

    @Test
    fun `blank input is ignored and stopping while queued frees chat without cancelling server`() = runBlocking {
        controller.sendMessage("   \n\t  ", temperature = 0.7f, maxTokens = 128)
        assertTrue(controller.messages.value.isEmpty())
        assertTrue(backend.capturedPrompts.isEmpty())

        val serverCancelToken = AtomicBoolean(false)
        val serverStarted = CountDownLatch(1)
        val releaseServer = CountDownLatch(1)

        val serverFuture = java.util.concurrent.CompletableFuture<InferenceResult>()
        Thread {
            runBlocking {
                val res = backend.runInference("http prompt", 32, 0.7f, false, serverCancelToken) {
                    engineInferring.value = true
                    serverStarted.countDown()
                    releaseServer.await(3, TimeUnit.SECONDS)
                    engineInferring.value = false
                }
                serverFuture.complete(res)
            }
        }.start()
        assertTrue(serverStarted.await(3, TimeUnit.SECONDS))

        controller.sendMessage("Queued then cancelled", temperature = 0.7f, maxTokens = 128)
        assertTrue(controller.isQueued.value)
        assertTrue(controller.isGenerating.value)

        // Stop while still queued behind server
        controller.stopGeneration()
        awaitNotGenerating()
        assertFalse(controller.isQueued.value)
        assertFalse(serverCancelToken.get())
        assertEquals(0, backend.stopCurrentCalls.get())

        // User prompt remains, empty assistant placeholder was cleaned up
        assertEquals(1, controller.messages.value.size)
        assertEquals("user", controller.messages.value[0].role)

        // Clear chat resets conversation cleanly
        controller.clearChat()
        assertTrue(controller.messages.value.isEmpty())

        releaseServer.countDown()
        assertEquals("stop", serverFuture.get(3, TimeUnit.SECONDS).finishReason)
    }

    @Test
    fun `clearChat while generating immediately allows sending next message without dropping it`() = runBlocking {
        val turn1Started = CountDownLatch(1)
        val allowTurn1Exit = CountDownLatch(1)
        backend.script = { prompt, cancelToken, onToken ->
            if (prompt.contains("Turn 1")) {
                onToken("Stale ")
                turn1Started.countDown()
                allowTurn1Exit.await(3, TimeUnit.SECONDS)
                InferenceResult("Stale ", promptTokens = 4, completionTokens = 1, finishReason = if (cancelToken.get()) "cancelled" else "stop")
            } else {
                onToken("Fresh reply")
                InferenceResult("Fresh reply", promptTokens = 4, completionTokens = 2, finishReason = "stop")
            }
        }

        controller.sendMessage("Turn 1", temperature = 0.7f, maxTokens = 128)
        assertTrue(turn1Started.await(3, TimeUnit.SECONDS))

        // Clear chat while Turn 1 is still unwinding inside native inference
        controller.clearChat()
        assertTrue(controller.messages.value.isEmpty())
        assertFalse(controller.isGenerating.value)

        // Immediately send Turn 2 before Turn 1 exits backend.runInference
        controller.sendMessage("Turn 2", temperature = 0.7f, maxTokens = 128)
        assertEquals(2, controller.messages.value.size)
        assertEquals("Turn 2", controller.messages.value[0].content)
        assertTrue(controller.isGenerating.value)

        allowTurn1Exit.countDown()
        awaitNotGenerating()

        assertEquals(2, controller.messages.value.size)
        assertEquals("Fresh reply", controller.messages.value[1].content)
        assertFalse(controller.messages.value[1].isStreaming)
    }

    @Test
    fun `activeEngineToken tracking keeps isQueued true across server preemption and clears on chat prefill`() = runBlocking {
        val activeEngineToken = MutableStateFlow<AtomicBoolean?>(null)
        val trackedController = ChatController(
            backend = backend,
            engineInferring = engineInferring,
            scope = scope,
            flushIntervalMs = 10L,
            activeEngineToken = activeEngineToken
        )

        val serverToken1 = AtomicBoolean(false)
        val serverToken2 = AtomicBoolean(false)
        val server1Entered = CountDownLatch(1)
        val releaseServer1 = CountDownLatch(1)
        val prefillEntered = CountDownLatch(1)
        val releasePrefill = CountDownLatch(1)

        backend.script = { _, _, onToken ->
            onToken("s1")
            InferenceResult("s1", promptTokens = 2, completionTokens = 1, finishReason = "stop")
        }

        // Hold backend mutex while simulating Server #1 -> Server #2 handoff
        val server1Done = CountDownLatch(1)
        Thread {
            runBlocking {
                backend.runInference("s1", 16, 0.7f, false, serverToken1) {
                    engineInferring.value = true
                    activeEngineToken.value = serverToken1
                    server1Entered.countDown()
                    releaseServer1.await(3, TimeUnit.SECONDS)
                    // Server #1 briefly releases & Server #2 takes over before Chat
                    engineInferring.value = false
                    activeEngineToken.value = null
                    engineInferring.value = true
                    activeEngineToken.value = serverToken2
                    Thread.sleep(50)
                }
                server1Done.countDown()
            }
        }.start()

        assertTrue(server1Entered.await(3, TimeUnit.SECONDS))
        backend.script = { _, cancelToken, onToken ->
            activeEngineToken.value = cancelToken
            engineInferring.value = true
            prefillEntered.countDown()
            releasePrefill.await(3, TimeUnit.SECONDS)
            onToken("Prefilled answer")
            activeEngineToken.value = null
            engineInferring.value = false
            InferenceResult("Prefilled answer", promptTokens = 10, completionTokens = 2, finishReason = "stop")
        }

        trackedController.sendMessage("Queued with preemption", temperature = 0.7f, maxTokens = 128)
        assertTrue(trackedController.isQueued.value)
        assertFalse(trackedController.isChatToken(serverToken1))
        assertFalse(trackedController.isChatToken(serverToken2))

        releaseServer1.countDown()
        assertTrue(server1Done.await(3, TimeUnit.SECONDS))
        assertTrue(prefillEntered.await(3, TimeUnit.SECONDS))

        // Wait briefly for queueWatcher to observe activeEngineToken === chatCancelToken BEFORE first token
        val deadline = System.currentTimeMillis() + 2000L
        while (trackedController.isQueued.value && System.currentTimeMillis() < deadline) {
            delay(10)
        }
        assertFalse("isQueued must clear as soon as Chat owns activeEngineToken during prefill", trackedController.isQueued.value)
        assertTrue(trackedController.isChatToken(activeEngineToken.value))

        releasePrefill.countDown()
        val doneDeadline = System.currentTimeMillis() + 3000L
        while (trackedController.isGenerating.value && System.currentTimeMillis() < doneDeadline) {
            delay(10)
        }
        assertFalse(trackedController.isGenerating.value)
        assertEquals("Prefilled answer", trackedController.messages.value.last().content)
    }

    @Test
    fun `parseMessageSegments distinguishes fenced blocks, single-line fences, and streaming fences`() {
        val standard = parseMessageSegments("Intro\n```kotlin\nval x = 1\n```\nOutro")
        assertEquals(
            listOf(
                MessageSegment.Prose("Intro"),
                MessageSegment.Code("kotlin", "val x = 1"),
                MessageSegment.Prose("Outro")
            ),
            standard
        )

        val singleLine = parseMessageSegments("Use ```val x = 1``` here")
        assertEquals(
            listOf(
                MessageSegment.Prose("Use"),
                MessageSegment.Code("", "val x = 1"),
                MessageSegment.Prose("here")
            ),
            singleLine
        )

        val streamingFence = parseMessageSegments("Here:\n```python\nprint(42)")
        assertEquals(
            listOf(
                MessageSegment.Prose("Here:"),
                MessageSegment.Code("python", "print(42)")
            ),
            streamingFence
        )

        val streamingLangOnly = parseMessageSegments("```rust")
        assertEquals(
            listOf(MessageSegment.Code("rust", "")),
            streamingLangOnly
        )
    }
}
