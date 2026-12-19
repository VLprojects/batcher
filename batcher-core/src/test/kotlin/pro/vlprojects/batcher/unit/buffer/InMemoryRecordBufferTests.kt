package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.buffer.InMemoryRecordBuffer
import pro.vlprojects.batcher.buffer.admission.CapacityAdmissionPolicy
import pro.vlprojects.batcher.buffer.usage.CountUsage
import pro.vlprojects.batcher.buffer.usage.TimeUsage
import pro.vlprojects.batcher.unit.TestRecord
import java.time.Duration
import java.time.Instant
import java.time.InstantSource

class InMemoryRecordBufferTests {

    private val now = Instant.parse("2026-10-21T10:00:10Z")

    private val count = CountUsage()

    private val time = TimeUsage(InstantSource.fixed(now))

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
    fun `pull without partial batches leaves the records short of a full batch waiting`() {
        val buffer = startBuffer(batchSize = 2)
        buffer.offer(listOf(TestRecord("first"), TestRecord("second"), TestRecord("third")))

        val batches = buffer.pull(partialBatches = false)

        assertEquals(listOf(listOf(TestRecord("first"), TestRecord("second"))), batches.map(Batch<TestRecord>::records))
    }

    @Test
    fun `pull with partial batches leaves the records short of a full batch waiting while a full one is ready`() {
        val buffer = startBuffer(batchSize = 2)
        buffer.offer(listOf(TestRecord("first"), TestRecord("second"), TestRecord("third")))

        val batches = buffer.pull(partialBatches = true)

        assertEquals(listOf(listOf(TestRecord("first"), TestRecord("second"))), batches.map(Batch<TestRecord>::records))
    }

    @Test
    fun `pull with partial batches hands over the records as one batch while no full one is ready`() {
        val buffer = startBuffer(batchSize = 3)
        buffer.offer(listOf(TestRecord("first"), TestRecord("second")))

        val batches = buffer.pull(partialBatches = true)

        assertEquals(listOf(listOf(TestRecord("first"), TestRecord("second"))), batches.map(Batch<TestRecord>::records))
    }

    @Test
    fun `pull without partial batches hands over nothing while no full batch is ready`() {
        val buffer = startBuffer(batchSize = 3)
        buffer.offer(listOf(TestRecord("first"), TestRecord("second")))

        assertEquals(emptyList<Any>(), buffer.pull(partialBatches = false))
    }

    @Test
    fun `flush hands over the full batches and the records short of a full batch`() {
        val buffer = startBuffer(batchSize = 2)
        buffer.offer(listOf(TestRecord("first"), TestRecord("second"), TestRecord("third")))

        val batches = buffer.flush()

        assertEquals(
            listOf(listOf(TestRecord("first"), TestRecord("second")), listOf(TestRecord("third"))),
            batches.map(Batch<TestRecord>::records),
        )
    }

    @Test
    fun `the records of a batch not acknowledged come again`() {
        val buffer = startBuffer()
        buffer.offer(listOf(TestRecord("first")))
        buffer.pull(partialBatches = true)
        buffer.offer(listOf(TestRecord("second")))

        val repulled = buffer.pull(partialBatches = true)

        assertEquals(
            listOf(listOf(TestRecord("first"), TestRecord("second"))),
            repulled.map(Batch<TestRecord>::records),
        )
    }

    @Test
    fun `an acknowledged batch leaves the buffer`() {
        val buffer = startBuffer()
        buffer.offer(listOf(TestRecord("first")))

        buffer.acknowledge(buffer.pull(partialBatches = true).single())

        assertEquals(emptyList<Any>(), buffer.pull(partialBatches = true))
        assertEquals(0, count.measure())
    }

    @Test
    fun `a batch acknowledged out of order leaves the records of the others in the buffer`() {
        val buffer = startBuffer(batchSize = 1)
        buffer.offer(listOf(TestRecord("first"), TestRecord("second"), TestRecord("third")))

        buffer.acknowledge(buffer.pull(partialBatches = true)[1])

        assertEquals(
            listOf(listOf(TestRecord("first")), listOf(TestRecord("third"))),
            buffer.pull(partialBatches = true).map(Batch<TestRecord>::records),
        )
        assertEquals(2, count.measure())
    }

    @Test
    fun `a batch not in the buffer cannot be acknowledged`() {
        val buffer = startBuffer()
        buffer.offer(listOf(TestRecord("first")))

        assertThrows<IllegalArgumentException> { buffer.acknowledge(Batch.of(listOf(TestRecord("first")))) }
    }

    @Test
    fun `a batch cannot be acknowledged twice`() {
        val buffer = startBuffer()
        buffer.offer(listOf(TestRecord("first")))
        val batch = buffer.pull(partialBatches = true).single()
        buffer.acknowledge(batch)

        assertThrows<IllegalArgumentException> { buffer.acknowledge(batch) }
    }

    @Test
    fun `flush hands over every record not acknowledged`() {
        val buffer = startBuffer()
        buffer.offer(listOf(TestRecord("first")))
        buffer.pull(partialBatches = true)
        buffer.offer(listOf(TestRecord("second")))

        val flushed = buffer.flush()

        assertEquals(listOf(listOf(TestRecord("first"), TestRecord("second"))), flushed.map(Batch<TestRecord>::records))
    }

    @Test
    fun `the batches pulled still count as records of the buffer`() {
        val buffer = startBuffer(capacity = 2)
        buffer.offer(listOf(TestRecord("first"), TestRecord("second")))
        buffer.pull(partialBatches = true)

        assertEquals(2, count.measure())
        assertFalse(buffer.offer(listOf(TestRecord("third"))))
    }

    @Test
    fun `an empty buffer has no time usage`() {
        startBuffer()

        assertEquals(Duration.ZERO, time.measure())
    }

    @Test
    fun `the time usage is that of the oldest record`() {
        val buffer = startBuffer()
        buffer.offer(listOf(TestRecord("first", acceptedAt = now.minusSeconds(5))))
        buffer.offer(listOf(TestRecord("second", acceptedAt = now.minusSeconds(2))))

        assertEquals(Duration.ofSeconds(5), time.measure())
    }

    @Test
    fun `the time usage counts the batches pulled until they are acknowledged`() {
        val buffer = startBuffer()
        buffer.offer(listOf(TestRecord("first", acceptedAt = now.minusSeconds(5))))
        val pulled = buffer.pull(partialBatches = true).single()
        buffer.offer(listOf(TestRecord("second", acceptedAt = now.minusSeconds(2))))

        assertEquals(Duration.ofSeconds(5), time.measure())

        buffer.acknowledge(pulled)

        assertEquals(Duration.ofSeconds(2), time.measure())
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
        assertThrows<IllegalStateException> { buffer.pull(partialBatches = true) }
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
        usages = listOf(count, time),
        policies = listOf(CapacityAdmissionPolicy("record-count", count, capacity)),
    )
}
