package pro.vlprojects.batcher.handle.recovery

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler

public class DiscardRecoveryPolicy<R : Record<*>> : RecoveryPolicy<R> {

    private val logger = LoggerFactory.getLogger(DiscardRecoveryPolicy::class.java)

    override fun recover(batch: Batch<R>, failure: Throwable, handler: BatchHandler<R>): List<R> {
        logger
            .atWarn()
            .setCause(failure)
            .log { "Batch is discarded, [batch: $batch]" }

        return emptyList()
    }
}
