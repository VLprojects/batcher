package pro.vlprojects.batcher.handle.recovery

import org.slf4j.LoggerFactory
import org.slf4j.event.Level
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.restoreInterruption
import java.util.UUID

// One bad record fails a whole insert, and the handler does not say which: each step retries the failed parts smaller.
// Parts keep the id of the failed batch: the logs tie them together, and nothing deduplicates by it.
public class SplittingRecoveryPolicy<R : Record<*>>(
    private val retryBatchSizes: List<Int>,
    private val loggingLevel: Level,
) : RecoveryPolicy<R> {

    private val logger = LoggerFactory.getLogger(javaClass)

    init {
        require(retryBatchSizes.isNotEmpty()) { "Retry batch sizes must not be empty" }
        require(retryBatchSizes.all { size -> size > 0 }) {
            "Retry batch sizes must be positive, [retryBatchSizes: $retryBatchSizes]"
        }
        require(retryBatchSizes.zipWithNext().all { (larger, smaller) -> larger > smaller }) {
            "Retry batch sizes must decrease with every step, [retryBatchSizes: $retryBatchSizes]"
        }
    }

    override fun recover(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): Batch<R>? = when (failure) {
        is InterruptedException -> batch
        else -> isolateFailedRecords(batch, failure, handler)
    }

    private fun isolateFailedRecords(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): Batch<R>? {
        logger
            .atLevel(loggingLevel)
            .setCause(failure)
            .log {
                "Batch is not handled, retrying it in smaller batches, [batch: $batch, retryBatchSizes: $retryBatchSizes]"
            }

        return retryBatchSizes
            .fold(batch.records) { records, size -> narrowDown(records, toSize = size, batch.id, handler) }
            .takeIf(List<R>::isNotEmpty)
            ?.let { failedRecords -> Batch.of(failedRecords, id = batch.id) }
    }

    // Returns the records of the parts that failed.
    private fun narrowDown(records: List<R>, toSize: Int, batchId: UUID, handler: BatchHandler<R>) = records
        .chunked(toSize)
        .filterNot { part -> isHandled(part, batchId, handler) }
        .flatten()

    // Once the thread is interrupted, the parts left count as failed without a try.
    private fun isHandled(part: List<R>, batchId: UUID, handler: BatchHandler<R>) = when {
        Thread.currentThread().isInterrupted -> {
            false
        }

        else -> {
            handler
                .runCatching { handle(Batch.of(part, id = batchId)) }
                .onFailure(Throwable::restoreInterruption)
                .isSuccess
        }
    }
}
