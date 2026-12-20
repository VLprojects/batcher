package pro.vlprojects.batcher.unit.handle

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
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
import java.util.concurrent.CountDownLatch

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

        val unhandled = handler.handle(batch)

        awaitUntil { delegate.handled.isNotEmpty() }
        assertTrue(unhandled.isEmpty())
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

        val unhandled = handler.handle(batch)

        assertTrue(unhandled.isEmpty())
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
    fun `a full queue returns the whole batch when no back pressure deflects it`() {
        val handler = fillQueue(ScriptedHandler { release.await() }, emptyList())

        val unhandled = handler.handle(batch)

        assertEquals(batch, unhandled)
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

    private fun fillQueue(
        delegate: ScriptedHandler,
        policies: List<BackPressure<TestRecord>>,
    ) = startHandler(delegate, capacity = 1, policies = policies).apply {
        handle(batch)
        awaitUntil { delegate.attempted.isNotEmpty() }
        handle(Batch.of(listOf(TestRecord("queued"))))
    }

    private fun startHandler(
        delegate: ScriptedHandler,
        capacity: Int = 10,
        policies: List<BackPressure<TestRecord>> = emptyList(),
    ) = createHandler(delegate, capacity, policies).apply { start() }

    private fun createHandler(
        delegate: ScriptedHandler,
        capacity: Int = 10,
        policies: List<BackPressure<TestRecord>> = emptyList(),
    ) = delegate
        .recovering(emptyList())
        .async(capacity, testThreadFactory(), policies)
        .also(handlers::add)
}
