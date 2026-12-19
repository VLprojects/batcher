package pro.vlprojects.batcher.handle.recovery

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.fallback.RecordFallback

public class FallbackRecoveryPolicy<in R : Record<*>>(
    private val fallback: RecordFallback<R>,
) : RecoveryPolicy<R> {

    private val logger = LoggerFactory.getLogger(FallbackRecoveryPolicy::class.java)

    override fun recover(batch: Batch<R>, failure: Throwable) {
        fallback
            .runCatching { handle(batch.records) }
            .onFailure { fallbackFailure -> fallbackFailure.addSuppressed(failure) }
            .getOrThrow()

        logger
            .atWarn()
            .setCause(failure)
            .log { "Batch is handed to the fallback, [batch: $batch]" }
    }

    override fun toString(): String = "FallbackRecoveryPolicy[fallback: $fallback]"
}
