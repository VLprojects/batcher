package pro.vlprojects.batcher.unit.accept

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.accept.RecordBuffer
import pro.vlprojects.batcher.unit.TestRecord

class RecordingBuffer : RecordBuffer<TestRecord> {

    val added = mutableListOf<TestRecord>()

    override fun open() {}

    override fun close() {}

    override fun add(record: TestRecord) {
        added.add(record)
    }

    override fun pull() = emptyList<Batch<TestRecord>>()

    override fun pullRemaining() = emptyList<Batch<TestRecord>>()

    override fun acknowledge(batch: Batch<TestRecord>) {}
}
