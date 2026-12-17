package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.buffer.policy.CapacityAcceptancePolicy

class BufferPolicyTests {

    @Test
    fun `the capacity policy accepts until the buffer holds its capacity`() {
        val policy = CapacityAcceptancePolicy(capacity = 2)

        assertTrue(policy.accepts(FixedBufferUsage(recordCount = 1)))
        assertFalse(policy.accepts(FixedBufferUsage(recordCount = 2)))
        assertFalse(policy.accepts(FixedBufferUsage(recordCount = 3)))
    }

    @Test
    fun `a buffer capacity must be positive`() {
        assertThrows<IllegalArgumentException> { CapacityAcceptancePolicy(capacity = 0) }
    }
}
