package pro.vlprojects.batcher.unit.accept

import pro.vlprojects.batcher.accept.backpressure.AcceptBackPressure
import pro.vlprojects.batcher.accept.limit.BufferLimit
import pro.vlprojects.batcher.unit.TestRecord

class RecordingBackPressure : AcceptBackPressure<TestRecord> {

    val handled = mutableListOf<Pair<List<TestRecord>, BufferLimit<*>>>()

    override fun handle(records: Collection<TestRecord>, limit: BufferLimit<*>) {
        handled.add(records.toList() to limit)
    }
}
