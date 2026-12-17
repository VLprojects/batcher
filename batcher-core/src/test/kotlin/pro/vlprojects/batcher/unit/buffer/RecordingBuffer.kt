package pro.vlprojects.batcher.unit.buffer

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.buffer.RecordBuffer
import pro.vlprojects.batcher.unit.TestRecord
import java.time.Duration

class RecordingBuffer : RecordBuffer<TestRecord> {

    val added = mutableListOf<TestRecord>()

    override val recordCount get() = added.size

    override val oldestRecordWait: Duration = Duration.ZERO

    override fun open() {}

    override fun close() {}

    override fun add(record: TestRecord) {
        added.add(record)
    }

    override fun pull() = emptyList<Batch<TestRecord>>()

    override fun acknowledge(batch: Batch<TestRecord>) {}
}
