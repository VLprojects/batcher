package pro.vlprojects.batcher.handle.overflow

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.fallback.RecordFallback

public class FallbackOverflowPolicy<R : Record<*>>(
    private val fallback: RecordFallback<R>,
) : OverflowPolicy<R> {

    private val logger = LoggerFactory.getLogger(FallbackOverflowPolicy::class.java)

    override fun onOverflow(batch: Batch<R>, delegate: BatchHandler<R>) {
        fallback.handle(batch.records)

        logger.atWarn().log { "Batch queue is full, the batch is handed to the fallback, [batch: $batch]" }
    }
}
