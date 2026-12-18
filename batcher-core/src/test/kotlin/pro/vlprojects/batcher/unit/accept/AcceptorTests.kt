package pro.vlprojects.batcher.unit.accept

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.accept.Acceptor
import pro.vlprojects.batcher.accept.backpressure.BufferLimitExceededException
import pro.vlprojects.batcher.accept.limiter.CapacityLimiter
import pro.vlprojects.batcher.accept.usage.RecordCountUsage
import pro.vlprojects.batcher.unit.TestRecord

class AcceptorTests {

    private val buffer = RecordingBuffer()

    private val usage = object : RecordCountUsage {
        override fun countRecords() = buffer.added.size
    }

    private val limiter = CapacityLimiter(usage, capacity = 2)

    private val backPressure = RecordingBackPressure()

    @Test
    fun `records under the limit go to the buffer`() {
        val acceptor = Acceptor(buffer, listOf(limiter), backPressure)
        val records = listOf(TestRecord("first"), TestRecord("second"))

        acceptor.accept(records)

        assertEquals(records, buffer.added)
        assertEquals(emptyList<Any>(), backPressure.handled)
    }

    @Test
    fun `the records past the limit go to the back pressure in one call`() {
        val acceptor = Acceptor(buffer, listOf(limiter), backPressure)
        val records = listOf(TestRecord("first"), TestRecord("second"), TestRecord("third"), TestRecord("fourth"))

        acceptor.accept(records)

        assertEquals(records.take(2), buffer.added)
        assertEquals(listOf(records.drop(2) to limiter), backPressure.handled)
    }

    @Test
    fun `the acceptor takes records again as soon as the buffer is freed`() {
        val acceptor = Acceptor(buffer, listOf(limiter), backPressure)
        acceptor.accept(listOf(TestRecord("first"), TestRecord("second"), TestRecord("third")))
        buffer.added.clear()

        acceptor.accept(TestRecord("resumed"))

        assertEquals(listOf(TestRecord("resumed")), buffer.added)
    }

    @Test
    fun `by default the records past the limit are rejected to the caller`() {
        val acceptor = Acceptor(buffer, listOf(limiter))

        val failure = assertThrows<BufferLimitExceededException> {
            acceptor.accept(listOf(TestRecord("first"), TestRecord("second"), TestRecord("third")))
        }

        assertEquals(limiter, failure.limiter)
        assertEquals(1, failure.recordCount)
    }
}
