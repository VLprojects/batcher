package pro.vlprojects.batcher.unit.accept

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.accept.Acceptor
import pro.vlprojects.batcher.accept.backpressure.BufferLimitExceededException
import pro.vlprojects.batcher.accept.limit.CapacityLimit
import pro.vlprojects.batcher.accept.usage.RecordCountUsage
import pro.vlprojects.batcher.unit.AdjustableClock
import pro.vlprojects.batcher.unit.TestRecord
import java.time.Duration

class AcceptorTests {

    private val buffer = RecordingBuffer()

    private val usage = object : RecordCountUsage {
        override fun countRecords() = buffer.added.size
    }

    private val limit = CapacityLimit(capacity = 2)

    private val backPressure = RecordingBackPressure()

    private val clock = AdjustableClock()

    @Test
    fun `records under the limit go to the buffer`() {
        val acceptor = Acceptor(buffer, usage, listOf(limit), backPressure)
        val records = listOf(TestRecord("first"), TestRecord("second"))

        acceptor.accept(records)

        assertEquals(records, buffer.added)
        assertEquals(emptyList<Any>(), backPressure.handled)
    }

    @Test
    fun `the records past the limit go to the back pressure in one call`() {
        val acceptor = Acceptor(buffer, usage, listOf(limit), backPressure)
        val records = listOf(TestRecord("first"), TestRecord("second"), TestRecord("third"), TestRecord("fourth"))

        acceptor.accept(records)

        assertEquals(records.take(2), buffer.added)
        assertEquals(listOf(records.drop(2) to limit), backPressure.handled)
    }

    @Test
    fun `a pause turns records away for its duration even once the buffer is freed`() {
        val acceptor = Acceptor(buffer, usage, listOf(limit), backPressure, Duration.ofSeconds(1), clock)
        acceptor.accept(listOf(TestRecord("first"), TestRecord("second"), TestRecord("third")))
        buffer.added.clear()

        acceptor.accept(TestRecord("paused"))
        clock.advance(Duration.ofSeconds(1))
        acceptor.accept(TestRecord("resumed"))

        assertEquals(listOf(TestRecord("resumed")), buffer.added)
        assertEquals(listOf(TestRecord("paused")), backPressure.handled.last().first)
    }

    @Test
    fun `without a pause the acceptor resumes as soon as the buffer is freed`() {
        val acceptor = Acceptor(buffer, usage, listOf(limit), backPressure, clock = clock)
        acceptor.accept(listOf(TestRecord("first"), TestRecord("second"), TestRecord("third")))
        buffer.added.clear()

        acceptor.accept(TestRecord("resumed"))

        assertEquals(listOf(TestRecord("resumed")), buffer.added)
    }

    @Test
    fun `by default the records past the limit are rejected to the caller`() {
        val acceptor = Acceptor(buffer, usage, listOf(limit))

        val failure = assertThrows<BufferLimitExceededException> {
            acceptor.accept(listOf(TestRecord("first"), TestRecord("second"), TestRecord("third")))
        }

        assertEquals(limit, failure.limit)
        assertEquals(1, failure.recordCount)
    }

    @Test
    fun `a pause duration must not be negative`() {
        assertThrows<IllegalArgumentException> {
            Acceptor(buffer, usage, listOf(limit), backPressure, Duration.ofSeconds(-1))
        }
    }
}
