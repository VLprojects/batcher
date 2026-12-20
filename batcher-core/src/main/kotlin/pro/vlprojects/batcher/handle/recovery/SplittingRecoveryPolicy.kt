package pro.vlprojects.batcher.handle.recovery

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.restoreInterruption
import java.util.UUID

// One bad record fails a whole insert, and the handler does not say which: each step retries the failures smaller.
// Smaller batches keep the id of the failed batch: the logs tie them together, and nothing deduplicates by it.
public class SplittingRecoveryPolicy<R : Record<*>>(
    private val descendingBatchSizes: List<Int>,
) : RecoveryPolicy<R> {

    private val logger = LoggerFactory.getLogger(javaClass)

    init {
        require(descendingBatchSizes.isNotEmpty()) { "Batch sizes must not be empty" }
        require(descendingBatchSizes.all { batchSize -> batchSize > 0 }) {
            "Batch sizes must be positive, [descendingBatchSizes: $descendingBatchSizes]"
        }
        require(descendingBatchSizes.zipWithNext().all { (larger, smaller) -> larger > smaller }) {
            "Batch sizes must descend with every step, [descendingBatchSizes: $descendingBatchSizes]"
        }
    }

    override fun recover(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): Batch<R>? = when (failure) {
        is InterruptedException -> batch
        else -> retryBySplitting(batch, failure, handler)
    }

    private fun retryBySplitting(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): Batch<R>? {
        logger
            .atDebug()
            .setCause(failure)
            .log {
                "Batch is not handled, retrying it in smaller batches, [batch: $batch, sizes: $descendingBatchSizes]"
            }

        var failedRecords = batch.records

        for (batchSize in descendingBatchSizes) {
            failedRecords = splitAndRetry(failedRecords, batchSize, batch.id, handler)
        }

        return when {
            failedRecords.isEmpty() -> null
            else -> Batch.of(failedRecords, id = batch.id)
        }
    }

    // Returns the records of the smaller batches that failed.
    private fun splitAndRetry(records: List<R>, batchSize: Int, batchId: UUID, handler: BatchHandler<R>) = records
        .chunked(batchSize)
        .map { part -> Batch.of(part, id = batchId) }
        .flatMap { batch -> retry(batch, handler) }

    // Returns the records left unhandled: all of them on a failure or once the thread is interrupted.
    private fun retry(batch: Batch<R>, handler: BatchHandler<R>): List<R> {
        if (Thread.currentThread().isInterrupted) {
            return batch.records
        }

        return handler
            .runCatching { handle(batch) }
            .onFailure(Throwable::restoreInterruption)
            .map { emptyList<R>() }
            .getOrDefault(batch.records)
    }
}
