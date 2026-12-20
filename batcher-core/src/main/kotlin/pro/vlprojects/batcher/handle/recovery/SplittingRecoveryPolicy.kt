package pro.vlprojects.batcher.handle.recovery

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.restoreInterruption
import java.util.UUID

// One bad record fails a whole insert, and the handler does not say which: each step retries the failed chunks smaller.
// Chunks keep the id of the failed batch: the logs tie them together, and nothing deduplicates by it.
public class SplittingRecoveryPolicy<R : Record<*>>(
    private val chunkSizes: List<Int>,
) : RecoveryPolicy<R> {

    private val logger = LoggerFactory.getLogger(javaClass)

    init {
        require(chunkSizes.isNotEmpty()) { "Chunk sizes must not be empty" }
        require(
            chunkSizes.all { chunkSize ->
                chunkSize > 0
            },
        ) { "Chunk sizes must be positive, [chunkSizes: $chunkSizes]" }
        require(chunkSizes.zipWithNext().all { (larger, smaller) -> larger > smaller }) {
            "Chunk sizes must decrease with every step, [chunkSizes: $chunkSizes]"
        }
    }

    override fun recover(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): Batch<R>? = when (failure) {
        is InterruptedException -> batch
        else -> isolateFailedRecords(batch, failure, handler)
    }

    private fun isolateFailedRecords(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): Batch<R>? {
        logger
            .atDebug()
            .setCause(failure)
            .log { "Batch is not handled, retrying it in chunks, [batch: $batch, chunkSizes: $chunkSizes]" }

        var failedRecords = batch.records

        for (chunkSize in chunkSizes) {
            failedRecords = retryInChunks(failedRecords, chunkSize, batch.id, handler)
        }

        return when {
            failedRecords.isEmpty() -> null
            else -> Batch.of(failedRecords, id = batch.id)
        }
    }

    // Returns the records of the chunks that failed.
    private fun retryInChunks(records: List<R>, chunkSize: Int, batchId: UUID, handler: BatchHandler<R>) = records
        .chunked(chunkSize)
        .map { chunk -> Batch.of(chunk, id = batchId) }
        .filter { chunk -> hasFailed(chunk, handler) }
        .flatMap(Batch<R>::records)

    private fun hasFailed(chunk: Batch<R>, handler: BatchHandler<R>): Boolean {
        // An interrupted thread must stop: the chunks left count as failed without a try.
        if (Thread.currentThread().isInterrupted) {
            return true
        }

        return handler
            .runCatching { handle(chunk) }
            .onFailure(Throwable::restoreInterruption)
            .isFailure
    }
}
