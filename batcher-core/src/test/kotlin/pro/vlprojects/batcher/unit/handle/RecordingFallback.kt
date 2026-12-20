package pro.vlprojects.batcher.unit.handle

import pro.vlprojects.batcher.fallback.Fallback
import pro.vlprojects.batcher.unit.TestRecord
import java.util.concurrent.CopyOnWriteArrayList

class RecordingFallback(
    private val failure: Exception? = null,
) : Fallback<TestRecord> {

    val handled = CopyOnWriteArrayList<List<TestRecord>>()

    override fun handle(records: Collection<TestRecord>) {
        handled.add(records.toList())
        failure?.let { cause -> throw cause }
    }
}
