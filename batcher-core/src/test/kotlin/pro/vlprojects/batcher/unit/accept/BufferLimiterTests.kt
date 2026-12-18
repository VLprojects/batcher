package pro.vlprojects.batcher.unit.accept

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.accept.limiter.CapacityLimiter

class BufferLimiterTests {

    @Test
    fun `the capacity limiter is exceeded once the buffer holds its capacity`() {
        assertFalse(CapacityLimiter(FixedBufferUsage(recordCount = 1), capacity = 2).isExceeded())
        assertTrue(CapacityLimiter(FixedBufferUsage(recordCount = 2), capacity = 2).isExceeded())
        assertTrue(CapacityLimiter(FixedBufferUsage(recordCount = 3), capacity = 2).isExceeded())
    }

    @Test
    fun `a buffer capacity must be positive`() {
        assertThrows<IllegalArgumentException> { CapacityLimiter(FixedBufferUsage(), capacity = 0) }
    }
}
