package pro.vlprojects.batcher.handle.overflow

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler

// Called on the dispatcher thread when the queue is full; a throw passes the batch to the next policy.
public fun interface OverflowPolicy<R : Record<*>> {
    public fun onOverflow(batch: Batch<R>, delegate: BatchHandler<R>)
}
