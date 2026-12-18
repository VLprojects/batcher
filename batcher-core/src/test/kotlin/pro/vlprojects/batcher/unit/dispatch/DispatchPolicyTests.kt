package pro.vlprojects.batcher.unit.dispatch

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.dispatch.policy.DurationDispatchPolicy
import pro.vlprojects.batcher.dispatch.policy.SizeDispatchPolicy
import pro.vlprojects.batcher.unit.buffer.FixedBufferUsage
import java.time.Duration

class DispatchPolicyTests {

    @Test
    fun `the size policy is ready on the record that fills a batch`() {
        assertFalse(SizeDispatchPolicy(FixedBufferUsage(recordCount = 1), batchSize = 2).isReady())
        assertTrue(SizeDispatchPolicy(FixedBufferUsage(recordCount = 2), batchSize = 2).isReady())
        assertTrue(SizeDispatchPolicy(FixedBufferUsage(recordCount = 3), batchSize = 2).isReady())
    }

    @Test
    fun `the duration policy is ready once the oldest record has waited the max duration`() {
        val maxDuration = Duration.ofSeconds(1)

        assertFalse(
            DurationDispatchPolicy(FixedBufferUsage(maxRecordWait = Duration.ofMillis(999)), maxDuration).isReady(),
        )
        assertTrue(
            DurationDispatchPolicy(FixedBufferUsage(maxRecordWait = Duration.ofSeconds(1)), maxDuration).isReady(),
        )
        assertTrue(
            DurationDispatchPolicy(FixedBufferUsage(maxRecordWait = Duration.ofSeconds(2)), maxDuration).isReady(),
        )
    }

    @Test
    fun `a batch size must be positive`() {
        assertThrows<IllegalArgumentException> { SizeDispatchPolicy(FixedBufferUsage(), batchSize = 0) }
    }

    @Test
    fun `a max duration must be positive`() {
        assertThrows<IllegalArgumentException> {
            DurationDispatchPolicy(FixedBufferUsage(), maxDuration = Duration.ZERO)
        }
    }
}
