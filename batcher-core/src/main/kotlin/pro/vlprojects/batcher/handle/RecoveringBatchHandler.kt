package pro.vlprojects.batcher.handle

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.recovery.RecoveryPolicy

// Policies get what the delegate left, or the whole batch when it threw; the dispatcher dispatches the batch again
// when anything is left.
public class RecoveringBatchHandler<R : Record<*>>(
    private val delegate: BatchHandler<R>,
    private val policies: List<RecoveryPolicy<R>>,
) : BatchHandler<R> {

    private val logger = LoggerFactory.getLogger(javaClass)

    override fun start(): Unit = delegate.start()

    override fun stop(): Unit = delegate.stop()

    override fun handle(batch: Batch<R>): Batch<R> {
        val handling = delegate
            .runCatching { handle(batch) }
            .onFailure(Throwable::restoreInterruption)
        val failure = handling.exceptionOrNull()
        var remaining = handling.getOrDefault(batch)

        for (policy in policies) {
            if (remaining.isEmpty()) {
                break
            }

            remaining = recoverWith(policy, remaining, failure)
        }

        // After a throw, rethrow rather than return what is left: the dispatcher acts alike on both and logs the cause.
        return when {
            remaining.isEmpty() -> remaining
            failure != null -> throw failure
            else -> remaining
        }
    }

    // A failed policy leaves the whole batch to the next one.
    private fun recoverWith(policy: RecoveryPolicy<R>, batch: Batch<R>, failure: Throwable?) = policy
        .runCatching { recover(batch, failure, delegate) }
        .onFailure(Throwable::restoreInterruption)
        .onFailure { policyFailure -> logPolicyFailure(policy, batch, policyFailure) }
        .getOrDefault(batch)

    private fun logPolicyFailure(policy: RecoveryPolicy<R>, batch: Batch<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Recovery policy failed, [policy: ${policy::class.simpleName}, batch: $batch]" }
}
