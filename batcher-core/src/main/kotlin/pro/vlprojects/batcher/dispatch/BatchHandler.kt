package pro.vlprojects.batcher.dispatch

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Lifecycle
import pro.vlprojects.batcher.Record

// Returns the records it did not handle, an empty batch when it handled all; a throw means it handled none.
// At least once: anything left dispatches the batch to all handlers again, so handling must be idempotent.
public interface BatchHandler<R : Record<*>> : Lifecycle {
    public fun handle(batch: Batch<R>): Batch<R>
}
