package pro.vlprojects.batcher.queue

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import java.time.Duration

// Called from the dispatching and the writer threads: must be thread-safe.
public interface WritingBatchQueue<R : Record<*>> {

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
