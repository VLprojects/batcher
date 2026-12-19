package pro.vlprojects.batcher.handle.overflow

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler

// The dispatcher slows down to the pace of the delegate, so the buffer fills up and admission takes over.
public class SynchronousOverflowPolicy<R : Record<*>> : OverflowPolicy<R> {
    override fun onOverflow(batch: Batch<R>, delegate: BatchHandler<R>): Unit = delegate.handle(batch)
}
