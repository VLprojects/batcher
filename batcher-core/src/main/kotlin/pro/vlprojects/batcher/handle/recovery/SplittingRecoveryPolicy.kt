package pro.vlprojects.batcher.handle.recovery

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.restoreInterruption

// One bad record fails a whole insert, and the handler does not say which: each split retries the failures smaller.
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

        logRetry(batch, failure)

        // The batch has already failed: the retries start with its parts.
        val unhandled = batch
            .chunked(splits.first())
            .flatMap { part -> retry(part, splits.drop(1), handler) }

        return when {
            unhandled.isEmpty() -> null
            else -> Batch.of(unhandled, id = batch.id)
        }
    }

    // Depth first: a failed part goes down to the smallest split before the next part is tried.
    // Returns the records left unhandled; once the thread is interrupted, nothing is tried.
    private fun retry(part: Batch<R>, splits: List<Int>, handler: BatchHandler<R>): List<R> {
        if (Thread.currentThread().isInterrupted) {
            return part.records
        }

        val handled = handler
            .runCatching { handle(part) }
            .onFailure(Throwable::restoreInterruption)
            .isSuccess

        return when {
            handled -> {
                emptyList()
            }

            splits.isEmpty() -> {
                part.records
            }

            else -> {
                part
                    .chunked(splits.first())
                    .flatMap { smallerPart -> retry(smallerPart, splits.drop(1), handler) }
            }
        }
    }

    private fun logRetry(batch: Batch<R>, failure: Throwable) = logger
        .atDebug()
        .setCause(failure)
        .log { "Batch is not handled, retrying it in parts, [batch: $batch, splits: $splits]" }
}
