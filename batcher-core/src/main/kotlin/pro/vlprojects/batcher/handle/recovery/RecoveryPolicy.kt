package pro.vlprojects.batcher.handle.recovery

import org.slf4j.event.Level
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler

// Returns what is left for the next policy, null when nothing is; a throw leaves the whole batch to it.
public interface RecoveryPolicy<R : Record<*>> {

    // A recovery expected in normal work may log below a warning.
    public val level: Level

    public fun recover(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): Batch<R>?
}
