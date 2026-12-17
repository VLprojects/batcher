package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.buffer.policy.BatchSizeDispatchPolicy
import pro.vlprojects.batcher.buffer.policy.CapacityBackPressurePolicy
import pro.vlprojects.batcher.buffer.policy.DurationDispatchPolicy
import java.time.Duration

class BufferPolicyTests {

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

        assertFalse(policy.isDue(FixedBufferUsage(oldestRecordWait = Duration.ofMillis(999))))
        assertTrue(policy.isDue(FixedBufferUsage(oldestRecordWait = Duration.ofSeconds(1))))
        assertTrue(policy.isDue(FixedBufferUsage(oldestRecordWait = Duration.ofSeconds(2))))
    }

    @Test
    fun `the capacity back-pressure policy saturates once the buffer holds its capacity`() {
        val policy = CapacityBackPressurePolicy(capacity = 2)

        assertFalse(policy.isSaturated(FixedBufferUsage(recordCount = 1)))
        assertTrue(policy.isSaturated(FixedBufferUsage(recordCount = 2)))
        assertTrue(policy.isSaturated(FixedBufferUsage(recordCount = 3)))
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

    @Test
    fun `a buffer capacity must be positive`() {
        assertThrows<IllegalArgumentException> { CapacityBackPressurePolicy(capacity = 0) }
    }
}
