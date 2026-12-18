package pro.vlprojects.batcher.unit

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.dispatch.BatchListener

class RecordingEventsListener(
    private val events: MutableList<String>,
) : BatchListener<TestRecord> {

    val handled = mutableListOf<Batch<TestRecord>>()

    override fun handle(batch: Batch<TestRecord>) {
        events.add("handle")
        handled.add(batch)
    }

    override fun start() {
        events.add("listener start")
    }

    override fun stop() {
        events.add("listener stop")
    }
}
