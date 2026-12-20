package pro.vlprojects.batcher.unit.accept

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.buffer.Buffer
import pro.vlprojects.batcher.unit.TestRecord
import java.time.Duration

class RecordingBuffer(
    private val capacity: Int = Int.MAX_VALUE,
) : Buffer<TestRecord> {

    val added = mutableListOf<TestRecord>()

    val timeouts = mutableListOf<Duration>()

    var starts = 0

    var stops = 0

    override fun start() {
        starts++
    }

    override fun stop() {
        stops++
    }

    override fun offer(records: Collection<TestRecord>, timeout: Duration) = (added.size + records.size <= capacity)
        .also { timeouts.add(timeout) }
        .also { admitted -> if (admitted) added.addAll(records) }

    override fun pull(partial: Boolean) = emptyList<Batch<TestRecord>>()

    override fun flush() = emptyList<Batch<TestRecord>>()

    override fun acknowledge(batch: Batch<TestRecord>) {}
}
