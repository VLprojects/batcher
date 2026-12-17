package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.buffer.accept.CapacityBackPressurePolicy
import pro.vlprojects.batcher.buffer.dispatch.BatchSizeDispatchPolicy
import pro.vlprojects.batcher.buffer.dispatch.DurationDispatchPolicy
import java.time.Duration

class BufferPolicyTests {

    private val checkInterval = Duration.ofMillis(100)

    @Test
    fun `the batch size policy dispatches on the record that fills a batch`() {
        val policy = BatchSizeDispatchPolicy(batchSize = 2, checkInterval = checkInterval)

        assertFalse(policy.requiresDispatch(FixedRecordCount(1)))
        assertTrue(policy.requiresDispatch(FixedRecordCount(2)))
        assertTrue(policy.requiresDispatch(FixedRecordCount(3)))
    }

    @Test
    fun `the duration policy dispatches once the oldest record has waited the max duration`() {
        val policy = DurationDispatchPolicy(maxDuration = Duration.ofSeconds(1), checkInterval = checkInterval)

        assertFalse(policy.requiresDispatch(FixedOldestRecordWait(Duration.ofMillis(999))))
        assertTrue(policy.requiresDispatch(FixedOldestRecordWait(Duration.ofSeconds(1))))
        assertTrue(policy.requiresDispatch(FixedOldestRecordWait(Duration.ofSeconds(2))))
    }

    @Test
    fun `the capacity back-pressure policy pushes back once the buffer is full`() {
        val policy = CapacityBackPressurePolicy(capacity = 2)

        assertFalse(policy.requiresBackPressure(FixedRecordCount(1)))
        assertTrue(policy.requiresBackPressure(FixedRecordCount(2)))
        assertTrue(policy.requiresBackPressure(FixedRecordCount(3)))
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
