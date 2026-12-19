package pro.vlprojects.batcher.unit.handle

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.handle.recovery.RecoveryPolicy
import pro.vlprojects.batcher.unit.TestRecord
import java.util.concurrent.CopyOnWriteArrayList

class RecordingRecoveryPolicy(
    private val failure: Exception? = null,
) : RecoveryPolicy<TestRecord> {

    val recovered = CopyOnWriteArrayList<List<TestRecord>>()

    val failures = CopyOnWriteArrayList<Throwable>()

    override fun recover(batch: Batch<TestRecord>, failure: Throwable) {
        recovered.add(batch.records)
        failures.add(failure)
        this.failure?.let { cause -> throw cause }
    }
}
