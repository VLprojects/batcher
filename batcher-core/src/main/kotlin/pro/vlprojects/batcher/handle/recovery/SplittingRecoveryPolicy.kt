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

    override fun recover(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): Batch<R> {
        if (failure is InterruptedException) {
            return batch
        }

        logRetry(batch, failure)

        return retryRecursively(batch, splits, handler)
            .let { unhandled -> Batch.of(unhandled, id = batch.id) }
    }

    // Depth first: a failed part goes down to the smallest split before the next part is tried.
    // Each level drops a split, so the depth never exceeds the number of splits.
    private fun retryRecursively(failed: Batch<R>, splits: List<Int>, handler: BatchHandler<R>): List<R> {
        val size = splits.firstOrNull() ?: return failed.records

        return failed
            .chunked(size)
            .flatMap { part -> handleOrSplit(part, splits, handler) }
    }

    // A failed part is split by the sizes after the one that made it.
    private fun handleOrSplit(part: Batch<R>, splits: List<Int>, handler: BatchHandler<R>) = when {
        attempt(part, handler) -> emptyList()
        else -> retryRecursively(part, splits.drop(1), handler)
    }

    // Once the thread is interrupted, nothing is tried: the parts left stay unhandled.
    private fun attempt(part: Batch<R>, handler: BatchHandler<R>): Boolean {
        if (Thread.currentThread().isInterrupted) {
            return false
        }

        return handler
            .runCatching { handle(part) }
            .onFailure(Throwable::restoreInterruption)
            .isSuccess
    }

    private fun logRetry(batch: Batch<R>, failure: Throwable) = logger
        .atDebug()
        .setCause(failure)
        .log { "Batch is not handled, retrying it in parts, [batch: $batch, splits: $splits]" }
}
