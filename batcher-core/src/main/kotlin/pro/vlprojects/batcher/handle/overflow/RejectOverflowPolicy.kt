package pro.vlprojects.batcher.handle.overflow

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import java.util.concurrent.RejectedExecutionException

// The buffer keeps the batch and dispatches it later, except in the flush of a stop: then it is lost.
public class RejectOverflowPolicy<R : Record<*>> : OverflowPolicy<R> {

    override fun handle(batch: Batch<R>, handler: BatchHandler<R>): Nothing =
        throw RejectedExecutionException("Batch queue is full, [batch: $batch]")

    override fun toString(): String = "RejectOverflowPolicy"
}
