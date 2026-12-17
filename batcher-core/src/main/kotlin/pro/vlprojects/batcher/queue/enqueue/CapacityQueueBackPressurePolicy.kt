package pro.vlprojects.batcher.queue.enqueue

import pro.vlprojects.batcher.queue.usage.BatchCountMeasurable
import java.time.Duration

public class CapacityQueueBackPressurePolicy(
    public val capacity: Int,
    override val enqueueTimeout: Duration,
) : QueueBackPressurePolicy<BatchCountMeasurable> {

    override val name: String = "capacity"

    init {
        require(capacity > 0) { "Capacity must be positive, [capacity: $capacity]" }
        require(!enqueueTimeout.isNegative) {
            "Enqueue timeout must not be negative, [enqueueTimeout: $enqueueTimeout]"
        }
    }

    override fun requiresBackPressure(queue: BatchCountMeasurable): Boolean = queue.countBatches() >= capacity

    override fun toString(): String =
        "CapacityQueueBackPressurePolicy[capacity: $capacity, enqueueTimeout: $enqueueTimeout]"
}
