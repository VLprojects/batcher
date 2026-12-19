package pro.vlprojects.batcher.unit.dispatch

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.dispatch.eviction.ThresholdEvictionPolicy
import pro.vlprojects.batcher.unit.buffer.FixedBufferUsage
import java.time.Duration

class EvictionPolicyTests {

    @Test
    fun `the threshold policy is ready once the usage reaches the threshold`() {
        assertFalse(ThresholdEvictionPolicy("size", FixedBufferUsage(1), threshold = 2).isEvictionRequired())
        assertTrue(ThresholdEvictionPolicy("size", FixedBufferUsage(2), threshold = 2).isEvictionRequired())
        assertTrue(ThresholdEvictionPolicy("size", FixedBufferUsage(3), threshold = 2).isEvictionRequired())
    }

    @Test
    fun `the threshold policy compares any comparable usage`() {
        val threshold = Duration.ofSeconds(1)

        assertFalse(
            ThresholdEvictionPolicy(
                "duration",
                FixedBufferUsage(Duration.ofMillis(999)),
                threshold,
            ).isEvictionRequired(),
        )
        assertTrue(
            ThresholdEvictionPolicy(
                "duration",
                FixedBufferUsage(Duration.ofSeconds(1)),
                threshold,
            ).isEvictionRequired(),
        )
    }
}
