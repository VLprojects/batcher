package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.buffer.InMemoryRecordBuffer
import pro.vlprojects.batcher.buffer.admission.CapacityAdmissionPolicy
import pro.vlprojects.batcher.buffer.usage.RecordCountUsage
import pro.vlprojects.batcher.buffer.usage.RecordWaitUsage
import pro.vlprojects.batcher.unit.TestRecord
import java.time.Duration
import java.time.Instant
import java.time.InstantSource

class InMemoryRecordBufferTests {

    private val now = Instant.parse("2026-10-21T10:00:10Z")

    private val count = RecordCountUsage()

    private val wait = RecordWaitUsage(InstantSource.fixed(now))

    @Test
    fun `records within the capacity are offered`() {
        val buffer = startBuffer(capacity = 2)

        assertTrue(buffer.offer(listOf(TestRecord("first"), TestRecord("second"))))
        assertEquals(2, count.measure())
    }

    @Test
    fun `records past the capacity are refused all together`() {
        val buffer = startBuffer(capacity = 2)
        buffer.offer(listOf(TestRecord("first")))

        assertFalse(buffer.offer(listOf(TestRecord("second"), TestRecord("third"))))
        assertEquals(1, count.measure())
    }

    @Test
    fun `pull cuts the records into batches of the batch size at most`() {
        val buffer = startBuffer(batchSize = 2)
        buffer.offer(listOf(TestRecord("first"), TestRecord("second"), TestRecord("third")))

        val batches = buffer.pull()

        assertEquals(
            listOf(listOf(TestRecord("first"), TestRecord("second")), listOf(TestRecord("third"))),
            batches.map(Batch<TestRecord>::records),
        )
    }

    @Test
    fun `a batch not acknowledged comes again with the same id`() {
        val buffer = startBuffer()
        buffer.offer(listOf(TestRecord("first")))
        val pulled = buffer.pull()
        buffer.offer(listOf(TestRecord("second")))

        val repulled = buffer.pull()

        assertEquals(pulled.single(), repulled.first())
        assertEquals(listOf(TestRecord("second")), repulled.last().records)
    }

    @Test
    fun `an acknowledged batch leaves the buffer`() {
        val buffer = startBuffer()
        buffer.offer(listOf(TestRecord("first")))

        buffer.acknowledge(buffer.pull().single())

        assertEquals(emptyList<Any>(), buffer.pull())
        assertEquals(0, count.measure())
    }

    @Test
    fun `a batch acknowledged out of order leaves the ones before it in the buffer`() {
        val buffer = startBuffer(batchSize = 1)
        buffer.offer(listOf(TestRecord("first"), TestRecord("second"), TestRecord("third")))
        val (first, second, third) = buffer.pull()

        buffer.acknowledge(second)

        assertEquals(listOf(first, third), buffer.pull())
        assertEquals(2, count.measure())
    }

    @Test
    fun `a batch not pulled cannot be acknowledged`() {
        val buffer = startBuffer()

        assertThrows<IllegalArgumentException> { buffer.acknowledge(Batch.of(listOf(TestRecord("first")))) }
    }

    @Test
    fun `flush hands over the batches pulled and the records not yet pulled`() {
        val buffer = startBuffer()
        buffer.offer(listOf(TestRecord("first")))
        val pulled = buffer.pull().single()
        buffer.offer(listOf(TestRecord("second")))

        val flushed = buffer.flush()

        assertEquals(pulled, flushed.first())
        assertEquals(listOf(TestRecord("second")), flushed.last().records)
    }

    @Test
    fun `the batches pulled still count as records of the buffer`() {
        val buffer = startBuffer(capacity = 2)
        buffer.offer(listOf(TestRecord("first"), TestRecord("second")))
        buffer.pull()

        assertEquals(2, count.measure())
        assertFalse(buffer.offer(listOf(TestRecord("third"))))
    }

    @Test
    fun `an empty buffer has no record wait`() {
        startBuffer()

        assertEquals(Duration.ZERO, wait.measure())
    }

    @Test
    fun `the record wait is that of the oldest record`() {
        val buffer = startBuffer()
        buffer.offer(listOf(TestRecord("first", acceptedAt = now.minusSeconds(5))))
        buffer.offer(listOf(TestRecord("second", acceptedAt = now.minusSeconds(2))))

        assertEquals(Duration.ofSeconds(5), wait.measure())
    }

    @Test
    fun `the record wait counts the batches pulled until they are acknowledged`() {
        val buffer = startBuffer()
        buffer.offer(listOf(TestRecord("first", acceptedAt = now.minusSeconds(5))))
        val pulled = buffer.pull().single()
        buffer.offer(listOf(TestRecord("second", acceptedAt = now.minusSeconds(2))))

        assertEquals(Duration.ofSeconds(5), wait.measure())

        buffer.acknowledge(pulled)

        assertEquals(Duration.ofSeconds(2), wait.measure())
    }

    @Test
    fun `a buffer not started takes no records`() {
        val buffer = createBuffer()

        assertThrows<IllegalStateException> { buffer.offer(listOf(TestRecord("first"))) }
    }

    @Test
    fun `a stopped buffer takes no records and hands over none`() {
        val buffer = startBuffer()
        buffer.stop()

        assertThrows<IllegalStateException> { buffer.offer(listOf(TestRecord("first"))) }
        assertThrows<IllegalStateException> { buffer.pull() }
    }

    @Test
    fun `a batch size must be positive`() {
        assertThrows<IllegalArgumentException> { createBuffer(batchSize = 0) }
    }

    private fun startBuffer(
        batchSize: Int = 10,
        capacity: Int = 10,
    ) = createBuffer(batchSize, capacity).apply(InMemoryRecordBuffer<TestRecord>::start)

    private fun createBuffer(
        batchSize: Int = 10,
        capacity: Int = 10,
    ) = InMemoryRecordBuffer<TestRecord>(
        batchSize = batchSize,
        usages = listOf(count, wait),
        admissionPolicies = listOf(CapacityAdmissionPolicy("record-count", count, capacity)),
    )
}
