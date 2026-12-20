package pro.vlprojects.batcher.handle.recovery

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.restoreInterruption

// One bad record fails a whole insert, and the handler may not say which: each split retries the failed parts smaller.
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

    override fun recover(batch: Batch<R>, failure: Throwable?, handler: BatchHandler<R>): Batch<R> {
        if (failure is InterruptedException) {
            return batch
        }

        logRetry(batch, failure)

        val unhandled = splitAndRetry(batch, splits, handler)

        return Batch.of(unhandled, id = batch.id)
    }

    // The sequence keeps it depth first: a failed part goes down to the smallest split before the next part is handled.
    // Each level drops a split, so the depth never exceeds the number of splits.
    private fun splitAndRetry(failed: Batch<R>, splits: List<Int>, handler: BatchHandler<R>): List<R> {
        val size = splits.firstOrNull() ?: return failed.records

        return failed
            .chunked(size)
            .asSequence()
            .filterNot { part -> handle(part, handler) }
            .flatMap { part -> splitAndRetry(part, splits.drop(1), handler) }
            .toList()
    }

    // Once the thread is interrupted, nothing is tried: the parts left count as failed.
    // A part with anything left counts as failed as a whole.
    private fun handle(part: Batch<R>, handler: BatchHandler<R>): Boolean {
        if (Thread.currentThread().isInterrupted) {
            return false
        }

        return handler
            .runCatching { handle(part) }
            .onFailure(Throwable::restoreInterruption)
            .map(Batch<R>::isEmpty)
            .getOrDefault(false)
    }

    private fun logRetry(batch: Batch<R>, failure: Throwable?) = logger
        .atDebug()
        .setCause(failure)
        .log { "Batch is not handled, retrying it in parts, [batch: $batch, splits: $splits]" }
}
