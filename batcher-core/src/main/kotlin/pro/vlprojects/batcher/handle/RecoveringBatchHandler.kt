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
            .onFailure(Throwable::restoreInterruption)
            .exceptionOrNull()
            ?: return

        val unrecovered = policies.fold(batch.records) { records, policy -> applyPolicy(policy, records, failure) }

        if (unrecovered.isNotEmpty()) {
            throw failure
        }
    }

    override fun handle(record: R): Unit = delegate.handle(record)

    private fun applyPolicy(policy: RecoveryPolicy<R>, records: List<R>, failure: Throwable): List<R> {
        if (records.isEmpty()) {
            return records
        }

        val batch = Batch.of(records)

        return policy
            .runCatching { recover(batch, failure, delegate) }
            .onFailure(Throwable::restoreInterruption)
            .onFailure { policyFailure -> logPolicyFailure(policy, batch, policyFailure) }
            .getOrDefault(records)
    }

    private fun logPolicyFailure(policy: RecoveryPolicy<R>, batch: Batch<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Recovery policy failed, [policy: ${policy::class.simpleName}, batch: $batch]" }
}
