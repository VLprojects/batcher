package pro.vlprojects.batcher.unit.persist

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.persist.BatchPersister
import pro.vlprojects.batcher.unit.TestRecord
import java.util.concurrent.CopyOnWriteArrayList

class RecordingPersister(
    private val persisting: (Batch<TestRecord>) -> Unit = {},
) : BatchPersister<TestRecord> {

    val attempted = CopyOnWriteArrayList<List<TestRecord>>()

    val persisted = CopyOnWriteArrayList<List<TestRecord>>()

    override fun persist(batch: Batch<TestRecord>) {
        attempted.add(batch.records)
        persisting(batch)
        persisted.add(batch.records)
    }
}
