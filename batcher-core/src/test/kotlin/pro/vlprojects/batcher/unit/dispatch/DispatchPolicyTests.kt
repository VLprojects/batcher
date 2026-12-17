package pro.vlprojects.batcher.unit.dispatch

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.dispatch.policy.BatchSizeDispatchPolicy
import pro.vlprojects.batcher.dispatch.policy.DurationDispatchPolicy
import pro.vlprojects.batcher.unit.buffer.FixedBufferUsage
import java.time.Duration

class DispatchPolicyTests {

    private val checkInterval = Duration.ofMillis(100)

    @Test
    fun `the batch size policy dispatches on the record that fills a batch`() {
        val policy = BatchSizeDispatchPolicy(batchSize = 2, checkInterval = checkInterval)

        assertFalse(policy.isDue(FixedBufferUsage(recordCount = 1)))
        assertTrue(policy.isDue(FixedBufferUsage(recordCount = 2)))
        assertTrue(policy.isDue(FixedBufferUsage(recordCount = 3)))
    }

    @Test
    fun `the duration policy dispatches once the oldest record has waited the max duration`() {
        val policy = DurationDispatchPolicy(maxDuration = Duration.ofSeconds(1), checkInterval = checkInterval)

        assertFalse(policy.isDue(FixedBufferUsage(maxRecordWait = Duration.ofMillis(999))))
        assertTrue(policy.isDue(FixedBufferUsage(maxRecordWait = Duration.ofSeconds(1))))
        assertTrue(policy.isDue(FixedBufferUsage(maxRecordWait = Duration.ofSeconds(2))))
    }

    @Test
    fun `a batch size must be positive`() {
        assertThrows<IllegalArgumentException> { BatchSizeDispatchPolicy(batchSize = 0, checkInterval = checkInterval) }
    }

    @Test
    fun `a max duration must be positive`() {
        assertThrows<IllegalArgumentException> {
            DurationDispatchPolicy(maxDuration = Duration.ZERO, checkInterval = checkInterval)
        }
    }

    @Test
    fun `a check interval must be at least a millisecond`() {
        val tooShort = Duration.ofNanos(999_999)

        assertThrows<IllegalArgumentException> { BatchSizeDispatchPolicy(batchSize = 1, checkInterval = tooShort) }
        assertThrows<IllegalArgumentException> {
            DurationDispatchPolicy(maxDuration = Duration.ofSeconds(1), checkInterval = tooShort)
        }
    }
}
