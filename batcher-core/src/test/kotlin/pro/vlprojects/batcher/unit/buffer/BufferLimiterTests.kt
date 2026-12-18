package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.buffer.limiter.RecordCountCapacityLimiter
import pro.vlprojects.batcher.unit.TestRecord

class BufferLimiterTests {

    private val records = listOf(TestRecord("first"), TestRecord("second"))

    @Test
    fun `the record count capacity limiter admits records that fit into its capacity`() {
        assertTrue(RecordCountCapacityLimiter(capacity = 3).admits(FixedBufferUsage(recordCount = 1), records))
        assertFalse(RecordCountCapacityLimiter(capacity = 3).admits(FixedBufferUsage(recordCount = 2), records))
    }

    @Test
    fun `the record count capacity limiter is exceeded only past its capacity`() {
        assertFalse(RecordCountCapacityLimiter(capacity = 2).isExceeded(FixedBufferUsage(recordCount = 2)))
        assertTrue(RecordCountCapacityLimiter(capacity = 2).isExceeded(FixedBufferUsage(recordCount = 3)))
    }

    @Test
    fun `a buffer capacity must be positive`() {
        assertThrows<IllegalArgumentException> { RecordCountCapacityLimiter(capacity = 0) }
    }
}
