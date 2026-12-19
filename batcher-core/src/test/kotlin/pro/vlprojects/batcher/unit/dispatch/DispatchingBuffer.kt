package pro.vlprojects.batcher.unit.dispatch

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.buffer.RecordBuffer
import pro.vlprojects.batcher.unit.TestRecord
import java.util.concurrent.CopyOnWriteArrayList

class DispatchingBuffer(
    vararg batches: Batch<TestRecord>,
) : RecordBuffer<TestRecord> {

    val unacknowledged = CopyOnWriteArrayList(batches.toList())

    val pulls = CopyOnWriteArrayList<Boolean>()

    var flushes = 0

    override fun start() {}

    override fun stop() {}

    override fun offer(records: Collection<TestRecord>) = false

    override fun pull(partialBatches: Boolean) = unacknowledged
        .toList()
        .also { pulls.add(partialBatches) }

    override fun flush() = unacknowledged
        .toList()
        .also { flushes++ }

    override fun acknowledge(batch: Batch<TestRecord>) {
        unacknowledged.remove(batch)
    }
}
