package pro.vlprojects.batcher

import pro.vlprojects.batcher.accept.Acceptor
import pro.vlprojects.batcher.accept.RecordBuffer
import pro.vlprojects.batcher.dispatch.Dispatcher

// The acceptor and the dispatcher must share this buffer: one writes to it, the other reads from it.
public class Batcher<R : Record<*>>(
    private val buffer: RecordBuffer<R>,
    private val acceptor: Acceptor<R>,
    private val dispatcher: Dispatcher<R>,
) {

    public fun open() {
        buffer.open()
        dispatcher.open()
        acceptor.open()
    }

    public fun close() {
        acceptor.close()
        dispatcher.close()
        buffer.close()
    }

    public fun accept(record: R): Unit = acceptor.accept(record)

    public fun accept(records: Collection<R>): Unit = acceptor.accept(records)

    public fun dispatch(): Unit = dispatcher.dispatch()
}
