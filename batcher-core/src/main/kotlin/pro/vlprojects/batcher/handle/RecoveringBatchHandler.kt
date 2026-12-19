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

    private val logger = LoggerFactory.getLogger(RecoveringBatchHandler::class.java)

    override fun start(): Unit = delegate.start()

    override fun stop(): Unit = delegate.stop()

    override fun handle(batch: Batch<R>) {
        val failure = delegate
            .runCatching { handle(batch) }
            .exceptionOrNull()
            ?: return

        failure.restoreInterruption()

        val unrecovered = policies.fold<RecoveryPolicy<R>, Batch<R>?>(batch) { remaining, policy ->
            remaining?.let { records -> applyPolicy(policy, records, failure) }
        }

        if (unrecovered != null) {
            throw failure
        }
    }

    private fun applyPolicy(policy: RecoveryPolicy<R>, batch: Batch<R>, failure: Throwable) = policy
        .runCatching { recover(batch, failure, delegate) }
        .map { records -> records.takeIf(List<R>::isNotEmpty)?.let(Batch.Factory::of) }
        .onFailure { policyFailure -> logPolicyFailure(policy, batch, policyFailure) }
        .getOrDefault(batch)

    private fun logPolicyFailure(policy: RecoveryPolicy<R>, batch: Batch<R>, failure: Throwable) {
        failure.restoreInterruption()

        logger
            .atWarn()
            .setCause(failure)
            .log { "Recovery policy failed, [policy: ${policy::class.simpleName}, batch: $batch]" }
    }
}

public fun <R : Record<*>> BatchHandler<R>.recovering(policies: List<RecoveryPolicy<R>>): RecoveringBatchHandler<R> =
    RecoveringBatchHandler(this, policies)
