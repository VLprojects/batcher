package pro.vlprojects.batcher.unit.accept

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.buffer.Buffer
import pro.vlprojects.batcher.unit.TestRecord

class RecordingBuffer(
    private val capacity: Int = Int.MAX_VALUE,
) : Buffer<TestRecord> {

    val added = mutableListOf<TestRecord>()

    var starts = 0

    var stops = 0

    override fun start() {
        starts++
    }

    override fun stop() {
        stops++
    }

    override fun offer(records: Collection<TestRecord>) = (added.size + records.size <= capacity)
        .also { admitted -> if (admitted) added.addAll(records) }

    override fun pull(partial: Boolean) = emptyList<Batch<TestRecord>>()

    override fun flush() = emptyList<Batch<TestRecord>>()

    override fun acknowledge(batch: Batch<TestRecord>) {}
}
