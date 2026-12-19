package pro.vlprojects.batcher.dispatch

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Lifecycle
import pro.vlprojects.batcher.Record

// At least once: a throw from any handler dispatches the batch to all of them again, so handling must be idempotent.
public interface BatchHandler<in R : Record<*>> : Lifecycle {

    public fun handle(batch: Batch<R>)

    // Recovery handles a failed batch one record at a time.
    public fun handle(record: R)
}
