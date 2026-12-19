package pro.vlprojects.batcher.handle.overflow

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler

// The dispatcher slows down to the pace of the handler, so the buffer fills up and admission takes over.
public class CallerRunsOverflowPolicy<R : Record<*>> : OverflowPolicy<R> {

    override fun handle(batch: Batch<R>, handler: BatchHandler<R>): Unit = handler.handle(batch)

    override fun toString(): String = "CallerRunsOverflowPolicy"
}
