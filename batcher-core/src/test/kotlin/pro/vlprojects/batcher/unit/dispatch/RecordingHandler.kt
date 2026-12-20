package pro.vlprojects.batcher.unit.dispatch

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.unit.TestRecord
import java.util.concurrent.CopyOnWriteArrayList

class RecordingHandler(
    private val failure: Exception? = null,
    private val unhandled: List<TestRecord> = emptyList(),
) : BatchHandler<TestRecord> {

    val handled = CopyOnWriteArrayList<Batch<TestRecord>>()

    override fun start() {}

    override fun stop() {}

    override fun handle(batch: Batch<TestRecord>): Batch<TestRecord> {
        handled.add(batch)
        failure?.let { cause -> throw cause }

        return Batch.of(unhandled, id = batch.id)
    }
}
