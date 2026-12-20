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

        var failed = batch

        for (size in splits) {
            failed = retryInParts(failed, size, handler) ?: return null
        }

        return failed
    }

    // Returns the records of the failed parts as one batch, null once every part is handled.
    private fun retryInParts(batch: Batch<R>, size: Int, handler: BatchHandler<R>): Batch<R>? {
        val failedRecords = batch.records
            .chunked(size)
            .map { records -> Batch.of(records, id = batch.id) }
            .mapNotNull { part -> retry(part, handler) }
            .flatMap(Batch<R>::records)

        return when {
            failedRecords.isEmpty() -> null
            else -> Batch.of(failedRecords, id = batch.id)
        }
    }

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
