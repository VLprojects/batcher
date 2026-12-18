package pro.vlprojects.batcher.dispatch

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record

// A throw from any listener dispatches the batch to all of them again: a listener must bear a repeat.
public fun interface BatchDispatchedListener<in R : Record<*>> {
    public fun handle(batch: Batch<R>)
}
