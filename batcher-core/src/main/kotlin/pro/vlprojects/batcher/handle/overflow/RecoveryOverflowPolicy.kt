package pro.vlprojects.batcher.handle.overflow

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.recovery.RecoveryPolicy
import java.util.concurrent.RejectedExecutionException

public class RecoveryOverflowPolicy<R : Record<*>>(
    private val policy: RecoveryPolicy<R>,
) : OverflowPolicy<R> {

    override fun handle(batch: Batch<R>, handler: BatchHandler<R>): Unit = "Batch queue is full, [batch: $batch]"
        .let(::RejectedExecutionException)
        .let { failure -> policy.recover(batch, failure) }

    override fun toString(): String = "RecoveryOverflowPolicy[policy: $policy]"
}
