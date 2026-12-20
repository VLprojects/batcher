package pro.vlprojects.batcher.unit.handle

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.slf4j.event.Level
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.handle.AsyncBatchHandler
import pro.vlprojects.batcher.handle.async
import pro.vlprojects.batcher.handle.recovering
import pro.vlprojects.batcher.overload.BackPressure
import pro.vlprojects.batcher.overload.DiscardBackPressure
import pro.vlprojects.batcher.overload.FallbackBackPressure
import pro.vlprojects.batcher.unit.TestRecord
import pro.vlprojects.batcher.unit.awaitUntil
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit

class AsyncBatchHandlerTests {

    private val batch = Batch.of(listOf(TestRecord("first"), TestRecord("second")))

    private val release = CountDownLatch(1)

    private val handlers = mutableListOf<AsyncBatchHandler<TestRecord>>()

    @AfterEach
    fun stopHandlers() {
        release.countDown()
        handlers.forEach { handler -> handler.runCatching(AsyncBatchHandler<TestRecord>::stop) }
    }

    @Test
    fun `a batch is handled on the thread of the handler`() {
        val delegate = ScriptedHandler()
        val handler = startHandler(delegate)

        handler.handle(batch)

        awaitUntil { delegate.handled.isNotEmpty() }
        assertEquals(listOf("test-handle"), delegate.threads)
    }

    @Test
    fun `stopping handles the queued batches before it stops the delegate`() {
        val delegate = ScriptedHandler { Thread.sleep(20) }
        val handler = startHandler(delegate, capacity = 3)
        val batches = List(3) { index -> Batch.of(listOf(TestRecord("record $index"))) }

        batches.forEach(handler::handle)
        handler.stop()

        assertEquals(batches.map(Batch<TestRecord>::records), delegate.handled)
        assertEquals(listOf("start", "stop"), delegate.events)
    }

    @Test
    fun `a batch no recovery policy recovers does not stop the handling`() {
        val delegate = ScriptedHandler { attempt -> check(attempt != batch.records) { "Insert failed" } }
        val handler = startHandler(delegate)
        val next = Batch.of(listOf(TestRecord("next")))

        handler.handle(batch)
        handler.handle(next)

        awaitUntil { delegate.handled.isNotEmpty() }
        assertEquals(listOf(next.records), delegate.handled)
    }

    @Test
    fun `a full queue deflects the batch to the fallback`() {
        val fallback = RecordingFallback()
        val handler = fillQueue(ScriptedHandler { release.await() }, listOf(FallbackBackPressure(fallback)))

        handler.handle(batch)

        assertEquals(listOf(batch.records), fallback.handled)
    }

    @Test
    fun `a full queue takes the batch once the thread frees a slot within the offer timeout`() {
        val fallback = RecordingFallback()
        val delegate = ScriptedHandler { release.await() }
        val policies = listOf(FallbackBackPressure(fallback))
        val handler = fillQueue(delegate, policies, offerTimeout = Duration.ofSeconds(5))

        val handled = CompletableFuture.runAsync { handler.handle(batch) }
        Thread.sleep(50)

        assertFalse(handled.isDone)

        release.countDown()
        handled.get(5, TimeUnit.SECONDS)

        awaitUntil { delegate.handled.size == 3 }
        assertEquals(emptyList<Any>(), fallback.handled)
    }

    @Test
    fun `a full queue deflects the batch once the offer timeout has passed`() {
        val fallback = RecordingFallback()
        val policies = listOf(FallbackBackPressure(fallback))
        val handler = fillQueue(ScriptedHandler { release.await() }, policies, offerTimeout = Duration.ofMillis(20))

        handler.handle(batch)

        assertEquals(listOf(batch.records), fallback.handled)
    }

    @Test
    fun `a failed back pressure passes the batch to the next one`() {
        val fallback = RecordingFallback(failure = IllegalStateException("Fallback is unavailable"))
        val policies = listOf(FallbackBackPressure(fallback), DiscardBackPressure(Level.WARN))
        val handler = fillQueue(ScriptedHandler { release.await() }, policies)

        assertDoesNotThrow { handler.handle(batch) }
        assertEquals(listOf(batch.records), fallback.handled)
    }

    @Test
    fun `a full queue rejects the batch when no back pressure deflects it`() {
        val handler = fillQueue(ScriptedHandler { release.await() }, emptyList())

        assertThrows<RejectedExecutionException> { handler.handle(batch) }
    }

    @Test
    fun `nothing is handled before the handler is started`() {
        val handler = createHandler(ScriptedHandler())

        assertThrows<IllegalStateException> { handler.handle(batch) }
    }

    @Test
    fun `nothing is handled once the handler is stopped`() {
        val handler = startHandler(ScriptedHandler())
        handler.stop()

        assertThrows<IllegalStateException> { handler.handle(batch) }
    }

    @Test
    fun `a stopped handler cannot be started again`() {
        val handler = startHandler(ScriptedHandler())
        handler.stop()

        assertThrows<IllegalStateException> { handler.start() }
    }

    @Test
    fun `the queue capacity must be positive`() {
        assertThrows<IllegalArgumentException> { createHandler(ScriptedHandler(), capacity = 0) }
    }

    @Test
    fun `the offer timeout must not be negative`() {
        assertThrows<IllegalArgumentException> {
            createHandler(ScriptedHandler(), offerTimeout = Duration.ofMillis(-1))
        }
    }

    private fun fillQueue(
        delegate: ScriptedHandler,
        policies: List<BackPressure<TestRecord>>,
        offerTimeout: Duration = Duration.ZERO,
    ) = startHandler(delegate, capacity = 1, offerTimeout = offerTimeout, policies = policies).apply {
        handle(batch)
        awaitUntil { delegate.attempted.isNotEmpty() }
        handle(Batch.of(listOf(TestRecord("queued"))))
    }

    private fun startHandler(
        delegate: ScriptedHandler,
        capacity: Int = 10,
        offerTimeout: Duration = Duration.ZERO,
        policies: List<BackPressure<TestRecord>> = emptyList(),
    ) = createHandler(delegate, capacity, offerTimeout, policies).apply { start() }

    private fun createHandler(
        delegate: ScriptedHandler,
        capacity: Int = 10,
        offerTimeout: Duration = Duration.ZERO,
        policies: List<BackPressure<TestRecord>> = emptyList(),
    ) = delegate
        .recovering(emptyList())
        .async(capacity, offerTimeout, testThreadFactory(), policies)
        .also(handlers::add)
}
