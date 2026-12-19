package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.buffer.eviction.ThresholdEvictionPolicy
import pro.vlprojects.batcher.unit.TestRecord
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
    fun `the threshold policy pulls partial batches only when told to`() {
        val pulls = mutableListOf<Boolean>()
        val pull = { partialBatches: Boolean -> emptyList<Batch<TestRecord>>().also { pulls.add(partialBatches) } }

        createSizePolicy(usage = 2).evict(pull)
        createDurationPolicy(usage = Duration.ofSeconds(1)).evict(pull)

        assertEquals(listOf(false, true), pulls)
    }

    private fun createSizePolicy(usage: Int) =
        ThresholdEvictionPolicy("size", FixedBufferUsage(usage), threshold = 2, partialBatches = false)

    private fun createDurationPolicy(usage: Duration) =
        ThresholdEvictionPolicy("duration", FixedBufferUsage(usage), Duration.ofSeconds(1), partialBatches = true)
}
