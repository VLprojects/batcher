package pro.vlprojects.batcher.handle.recovery

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.restoreInterruption

// One bad record fails a whole insert, and the handler does not say which: each split retries the failures smaller.
// Parts keep the id of the failed batch: the logs tie them together, and nothing deduplicates by it.
public class SplittingRecoveryPolicy<R : Record<*>>(
    private val splits: List<Int>,
) : RecoveryPolicy<R> {

    private val logger = LoggerFactory.getLogger(javaClass)

    init {
        require(splits.isNotEmpty()) { "Splits must not be empty" }
        require(splits.all { size -> size > 0 }) { "Split sizes must be positive, [splits: $splits]" }
        require(splits.zipWithNext().all { (larger, smaller) -> larger > smaller }) {
            "Split sizes must descend, [splits: $splits]"
        }
    }

    override fun recover(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): Batch<R>? {
        if (failure is InterruptedException) {
            return batch
        }

        logger
            .atDebug()
            .setCause(failure)
            .log { "Batch is not handled, retrying it in parts, [batch: $batch, splits: $splits]" }

        var failedParts = listOf(batch)

        for (size in splits) {
            failedParts = failedParts
                .flatMap { part -> split(part, size) }
                .mapNotNull { part -> retry(part, handler) }
        }

        return when {
            failedParts.isEmpty() -> {
                null
            }

            else -> {
                failedParts
                    .flatMap(Batch<R>::records)
                    .let { records -> Batch.of(records, id = batch.id) }
            }
        }
    }

    private fun split(batch: Batch<R>, size: Int) = batch.records
        .chunked(size)
        .map { records -> Batch.of(records, id = batch.id) }

    // Returns the part when it fails again; once the thread is interrupted, without a try.
    private fun retry(part: Batch<R>, handler: BatchHandler<R>): Batch<R>? {
        if (Thread.currentThread().isInterrupted) {
            return part
        }

        val handled = handler
            .runCatching { handle(part) }
            .onFailure(Throwable::restoreInterruption)
            .isSuccess

        return when {
            handled -> null
            else -> part
        }
    }
}
