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
    private val partSizes: List<Int>,
    private val loggingLevel: Level,
) : RecoveryPolicy<R> {

    private val logger = LoggerFactory.getLogger(javaClass)

    init {
        require(partSizes.isNotEmpty()) { "Part sizes must not be empty" }
        require(partSizes.all { partSize -> partSize > 0 }) { "Part sizes must be positive, [partSizes: $partSizes]" }
        require(partSizes.zipWithNext().all { (larger, smaller) -> larger > smaller }) {
            "Part sizes must decrease with every step, [partSizes: $partSizes]"
        }
    }

    override fun recover(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): Batch<R>? = when (failure) {
        is InterruptedException -> batch
        else -> retryInDecreasingParts(batch, failure, handler)
    }

    private fun retryInDecreasingParts(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): Batch<R>? {
        logger
            .atLevel(loggingLevel)
            .setCause(failure)
            .log { "Batch is not handled, retrying it in parts, [batch: $batch, partSizes: $partSizes]" }

        return partSizes
            .fold(batch.records) { records, partSize -> retryInParts(records, partSize, batch.id, handler) }
            .takeIf(List<R>::isNotEmpty)
            ?.let { failedRecords -> Batch.of(failedRecords, id = batch.id) }
    }

    // Returns the records of the parts that failed.
    private fun retryInParts(records: List<R>, partSize: Int, batchId: UUID, handler: BatchHandler<R>) = records
        .chunked(partSize)
        .filterNot { part -> tryHandle(part, batchId, handler) }
        .flatten()

    // Once the thread is interrupted, the parts left count as failed without a try.
    private fun tryHandle(part: List<R>, batchId: UUID, handler: BatchHandler<R>) = when {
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
