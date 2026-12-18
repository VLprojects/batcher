package pro.vlprojects.batcher.unit.accept

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.accept.limit.CapacityLimit

class BufferLimitTests {

    @Test
    fun `the capacity limit is exceeded once the buffer holds its capacity`() {
        val limit = CapacityLimit(capacity = 2)

        assertFalse(limit.isExceeded(FixedBufferUsage(recordCount = 1)))
        assertTrue(limit.isExceeded(FixedBufferUsage(recordCount = 2)))
        assertTrue(limit.isExceeded(FixedBufferUsage(recordCount = 3)))
    }

    @Test
    fun `a buffer capacity must be positive`() {
        assertThrows<IllegalArgumentException> { CapacityLimit(capacity = 0) }
    }
}
