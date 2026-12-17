package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.buffer.policy.CapacityBackPressurePolicy

class BufferPolicyTests {

    @Test
    fun `the capacity back-pressure policy saturates once the buffer holds its capacity`() {
        val policy = CapacityBackPressurePolicy(capacity = 2)

        assertFalse(policy.isSaturated(FixedBufferUsage(recordCount = 1)))
        assertTrue(policy.isSaturated(FixedBufferUsage(recordCount = 2)))
        assertTrue(policy.isSaturated(FixedBufferUsage(recordCount = 3)))
    }

    @Test
    fun `a buffer capacity must be positive`() {
        assertThrows<IllegalArgumentException> { CapacityBackPressurePolicy(capacity = 0) }
    }
}
