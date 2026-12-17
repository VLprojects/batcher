package pro.vlprojects.batcher.queue

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import java.time.Duration

// Must be thread-safe: enqueue comes from one thread, take, acknowledge and requeue from another.
public interface WritingBatchQueue<R : Record<*>> : QueueUsage {

    public val isClosed: Boolean

    public val isEmpty: Boolean

    public fun open()

    public fun close()

    public fun enqueue(batch: Batch<R>): EnqueueStatus

    public fun take(timeout: Duration): Batch<R>?

    public fun acknowledge(batch: Batch<R>)

    public fun requeue(batch: Batch<R>)

    public fun takeAll(): List<Batch<R>>
}
