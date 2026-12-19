package pro.vlprojects.batcher.handle.recovery

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.restoreInterruption

// One bad record fails a whole insert, and the handler does not say which: each record gets a try of its own.
public class ScanningRecoveryPolicy<R : Record<*>> : RecoveryPolicy<R> {

    private val logger = LoggerFactory.getLogger(ScanningRecoveryPolicy::class.java)

    override fun recover(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): List<R> = when (failure) {
        is InterruptedException -> batch.records
        else -> scan(batch, failure, handler)
    }

    private fun scan(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): List<R> {
        logger
            .atWarn()
            .setCause(failure)
            .log { "Batch is not handled, handling it record by record, [batch: $batch]" }

        val unrecovered = mutableListOf<R>()

        for ((index, record) in batch.records.withIndex()) {
            val recordFailure = handleRecord(record, handler) ?: continue

            if (recordFailure is InterruptedException) {
                recordFailure.restoreInterruption()
                unrecovered += batch.records.drop(index)

                return unrecovered
            }

            unrecovered += record
        }

        return unrecovered
    }

    private fun handleRecord(record: R, handler: BatchHandler<R>) = record
        .let(::listOf)
        .let(Batch.Factory::of)
        .let { single -> handler.runCatching { handle(single) } }
        .exceptionOrNull()
}
