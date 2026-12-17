package pro.vlprojects.batcher.queue.enqueue

import pro.vlprojects.batcher.usage.UsageMeasurable
import java.time.Duration

public interface QueueBackPressurePolicy<in U : UsageMeasurable> {

    public val name: String

    public val enqueueTimeout: Duration

    public fun requiresBackPressure(queue: U): Boolean
}
