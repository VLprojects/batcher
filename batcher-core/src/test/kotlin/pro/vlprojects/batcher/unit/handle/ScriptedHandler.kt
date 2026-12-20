package pro.vlprojects.batcher.unit.handle

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.unit.TestRecord
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

class ScriptedHandler(
    private val leaving: (List<TestRecord>) -> List<TestRecord> = { emptyList() },
    private val handling: (List<TestRecord>) -> Unit = {},
) : BatchHandler<TestRecord> {

    val attempted = CopyOnWriteArrayList<List<TestRecord>>()

    val handled = CopyOnWriteArrayList<List<TestRecord>>()

    val ids = CopyOnWriteArrayList<UUID>()

    val threads = CopyOnWriteArrayList<String>()

    val events = CopyOnWriteArrayList<String>()

    override fun start() {
        events.add("start")
    }

    override fun stop() {
        events.add("stop")
    }

    override fun handle(batch: Batch<TestRecord>): Batch<TestRecord> {
        attempted.add(batch.records)
        ids.add(batch.id)
        threads.add(Thread.currentThread().name)
        handling(batch.records)
        handled.add(batch.records)

        return batch.records
            .let(leaving)
            .let { unhandled -> Batch.of(unhandled, id = batch.id) }
    }
}
