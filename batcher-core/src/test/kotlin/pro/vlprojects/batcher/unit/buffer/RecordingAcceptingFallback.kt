package pro.vlprojects.batcher.unit.buffer

import pro.vlprojects.batcher.buffer.fallback.AcceptingFallback
import pro.vlprojects.batcher.buffer.policy.BufferAcceptancePolicy
import pro.vlprojects.batcher.unit.TestRecord

class RecordingAcceptingFallback : AcceptingFallback<TestRecord> {

    val handled = mutableListOf<Collection<TestRecord>>()

    override fun handle(records: Collection<TestRecord>, policy: BufferAcceptancePolicy<*>) {
        handled.add(records)
    }
}
