package pro.vlprojects.batcher.handle.recovery

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.fallback.RecordFallback

public class FallbackRecoveryPolicy<R : Record<*>>(
    private val fallback: RecordFallback<R>,
) : RecoveryPolicy<R> {

    private val logger = LoggerFactory.getLogger(FallbackRecoveryPolicy::class.java)

    override fun recover(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): List<R> {
        fallback.handle(batch.records)

        logger
            .atWarn()
            .setCause(failure)
            .log { "Batch is handed to the fallback, [batch: $batch]" }

        return emptyList()
    }
}
