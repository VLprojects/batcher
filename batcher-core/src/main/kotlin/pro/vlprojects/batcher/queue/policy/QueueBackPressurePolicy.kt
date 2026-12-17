package pro.vlprojects.batcher.queue.policy

import pro.vlprojects.batcher.queue.QueueUsage
import java.time.Duration

// Decides when the writing queue stops taking batches; past the enqueue timeout they go to the EnqueuingFallback.
public interface QueueBackPressurePolicy<in U : QueueUsage> {

    public val name: String

    public val enqueueTimeout: Duration

    public fun isSaturated(usage: U): Boolean
}
