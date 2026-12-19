package pro.vlprojects.batcher.handle.overflow

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler

// Decides on the dispatcher thread what becomes of a batch the full queue has no place for.
public fun interface OverflowPolicy<R : Record<*>> {
    public fun handle(batch: Batch<R>, handler: BatchHandler<R>)
}
