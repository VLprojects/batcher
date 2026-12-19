package pro.vlprojects.batcher.unit.handle

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.handle.AsyncBatchHandler
import pro.vlprojects.batcher.handle.async
import pro.vlprojects.batcher.handle.overflow.DiscardOverflowPolicy
import pro.vlprojects.batcher.handle.overflow.FallbackOverflowPolicy
import pro.vlprojects.batcher.handle.overflow.OverflowPolicy
import pro.vlprojects.batcher.handle.overflow.SynchronousOverflowPolicy
import pro.vlprojects.batcher.handle.recovering
import pro.vlprojects.batcher.unit.TestRecord
import pro.vlprojects.batcher.unit.awaitUntil
import java.util.concurrent.CountDownLatch
import java.util.concurrent.RejectedExecutionException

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
        val handler = startHandler(delegate, queueCapacity = 3)
        val batches = List(3) { index -> Batch.of(listOf(TestRecord("record $index"))) }

        batches.forEach(handler::handle)
        handler.stop()

        assertEquals(batches.map(Batch<TestRecord>::records), delegate.handled)
        assertEquals(listOf("start", "stop"), delegate.events)
    }

    @Test
    fun `a batch no recovery policy recovers does not stop the handling`() {
        val delegate = ScriptedHandler { attempt -> check(attempt != batch) { "Insert failed" } }
        val handler = startHandler(delegate)
        val next = Batch.of(listOf(TestRecord("next")))

        handler.handle(batch)
        handler.handle(next)

        awaitUntil { delegate.handled.isNotEmpty() }
        assertEquals(listOf(next.records), delegate.handled)
    }

    @Test
    fun `a full queue handles the batch on the caller thread by default`() {
        val delegate = ScriptedHandler { awaitReleaseOnHandlerThread() }
        val handler = fillQueue(delegate, listOf(SynchronousOverflowPolicy()))

        handler.handle(batch)

        assertEquals(Thread.currentThread().name, delegate.threads.last())
    }

    @Test
    fun `a full queue hands the batch to the fallback under the fallback policy`() {
        val fallback = RecordingFallback()
        val handler = fillQueue(ScriptedHandler { release.await() }, listOf(FallbackOverflowPolicy(fallback)))

        handler.handle(batch)

        assertEquals(listOf(batch.records), fallback.handled)
    }

    @Test
    fun `a failed overflow policy passes the batch to the next one`() {
        val fallback = RecordingFallback(failure = IllegalStateException("Fallback is unavailable"))
        val policies = listOf(FallbackOverflowPolicy(fallback), DiscardOverflowPolicy())
        val handler = fillQueue(ScriptedHandler { release.await() }, policies)

        assertDoesNotThrow { handler.handle(batch) }
        assertEquals(listOf(batch.records), fallback.handled)
    }

    @Test
    fun `a full queue rejects the batch when no overflow policy takes it`() {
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
        assertThrows<IllegalArgumentException> { createHandler(ScriptedHandler(), queueCapacity = 0) }
    }

    private fun awaitReleaseOnHandlerThread() {
        if (Thread.currentThread().name == "test-handle") {
            release.await()
        }
    }

    private fun fillQueue(
        delegate: ScriptedHandler,
        overflowPolicies: List<OverflowPolicy<TestRecord>>,
    ) = startHandler(delegate, queueCapacity = 1, overflowPolicies = overflowPolicies).apply {
        handle(batch)
        awaitUntil { delegate.attempted.isNotEmpty() }
        handle(batch)
    }

    private fun startHandler(
        delegate: ScriptedHandler,
        queueCapacity: Int = 10,
        overflowPolicies: List<OverflowPolicy<TestRecord>> = listOf(SynchronousOverflowPolicy()),
    ) = createHandler(delegate, queueCapacity, overflowPolicies).apply { start() }

    private fun createHandler(
        delegate: ScriptedHandler,
        queueCapacity: Int = 10,
        overflowPolicies: List<OverflowPolicy<TestRecord>> = listOf(SynchronousOverflowPolicy()),
    ) = delegate
        .recovering(emptyList())
        .async(queueCapacity, testThreadFactory(), overflowPolicies)
        .also(handlers::add)
}
