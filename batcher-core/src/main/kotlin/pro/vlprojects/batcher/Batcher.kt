package pro.vlprojects.batcher

import pro.vlprojects.batcher.accept.Acceptor
import pro.vlprojects.batcher.buffer.RecordBuffer
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.dispatch.Dispatcher

// The acceptor and the dispatcher share this buffer, and the dispatcher hands batches to these handlers.
public class Batcher<R : Record<*>>(
    private val buffer: RecordBuffer<R>,
    private val acceptor: Acceptor<R>,
    private val dispatcher: Dispatcher<R>,
    private val handlers: List<BatchHandler<R>>,
) {

    public fun start() {
        buffer.start()
        handlers.forEach(BatchHandler<R>::start)
        dispatcher.start()
        acceptor.start()
    }

    // Handlers stop after the dispatcher has handed them what was left in the buffer.
    public fun stop() {
        acceptor.stop()
        dispatcher.stop()
        handlers.forEach(BatchHandler<R>::stop)
        buffer.stop()
    }

    public fun process(record: R): Unit = acceptor.accept(record)

    public fun process(records: Collection<R>): Unit = acceptor.accept(records)
}
