package pro.vlprojects.batcher.handle.recovery

import org.slf4j.LoggerFactory
import org.slf4j.event.Level
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler

public class DiscardRecoveryPolicy<R : Record<*>>(
    private val level: Level,
) : RecoveryPolicy<R> {

    private val logger = LoggerFactory.getLogger(DiscardRecoveryPolicy::class.java)

    override fun recover(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): List<R> {
        logger
            .atLevel(level)
            .setCause(failure)
            .log { "Batch is discarded, [batch: $batch]" }

        return emptyList()
    }
}
