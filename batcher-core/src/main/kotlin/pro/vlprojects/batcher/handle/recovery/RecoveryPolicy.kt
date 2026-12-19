package pro.vlprojects.batcher.handle.recovery

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record

// A throw hands the batch back to the dispatcher, which dispatches it to every handler again later.
public fun interface RecoveryPolicy<in R : Record<*>> {
    public fun recover(batch: Batch<R>, failure: Throwable)
}
