package pro.vlprojects.batcher.handle.recovery

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler

// Returns the records left unrecovered for the next policy; a throw leaves the whole batch to it.
public fun interface RecoveryPolicy<R : Record<*>> {
    public fun recover(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): List<R>
}
