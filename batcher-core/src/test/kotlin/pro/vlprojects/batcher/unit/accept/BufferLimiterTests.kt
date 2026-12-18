package pro.vlprojects.batcher.unit.accept

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.accept.limiter.CapacityLimiter
import pro.vlprojects.batcher.unit.TestRecord

class BufferLimiterTests {

    private val records = listOf(TestRecord("first"), TestRecord("second"))

    @Test
    fun `the capacity limiter has capacity for records that fit into it`() {
        assertTrue(CapacityLimiter(FixedBufferUsage(recordCount = 1), capacity = 3).hasCapacityFor(records))
        assertFalse(CapacityLimiter(FixedBufferUsage(recordCount = 2), capacity = 3).hasCapacityFor(records))
    }

    @Test
    fun `the capacity limiter is exceeded only past its capacity`() {
        assertFalse(CapacityLimiter(FixedBufferUsage(recordCount = 2), capacity = 2).isExceeded())
        assertTrue(CapacityLimiter(FixedBufferUsage(recordCount = 3), capacity = 2).isExceeded())
    }

    @Test
    fun `a buffer capacity must be positive`() {
        assertThrows<IllegalArgumentException> { CapacityLimiter(FixedBufferUsage(), capacity = 0) }
    }
}
