package pro.vlprojects.batcher.handle.recovery

import org.slf4j.LoggerFactory
import org.slf4j.event.Level
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.fallback.Fallback

public class FallbackRecoveryPolicy<R : Record<*>>(
    private val fallback: Fallback<R>,
    private val loggingLevel: Level,
) : RecoveryPolicy<R> {

    private val logger = LoggerFactory.getLogger(javaClass)

    override fun recover(batch: Batch<R>, failure: Throwable?, handler: BatchHandler<R>): Batch<R> {
        fallback.handle(batch.records)

        logger
            .atLevel(loggingLevel)
            .setCause(failure)
            .log { "Batch is handed to the fallback, [batch: $batch]" }

        return Batch.empty(batch.id)
    }
}
