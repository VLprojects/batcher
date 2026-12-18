package pro.vlprojects.batcher.unit.accept

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.accept.RecordBuffer
import pro.vlprojects.batcher.accept.limiter.RecordCountCapacityLimiter
import pro.vlprojects.batcher.accept.usage.RecordCountUsage
import pro.vlprojects.batcher.unit.TestRecord

class RecordingBuffer(
    capacity: Int = Int.MAX_VALUE,
) : RecordBuffer<TestRecord>,
    RecordCountUsage {

    val added = mutableListOf<TestRecord>()

    var openings = 0

    var closings = 0

    private val limiter = RecordCountCapacityLimiter(this, capacity)

    override fun open() {
        openings++
    }

    override fun close() {
        closings++
    }

    override fun offer(records: Collection<TestRecord>) = limiter
        .admits(records)
        .also { admitted -> if (admitted) added.addAll(records) }

    override fun pull() = emptyList<Batch<TestRecord>>()

    override fun flush() = emptyList<Batch<TestRecord>>()

    override fun acknowledge(batch: Batch<TestRecord>) {}

    override fun countRecords() = added.size
}
