package pro.vlprojects.batcher.unit.accept

import pro.vlprojects.batcher.accept.backpressure.AcceptBackPressure
import pro.vlprojects.batcher.unit.TestRecord

class RecordingBackPressure(
    private val failure: Exception? = null,
) : AcceptBackPressure<TestRecord> {

    val handled = mutableListOf<List<TestRecord>>()

    override fun handle(records: Collection<TestRecord>) {
        handled.add(records.toList())
        failure?.let { exception -> throw exception }
    }
}
