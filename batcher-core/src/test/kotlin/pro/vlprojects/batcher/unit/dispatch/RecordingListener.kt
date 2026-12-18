package pro.vlprojects.batcher.unit.dispatch

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.dispatch.BatchDispatchedListener
import pro.vlprojects.batcher.unit.TestRecord
import java.util.concurrent.CopyOnWriteArrayList

class RecordingListener(
    private val failure: Exception? = null,
) : BatchDispatchedListener<TestRecord> {

    val handled = CopyOnWriteArrayList<Batch<TestRecord>>()

    override fun handle(batch: Batch<TestRecord>) {
        handled.add(batch)
        failure?.let { cause -> throw cause }
    }
}
