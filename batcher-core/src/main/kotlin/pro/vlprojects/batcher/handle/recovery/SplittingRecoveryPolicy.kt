package pro.vlprojects.batcher.handle.recovery

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.restoreInterruption

// One bad record fails a whole insert, and the handler does not say which: each step splits the failed parts smaller.
// Parts keep the id of the failed batch: the logs tie them together, and nothing deduplicates by it.
public class SplittingRecoveryPolicy<R : Record<*>>(
    private val sizes: List<Int>,
) : RecoveryPolicy<R> {

    private val logger = LoggerFactory.getLogger(SplittingRecoveryPolicy::class.java)

    init {
        require(sizes.isNotEmpty()) { "Part sizes must not be empty" }
        require(sizes.all { size -> size > 0 }) { "Part sizes must be positive, [sizes: $sizes]" }
        require(sizes.zipWithNext().all { (larger, smaller) -> larger > smaller }) {
            "Part sizes must decrease with every step, [sizes: $sizes]"
        }
    }

    override fun recover(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): List<R> = when (failure) {
        is InterruptedException -> batch.records
        else -> handleInSteps(batch, failure, handler)
    }

    private fun handleInSteps(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): List<R> {
        logger
            .atWarn()
            .setCause(failure)
            .log { "Batch is not handled, handling it in parts, [batch: $batch, sizes: $sizes]" }

        return sizes.fold(batch.records) { records, size ->
            when {
                records.isEmpty() -> records
                Thread.currentThread().isInterrupted -> records
                else -> handleInParts(batch, records, size, handler)
            }
        }
    }

    private fun handleInParts(batch: Batch<R>, records: List<R>, size: Int, handler: BatchHandler<R>): List<R> {
        val parts = records.chunked(size)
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
