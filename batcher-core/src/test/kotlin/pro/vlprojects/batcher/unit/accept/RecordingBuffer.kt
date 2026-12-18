package pro.vlprojects.batcher.unit.accept

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.accept.RecordBuffer
import pro.vlprojects.batcher.accept.limiter.CapacityLimiter
import pro.vlprojects.batcher.accept.usage.RecordCountUsage
import pro.vlprojects.batcher.unit.TestRecord

class RecordingBuffer(
    capacity: Int = Int.MAX_VALUE,
) : RecordBuffer<TestRecord>,
    RecordCountUsage {

    val added = mutableListOf<TestRecord>()

    private val limiter = CapacityLimiter(this, capacity)

    override fun open() {}

    override fun close() {}

    override fun hasCapacityFor(records: Collection<TestRecord>) = limiter.hasCapacityFor(records)

    override fun add(record: TestRecord) {
        added.add(record)
    }

    override fun pull() = emptyList<Batch<TestRecord>>()

    override fun flush() = emptyList<Batch<TestRecord>>()

    override fun acknowledge(batch: Batch<TestRecord>) {}

    override fun countRecords() = added.size
}
