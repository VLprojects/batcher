package pro.vlprojects.batcher.handle.overflow

import org.slf4j.LoggerFactory
import org.slf4j.event.Level
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler

public class DiscardOverflowPolicy<R : Record<*>>(
    private val level: Level,
) : OverflowPolicy<R> {

    private val logger = LoggerFactory.getLogger(DiscardOverflowPolicy::class.java)

    override fun divert(batch: Batch<R>, delegate: BatchHandler<R>) {
        logger.atLevel(level).log { "Batch queue is full, the batch is discarded, [batch: $batch]" }
    }
}
