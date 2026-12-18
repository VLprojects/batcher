package pro.vlprojects.batcher.unit.accept

import pro.vlprojects.batcher.accept.backpressure.AcceptBackPressure
import pro.vlprojects.batcher.unit.TestRecord

class RecordingBackPressure : AcceptBackPressure<TestRecord> {

    val handled = mutableListOf<List<TestRecord>>()

    override fun handle(records: Collection<TestRecord>) {
        handled.add(records.toList())
    }
}
