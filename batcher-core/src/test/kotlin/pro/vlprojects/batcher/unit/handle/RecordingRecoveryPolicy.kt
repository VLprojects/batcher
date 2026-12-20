package pro.vlprojects.batcher.unit.handle

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.recovery.RecoveryPolicy
import pro.vlprojects.batcher.unit.TestRecord
import java.util.concurrent.CopyOnWriteArrayList

class RecordingRecoveryPolicy(
    private val recovering: (Batch<TestRecord>) -> Batch<TestRecord> = { batch -> Batch.empty(batch.id) },
) : RecoveryPolicy<TestRecord> {

    val recovered = CopyOnWriteArrayList<List<TestRecord>>()

    val failures = CopyOnWriteArrayList<Throwable?>()

    override fun recover(
        batch: Batch<TestRecord>,
        failure: Throwable?,
        handler: BatchHandler<TestRecord>,
    ): Batch<TestRecord> {
        recovered.add(batch.records)
        failures.add(failure)

        return recovering(batch)
    }
}
