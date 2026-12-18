package pro.vlprojects.batcher.unit.accept

import pro.vlprojects.batcher.accept.fallback.AcceptingFallback
import pro.vlprojects.batcher.accept.policy.BufferAcceptancePolicy
import pro.vlprojects.batcher.unit.TestRecord

class RecordingAcceptingFallback : AcceptingFallback<TestRecord> {

    val handled = mutableListOf<Collection<TestRecord>>()

    override fun handle(records: Collection<TestRecord>, policy: BufferAcceptancePolicy<*>) {
        handled.add(records)
    }
}
