package pro.vlprojects.batcher.queue.policy

import pro.vlprojects.batcher.queue.QueueUsage
import java.time.Duration

public class CapacityQueueBackPressurePolicy(
    public val capacity: Int,
    override val enqueueTimeout: Duration,
) : QueueBackPressurePolicy<QueueUsage> {

    override val name: String = "capacity"

    init {
        require(capacity > 0) { "Capacity must be positive, [capacity: $capacity]" }
        require(!enqueueTimeout.isNegative) {
            "Enqueue timeout must not be negative, [enqueueTimeout: $enqueueTimeout]"
        }
    }

    override fun isSaturated(usage: QueueUsage): Boolean = usage.batchCount >= capacity

    override fun toString(): String =
        "CapacityQueueBackPressurePolicy[capacity: $capacity, enqueueTimeout: $enqueueTimeout]"
}
