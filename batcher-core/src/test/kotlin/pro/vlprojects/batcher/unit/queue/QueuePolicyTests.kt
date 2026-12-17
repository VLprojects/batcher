package pro.vlprojects.batcher.unit.queue

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.queue.enqueue.CapacityQueueBackPressurePolicy
import java.time.Duration

class QueuePolicyTests {

    @Test
    fun `the capacity back-pressure policy pushes back once the queue is full`() {
        val policy = CapacityQueueBackPressurePolicy(capacity = 2, enqueueTimeout = Duration.ZERO)

        assertFalse(policy.requiresBackPressure(FixedBatchCount(1)))
        assertTrue(policy.requiresBackPressure(FixedBatchCount(2)))
        assertTrue(policy.requiresBackPressure(FixedBatchCount(3)))
    }

    @Test
    fun `a queue capacity must be positive`() {
        assertThrows<IllegalArgumentException> {
            CapacityQueueBackPressurePolicy(capacity = 0, enqueueTimeout = Duration.ZERO)
        }
    }

    @Test
    fun `an enqueue timeout must not be negative`() {
        assertThrows<IllegalArgumentException> {
            CapacityQueueBackPressurePolicy(capacity = 1, enqueueTimeout = Duration.ofMillis(-1))
        }
    }
}
