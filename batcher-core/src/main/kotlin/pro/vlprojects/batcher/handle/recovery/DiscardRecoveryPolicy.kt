package pro.vlprojects.batcher.handle.recovery

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record

public data object DiscardRecoveryPolicy : RecoveryPolicy<Record<*>> {

    private val logger = LoggerFactory.getLogger(DiscardRecoveryPolicy::class.java)

    override fun recover(batch: Batch<Record<*>>, failure: Throwable) {
        logger
            .atWarn()
            .setCause(failure)
            .log { "Batch is discarded, [batch: $batch]" }
    }
}
