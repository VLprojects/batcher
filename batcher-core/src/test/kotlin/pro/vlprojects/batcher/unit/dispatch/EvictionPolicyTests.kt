package pro.vlprojects.batcher.unit.dispatch

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.dispatch.eviction.DurationEvictionPolicy
import pro.vlprojects.batcher.dispatch.eviction.SizeEvictionPolicy
import pro.vlprojects.batcher.unit.buffer.FixedBufferUsage
import java.time.Duration

class EvictionPolicyTests {

    @Test
    fun `the size policy is ready on the record that fills a batch`() {
        assertFalse(SizeEvictionPolicy(FixedBufferUsage(recordCount = 1), batchSize = 2).isReady())
        assertTrue(SizeEvictionPolicy(FixedBufferUsage(recordCount = 2), batchSize = 2).isReady())
        assertTrue(SizeEvictionPolicy(FixedBufferUsage(recordCount = 3), batchSize = 2).isReady())
    }

    @Test
    fun `the duration policy is ready once the oldest record has waited the max duration`() {
        val maxDuration = Duration.ofSeconds(1)

        assertFalse(
            DurationEvictionPolicy(FixedBufferUsage(maxRecordWait = Duration.ofMillis(999)), maxDuration).isReady(),
        )
        assertTrue(
            DurationEvictionPolicy(FixedBufferUsage(maxRecordWait = Duration.ofSeconds(1)), maxDuration).isReady(),
        )
        assertTrue(
            DurationEvictionPolicy(FixedBufferUsage(maxRecordWait = Duration.ofSeconds(2)), maxDuration).isReady(),
        )
    }

    @Test
    fun `a batch size must be positive`() {
        assertThrows<IllegalArgumentException> { SizeEvictionPolicy(FixedBufferUsage(), batchSize = 0) }
    }

    @Test
    fun `a max duration must be positive`() {
        assertThrows<IllegalArgumentException> {
            DurationEvictionPolicy(FixedBufferUsage(), maxDuration = Duration.ZERO)
        }
    }
}
