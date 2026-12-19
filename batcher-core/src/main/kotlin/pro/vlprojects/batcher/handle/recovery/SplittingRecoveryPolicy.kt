package pro.vlprojects.batcher.handle.recovery

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.restoreInterruption

// One bad record fails a whole insert, and the handler does not say which: smaller parts narrow it down.
// Parts keep the id of the failed batch: the logs tie them together, and nothing deduplicates by it.
public class SplittingRecoveryPolicy<R : Record<*>>(
    private val size: Int,
) : RecoveryPolicy<R> {

    private val logger = LoggerFactory.getLogger(SplittingRecoveryPolicy::class.java)

    init {
        require(size > 0) { "Part size must be positive, [size: $size]" }
    }

    override fun recover(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): List<R> = when (failure) {
        is InterruptedException -> batch.records
        else -> handleInParts(batch, failure, handler)
    }

    private fun handleInParts(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): List<R> {
        logger
            .atWarn()
            .setCause(failure)
            .log { "Batch is not handled, handling it in parts, [batch: $batch, size: $size]" }

        val parts = batch.records.chunked(size)
        val unrecovered = mutableListOf<R>()

        for ((index, part) in parts.withIndex()) {
            val partFailure = handler
                .runCatching { handle(Batch.of(part, id = batch.id)) }
                .exceptionOrNull()
                ?: continue

            if (partFailure is InterruptedException) {
                partFailure.restoreInterruption()
                unrecovered += parts
                    .drop(index)
                    .flatten()

                return unrecovered
            }

            unrecovered += part
        }

        return unrecovered
    }
}
