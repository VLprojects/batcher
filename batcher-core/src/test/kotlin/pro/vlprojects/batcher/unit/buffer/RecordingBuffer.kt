package pro.vlprojects.batcher.unit.buffer

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.buffer.RecordBuffer
import pro.vlprojects.batcher.unit.TestRecord

class RecordingBuffer : RecordBuffer<TestRecord> {

    val added = mutableListOf<TestRecord>()

    override fun open() {}

    override fun close() {}

    override fun add(record: TestRecord) {
        added.add(record)
    }

    override fun poll(batchSize: Int) = emptyList<Batch<TestRecord>>()

    override fun acknowledge(batch: Batch<TestRecord>) {}
}
