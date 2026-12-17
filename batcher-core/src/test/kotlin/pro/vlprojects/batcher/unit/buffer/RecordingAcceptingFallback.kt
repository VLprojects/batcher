package pro.vlprojects.batcher.unit.buffer

import pro.vlprojects.batcher.buffer.accept.BufferBackPressurePolicy
import pro.vlprojects.batcher.buffer.fallback.AcceptingFallback
import pro.vlprojects.batcher.unit.TestRecord

class RecordingAcceptingFallback : AcceptingFallback<TestRecord> {

    val handled = mutableListOf<Collection<TestRecord>>()

    override fun handle(records: Collection<TestRecord>, policy: BufferBackPressurePolicy<*>) {
        handled.add(records)
    }
}
