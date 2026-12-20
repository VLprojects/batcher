package pro.vlprojects.batcher.handle.recovery

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler

// Returns what is left for the next policy, an empty batch when nothing is; a throw leaves the whole batch to it.
public interface RecoveryPolicy<R : Record<*>> {
    public fun recover(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): Batch<R>
}
