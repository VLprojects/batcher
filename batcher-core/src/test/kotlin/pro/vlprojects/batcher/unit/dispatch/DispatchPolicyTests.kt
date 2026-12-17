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

    @Test
    fun `the batch size policy is ready on the record that fills a batch`() {
        val policy = BatchSizeDispatchPolicy(batchSize = 2)

        assertFalse(policy.isReady(FixedBufferUsage(recordCount = 1)))
        assertTrue(policy.isReady(FixedBufferUsage(recordCount = 2)))
        assertTrue(policy.isReady(FixedBufferUsage(recordCount = 3)))
    }

    @Test
    fun `the duration policy is ready once the oldest record has waited the max duration`() {
        val policy = DurationDispatchPolicy(maxDuration = Duration.ofSeconds(1))

        assertFalse(policy.isReady(FixedBufferUsage(maxRecordWait = Duration.ofMillis(999))))
        assertTrue(policy.isReady(FixedBufferUsage(maxRecordWait = Duration.ofSeconds(1))))
        assertTrue(policy.isReady(FixedBufferUsage(maxRecordWait = Duration.ofSeconds(2))))
    }

    @Test
    fun `a batch size must be positive`() {
        assertThrows<IllegalArgumentException> { BatchSizeDispatchPolicy(batchSize = 0) }
    }

    @Test
    fun `a max duration must be positive`() {
        assertThrows<IllegalArgumentException> { DurationDispatchPolicy(maxDuration = Duration.ZERO) }
    }
}
