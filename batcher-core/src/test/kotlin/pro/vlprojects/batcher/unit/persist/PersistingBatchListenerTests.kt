package pro.vlprojects.batcher.unit.persist

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.persist.BatchPersister
import pro.vlprojects.batcher.persist.PersistingBatchListener
import pro.vlprojects.batcher.unit.TestRecord
import pro.vlprojects.batcher.unit.awaitUntil
import java.util.concurrent.CountDownLatch
import java.util.concurrent.RejectedExecutionException

class PersistingBatchListenerTests {

    private val first = TestRecord("first")

    private val second = TestRecord("second")

    private val batch = Batch.of(listOf(first, second))

    private val fallback = RecordingFallback()

    private var listener: PersistingBatchListener<TestRecord>? = null

    @AfterEach
    fun stopListener() {
        listener?.runCatching(PersistingBatchListener<TestRecord>::stop)
    }

    @Test
    fun `a batch is persisted whole`() {
        val persister = RecordingPersister()
        val listener = startListener(persister)

        listener.handle(batch)

        awaitUntil { persister.persisted.isNotEmpty() }
        assertEquals(listOf(listOf(first, second)), persister.persisted)
        assertEquals(emptyList<Any>(), fallback.handled)
    }

    @Test
    fun `a batch that fails whole is persisted record by record`() {
        val persister = RecordingPersister { attempt -> check(attempt.size == 1) { "Statement failed" } }
        val listener = startListener(persister)

        listener.handle(batch)

        awaitUntil { persister.persisted.size == 2 }
        assertEquals(listOf(listOf(first), listOf(second)), persister.persisted)
        assertEquals(emptyList<Any>(), fallback.handled)
    }

    @Test
    fun `a record that fails on its own goes to the fallback`() {
        val persister =
            RecordingPersister { attempt -> check(attempt.records == listOf(second)) { "Statement failed" } }
        val listener = startListener(persister)

        listener.handle(batch)

        awaitUntil { fallback.handled.isNotEmpty() }
        assertEquals(listOf(listOf(second)), persister.persisted)
        assertEquals(listOf(listOf(first)), fallback.handled)
    }

    @Test
    fun `an interrupted batch goes to the fallback whole`() {
        val persister = RecordingPersister { throw InterruptedException("Persisting interrupted") }
        val listener = startListener(persister)

        listener.handle(batch)

        awaitUntil { fallback.handled.isNotEmpty() }
        assertEquals(listOf(listOf(first, second)), persister.attempted)
        assertEquals(listOf(listOf(first, second)), fallback.handled)
    }

    @Test
    fun `an interruption record by record hands the rest of the records to the fallback`() {
        val third = TestRecord("third")
        val persister = RecordingPersister { attempt ->
            when (attempt.records) {
                listOf(second) -> {
                    throw InterruptedException("Persisting interrupted")
                }

                listOf(first) -> {}

                else -> {
                    error("Statement failed")
                }
            }
        }
        val listener = startListener(persister)

        listener.handle(Batch.of(listOf(first, second, third)))

        awaitUntil { fallback.handled.isNotEmpty() }
        assertEquals(listOf(listOf(first)), persister.persisted)
        assertEquals(listOf(listOf(second, third)), fallback.handled)
    }

    @Test
    fun `a failing fallback does not stop the persisting`() {
        val failingFallback = RecordingFallback(failure = IllegalStateException("Fallback is unavailable"))
        val persister = RecordingPersister { attempt -> check(attempt.records != listOf(first)) { "Statement failed" } }
        val listener = startListener(persister, failingFallback)
        val next = Batch.of(listOf(TestRecord("next")))

        listener.handle(Batch.of(listOf(first)))
        listener.handle(next)

        awaitUntil { persister.persisted.isNotEmpty() }
        assertEquals(listOf(next.records), persister.persisted)
        assertEquals(listOf(listOf(first)), failingFallback.handled)
    }

    @Test
    fun `stopping persists the queued batches`() {
        val persister = RecordingPersister { Thread.sleep(20) }
        val listener = startListener(persister, queueCapacity = 3)
        val batches = List(3) { index -> Batch.of(listOf(TestRecord("record $index"))) }

        batches.forEach(listener::handle)
        listener.stop()

        assertEquals(batches.map(Batch<TestRecord>::records), persister.persisted)
    }

    @Test
    fun `a full queue rejects the batch`() {
        val release = CountDownLatch(1)
        val persister = RecordingPersister { release.await() }
        val listener = startListener(persister, queueCapacity = 1)
        listener.handle(batch)
        awaitUntil { persister.attempted.isNotEmpty() }
        listener.handle(batch)

        assertThrows<RejectedExecutionException> { listener.handle(batch) }
        release.countDown()
    }

    @Test
    fun `nothing is handled before the listener is started`() {
        val listener = createListener(RecordingPersister())

        assertThrows<IllegalStateException> { listener.handle(batch) }
    }

    @Test
    fun `nothing is handled once the listener is stopped`() {
        val listener = startListener(RecordingPersister())
        listener.stop()

        assertThrows<IllegalStateException> { listener.handle(batch) }
    }

    @Test
    fun `a stopped listener cannot be started again`() {
        val listener = startListener(RecordingPersister())
        listener.stop()

        assertThrows<IllegalStateException> { listener.start() }
    }

    @Test
    fun `the queue capacity must be positive`() {
        assertThrows<IllegalArgumentException> { createListener(RecordingPersister(), queueCapacity = 0) }
    }

    private fun startListener(
        persister: BatchPersister<TestRecord>,
        fallback: RecordingFallback = this.fallback,
        queueCapacity: Int = 10,
    ) = createListener(persister, fallback, queueCapacity).apply { start() }

    private fun createListener(
        persister: BatchPersister<TestRecord>,
        fallback: RecordingFallback = this.fallback,
        queueCapacity: Int = 10,
    ) = PersistingBatchListener(persister, fallback, queueCapacity, testThreadFactory())
        .also { created -> listener = created }
}
