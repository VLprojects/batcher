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
    fun `records that fit under the limit go to the buffer`() {
        val acceptor = Acceptor(buffer, listOf(limiter), listOf(backPressure))
        val records = listOf(TestRecord("first"), TestRecord("second"))

        acceptor.accept(records)

        assertEquals(records, buffer.added)
        assertEquals(emptyList<Any>(), backPressure.handled)
    }

    @Test
    fun `records that do not fit go to the back pressure all together`() {
        val acceptor = Acceptor(buffer, listOf(limiter), listOf(backPressure))
        acceptor.accept(TestRecord("first"))
        val records = listOf(TestRecord("second"), TestRecord("third"))

        acceptor.accept(records)

        assertEquals(listOf(TestRecord("first")), buffer.added)
        assertEquals(listOf(records), backPressure.handled)
    }

    @Test
    fun `records go to the back pressure when any of the limiters has no capacity for them`() {
        val acceptor = Acceptor(buffer, listOf(limiter, CapacityLimiter(usage, capacity = 1)), listOf(backPressure))
        val records = listOf(TestRecord("first"), TestRecord("second"))

        acceptor.accept(records)

        assertEquals(emptyList<TestRecord>(), buffer.added)
        assertEquals(listOf(records), backPressure.handled)
    }

    @Test
    fun `the acceptor takes records again as soon as the buffer is freed`() {
        val acceptor = Acceptor(buffer, listOf(limiter), listOf(backPressure))
        acceptor.accept(listOf(TestRecord("first"), TestRecord("second")))
        buffer.added.clear()

        acceptor.accept(TestRecord("resumed"))

        assertEquals(listOf(TestRecord("resumed")), buffer.added)
    }

    @Test
    fun `a failed back pressure passes the records on to the next one`() {
        val failed = RecordingBackPressure(failure = IllegalStateException("fallback is down"))
        val acceptor = Acceptor(buffer, listOf(limiter), listOf(failed, backPressure))
        val records = listOf(TestRecord("first"), TestRecord("second"), TestRecord("third"))

        acceptor.accept(records)

        assertEquals(listOf(records), failed.handled)
        assertEquals(listOf(records), backPressure.handled)
    }

    @Test
    fun `records no back pressure takes are rejected to the caller with every failure`() {
        val failure = IllegalStateException("fallback is down")
        val acceptor = Acceptor(
            buffer,
            listOf(limiter),
            listOf(RecordingBackPressure(failure = failure)),
        )

        val rejection = assertThrows<BufferLimitExceededException> {
            acceptor.accept(listOf(TestRecord("first"), TestRecord("second"), TestRecord("third")))
        }

        assertEquals(3, rejection.recordCount)
        assertEquals(listOf(failure), rejection.suppressed.toList())
    }

    @Test
    fun `without back pressures the records that do not fit are rejected to the caller`() {
        val acceptor = Acceptor(buffer, listOf(limiter), emptyList())

        assertThrows<BufferLimitExceededException> {
            acceptor.accept(listOf(TestRecord("first"), TestRecord("second"), TestRecord("third")))
        }
    }
}
