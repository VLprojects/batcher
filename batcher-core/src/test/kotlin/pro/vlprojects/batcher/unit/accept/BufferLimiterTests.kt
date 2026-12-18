package pro.vlprojects.batcher.unit.accept

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.accept.limiter.RecordCountCapacityLimiter
import pro.vlprojects.batcher.unit.TestRecord

class BufferLimiterTests {

    private val records = listOf(TestRecord("first"), TestRecord("second"))

    @Test
    fun `the record count capacity limiter admits records that fit into its capacity`() {
        assertTrue(RecordCountCapacityLimiter(FixedBufferUsage(recordCount = 1), capacity = 3).admits(records))
        assertFalse(RecordCountCapacityLimiter(FixedBufferUsage(recordCount = 2), capacity = 3).admits(records))
    }

    @Test
    fun `the record count capacity limiter is exceeded only past its capacity`() {
        assertFalse(RecordCountCapacityLimiter(FixedBufferUsage(recordCount = 2), capacity = 2).isExceeded())
        assertTrue(RecordCountCapacityLimiter(FixedBufferUsage(recordCount = 3), capacity = 2).isExceeded())
    }

    @Test
    fun `a buffer capacity must be positive`() {
        assertThrows<IllegalArgumentException> { RecordCountCapacityLimiter(FixedBufferUsage(), capacity = 0) }
    }
}
