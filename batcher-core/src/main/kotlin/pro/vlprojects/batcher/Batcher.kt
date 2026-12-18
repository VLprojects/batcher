package pro.vlprojects.batcher

import pro.vlprojects.batcher.accept.Acceptor
import pro.vlprojects.batcher.accept.RecordBuffer
import pro.vlprojects.batcher.dispatch.BatchListener
import pro.vlprojects.batcher.dispatch.DispatchScheduler
import pro.vlprojects.batcher.dispatch.Dispatcher

// The acceptor and the dispatcher share this buffer, and the dispatcher hands batches to these listeners.
public class Batcher<R : Record<*>>(
    private val buffer: RecordBuffer<R>,
    private val acceptor: Acceptor<R>,
    private val dispatcher: Dispatcher<R>,
    // Null when the caller schedules the dispatch itself.
    private val dispatchScheduler: DispatchScheduler?,
    private val listeners: List<BatchListener<R>>,
) {

    public fun start() {
        buffer.start()
        listeners.forEach(BatchListener<R>::start)
        dispatcher.start()
        dispatchScheduler?.start()
        acceptor.start()
    }

    // Listeners stop after the dispatcher has handed them what was left in the buffer.
    public fun stop() {
        acceptor.stop()
        dispatchScheduler?.stop()
        dispatcher.stop()
        listeners.forEach(BatchListener<R>::stop)
        buffer.stop()
    }

    public fun process(record: R): Unit = acceptor.accept(record)

    public fun process(records: Collection<R>): Unit = acceptor.accept(records)
}
