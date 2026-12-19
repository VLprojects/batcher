package pro.vlprojects.batcher.unit.handle

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.unit.TestRecord
import java.util.concurrent.CopyOnWriteArrayList

class ScriptedHandler(
    private val handling: (Batch<TestRecord>) -> Unit = {},
) : BatchHandler<TestRecord> {

    val attempted = CopyOnWriteArrayList<List<TestRecord>>()

    val handled = CopyOnWriteArrayList<List<TestRecord>>()

    val threads = CopyOnWriteArrayList<String>()

    val events = CopyOnWriteArrayList<String>()

    override fun handle(batch: Batch<TestRecord>) {
        attempted.add(batch.records)
        threads.add(Thread.currentThread().name)
        handling(batch)
        handled.add(batch.records)
    }

    override fun start() {
        events.add("start")
    }

    override fun stop() {
        events.add("stop")
    }
}
