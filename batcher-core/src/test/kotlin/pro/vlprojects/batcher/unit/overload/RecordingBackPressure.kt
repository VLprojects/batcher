package pro.vlprojects.batcher.unit.overload

import pro.vlprojects.batcher.overload.BackPressure
import pro.vlprojects.batcher.unit.TestRecord

class RecordingBackPressure(
    private val failure: Exception? = null,
) : BackPressure<TestRecord> {

    val deflected = mutableListOf<List<TestRecord>>()

    override fun deflect(records: Collection<TestRecord>) {
        deflected.add(records.toList())
        failure?.let { exception -> throw exception }
    }
}
