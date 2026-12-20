package pro.vlprojects.batcher.handle

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.recovery.RecoveryPolicy

// Records no policy recovers fail the batch: the dispatcher dispatches it again later.
public class RecoveringBatchHandler<R : Record<*>>(
    private val delegate: BatchHandler<R>,
    private val policies: List<RecoveryPolicy<R>>,
) : BatchHandler<R> {

    private val logger = LoggerFactory.getLogger(javaClass)

    override fun start(): Unit = delegate.start()

    override fun stop(): Unit = delegate.stop()

    override fun handle(batch: Batch<R>) {
        val failure = delegate
            .runCatching { handle(batch) }
            .onFailure(Throwable::restoreInterruption)
            .exceptionOrNull()
            ?: return

        val unrecovered = applyPolicies(batch, failure, policies)

        if (unrecovered != null) {
            throw failure
        }
    }

    // Each policy gets what the one before it left: null once nothing is left.
    private tailrec fun applyPolicies(
        batch: Batch<R>,
        failure: Throwable,
        policies: List<RecoveryPolicy<R>>,
    ): Batch<R>? {
        val policy = policies.firstOrNull() ?: return batch
        val unrecovered = applyPolicy(policy, batch, failure) ?: return null

        return applyPolicies(unrecovered, failure, policies.drop(1))
    }

    private fun applyPolicy(policy: RecoveryPolicy<R>, batch: Batch<R>, failure: Throwable) = policy
        .runCatching { recover(batch, failure, delegate) }
        .onFailure(Throwable::restoreInterruption)
        .onFailure { policyFailure -> logPolicyFailure(policy, batch, policyFailure) }
        .getOrDefault(batch)

    private fun logPolicyFailure(policy: RecoveryPolicy<R>, batch: Batch<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Recovery policy failed, [policy: ${policy::class.simpleName}, batch: $batch]" }
}
