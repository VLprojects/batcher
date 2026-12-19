package pro.vlprojects.batcher.handle.overflow

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler

public class DiscardOverflowPolicy<R : Record<*>> : OverflowPolicy<R> {

    private val logger = LoggerFactory.getLogger(DiscardOverflowPolicy::class.java)

    override fun onOverflow(batch: Batch<R>, delegate: BatchHandler<R>) {
        logger.atWarn().log { "Batch queue is full, the batch is discarded, [batch: $batch]" }
    }
}
