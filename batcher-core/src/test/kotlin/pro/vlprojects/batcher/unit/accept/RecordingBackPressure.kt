package pro.vlprojects.batcher.unit.accept

import pro.vlprojects.batcher.accept.backpressure.AcceptBackPressure
import pro.vlprojects.batcher.accept.limiter.BufferLimiter
import pro.vlprojects.batcher.unit.TestRecord

class RecordingBackPressure : AcceptBackPressure<TestRecord> {

    val handled = mutableListOf<Pair<List<TestRecord>, BufferLimiter<*>>>()

    override fun handle(records: Collection<TestRecord>, limiter: BufferLimiter<*>) {
        handled.add(records.toList() to limiter)
    }
}
