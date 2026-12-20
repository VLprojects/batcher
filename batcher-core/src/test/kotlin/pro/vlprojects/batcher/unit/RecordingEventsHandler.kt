package pro.vlprojects.batcher.unit

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.dispatch.BatchHandler
import java.util.concurrent.CopyOnWriteArrayList

class RecordingEventsHandler(
    private val events: MutableList<String>,
) : BatchHandler<TestRecord> {

    val handled = CopyOnWriteArrayList<Batch<TestRecord>>()

    override fun handle(batch: Batch<TestRecord>): Batch<TestRecord> {
        events.add("handle")
        handled.add(batch)

        return Batch.empty(batch.id)
    }

    override fun start() {
        events.add("handler start")
    }

    override fun stop() {
        events.add("handler stop")
    }
}
