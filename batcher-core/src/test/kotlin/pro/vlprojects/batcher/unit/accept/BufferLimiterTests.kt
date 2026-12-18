package pro.vlprojects.batcher.unit.accept

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.accept.limiter.CapacityLimiter

class BufferLimiterTests {

    @Test
    fun `the capacity limiter takes records while they fit into the capacity`() {
        val limiter = CapacityLimiter(FixedBufferUsage(recordCount = 1), capacity = 3)

        assertFalse(limiter.isExceededBy(1))
        assertFalse(limiter.isExceededBy(2))
        assertTrue(limiter.isExceededBy(3))
    }

    @Test
    fun `a full buffer exceeds the capacity limiter by a single record`() {
        assertTrue(CapacityLimiter(FixedBufferUsage(recordCount = 2), capacity = 2).isExceededBy(1))
    }

    @Test
    fun `a buffer capacity must be positive`() {
        assertThrows<IllegalArgumentException> { CapacityLimiter(FixedBufferUsage(), capacity = 0) }
    }
}
