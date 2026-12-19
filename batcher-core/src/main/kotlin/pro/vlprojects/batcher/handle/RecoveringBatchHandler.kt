package pro.vlprojects.batcher.handle

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.recovery.RecoveryPolicy

public class RecoveringBatchHandler<R : Record<*>>(
    private val delegate: BatchHandler<R>,
    private val policy: RecoveryPolicy<R>,
) : BatchHandler<R> {

    override fun handle(batch: Batch<R>) {
        delegate
            .runCatching { handle(batch) }
            .onFailure { failure -> recover(batch, failure) }
    }

    override fun start(): Unit = delegate.start()

    override fun stop(): Unit = delegate.stop()

    override fun toString(): String = "RecoveringBatchHandler[delegate: $delegate, policy: $policy]"

    private fun recover(batch: Batch<R>, failure: Throwable) {
        // The catch cleared the flag: whoever interrupted the thread must still see it.
        if (failure is InterruptedException) {
            Thread.currentThread().interrupt()
        }

        policy.recover(batch, failure)
    }
}
