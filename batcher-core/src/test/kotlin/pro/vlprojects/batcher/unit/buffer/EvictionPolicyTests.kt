package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.buffer.eviction.ThresholdEvictionPolicy
import pro.vlprojects.batcher.unit.dispatch.DispatchingBuffer
import java.time.Duration

class EvictionPolicyTests {

    @Test
    fun `the threshold policy requires eviction once the usage reaches the threshold`() {
        assertFalse(createSizePolicy(usage = 1).isEvictionRequired())
        assertTrue(createSizePolicy(usage = 2).isEvictionRequired())
        assertTrue(createSizePolicy(usage = 3).isEvictionRequired())
    }

    @Test
    fun `the threshold policy compares any comparable usage`() {
        assertFalse(createDurationPolicy(usage = Duration.ofMillis(999)).isEvictionRequired())
        assertTrue(createDurationPolicy(usage = Duration.ofSeconds(1)).isEvictionRequired())
    }

    @Test
    fun `the threshold policy pulls partial only when told to`() {
        val buffer = DispatchingBuffer()

        createSizePolicy(usage = 2).evict(buffer)
        createDurationPolicy(usage = Duration.ofSeconds(1)).evict(buffer)

        assertEquals(listOf(false, true), buffer.pulls)
    }

    private fun createSizePolicy(usage: Int) =
        ThresholdEvictionPolicy("size", FixedBufferUsage(usage), threshold = 2, partial = false)

    private fun createDurationPolicy(usage: Duration) =
        ThresholdEvictionPolicy("duration", FixedBufferUsage(usage), Duration.ofSeconds(1), partial = true)
}
