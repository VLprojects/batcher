package pro.vlprojects.batcher.handle.recovery

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler

// One bad record fails a whole insert, and the handler does not say which: each record gets a try of its own.
public class ScanningRecoveryPolicy<R : Record<*>>(
    private val handler: BatchHandler<R>,
    private val policy: RecoveryPolicy<R>,
) : RecoveryPolicy<R> {

    private val logger = LoggerFactory.getLogger(ScanningRecoveryPolicy::class.java)

    override fun recover(batch: Batch<R>, failure: Throwable) {
        when (failure) {
            is InterruptedException -> policy.recover(batch, failure)
            else -> scan(batch, failure)
        }
    }

    override fun toString(): String = "ScanningRecoveryPolicy[handler: $handler, policy: $policy]"

    // A record the policy throws on does not stop the scan: the rest are still handled, and the throw comes last.
    private fun scan(batch: Batch<R>, failure: Throwable) {
        logger
            .atWarn()
            .setCause(failure)
            .log { "Batch is not handled, handling it record by record, [batch: $batch]" }

        val policyFailures = mutableListOf<Throwable>()

        batch.records.forEachIndexed { index, record ->
            val single = record
                .let(::listOf)
                .let(Batch.Factory::of)
            val recordFailure = handler
                .runCatching { handle(single) }
                .exceptionOrNull()
                ?: return@forEachIndexed

            when (recordFailure) {
                is InterruptedException -> {
                    // The catch cleared the flag: whoever interrupted the thread must still see it.
                    Thread.currentThread().interrupt()

                    val remaining = batch.records
                        .drop(index)
                        .let(Batch.Factory::of)

                    policy
                        .runCatching { recover(remaining, recordFailure) }
                        .onFailure(policyFailures::add)

                    return policyFailures.throwFirst()
                }

                else -> {
                    policy
                        .runCatching { recover(single, recordFailure) }
                        .onFailure(policyFailures::add)
                }
            }
        }

        policyFailures.throwFirst()
    }

    private fun List<Throwable>.throwFirst() {
        val first = firstOrNull() ?: return

        // A policy may throw one instance for every record, and a throwable cannot suppress itself.
        this
            .drop(1)
            .filterNot { failure -> failure === first }
            .forEach(first::addSuppressed)

        throw first
    }
}
