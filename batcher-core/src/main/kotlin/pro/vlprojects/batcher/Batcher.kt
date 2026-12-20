package pro.vlprojects.batcher

import pro.vlprojects.batcher.accept.Acceptor
import pro.vlprojects.batcher.buffer.RecordBuffer
import pro.vlprojects.batcher.dispatch.Dispatcher

// The acceptor and the dispatcher share this buffer, so neither of them owns its lifecycle.
public class Batcher<R : Record<*>>(
    private val acceptor: Acceptor<R>,
    private val buffer: RecordBuffer<R>,
    private val dispatcher: Dispatcher<R>,
) : Lifecycle {

    override fun start() {
        buffer.start()
        dispatcher.start()
        acceptor.start()
    }

    override fun stop() {
        acceptor.stop()
        dispatcher.stop()
        buffer.stop()
    }

    public fun process(record: R): Unit = acceptor.accept(record)

    public fun process(records: Collection<R>): Unit = acceptor.accept(records)
}
