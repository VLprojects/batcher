package pro.vlprojects.batcher.unit.dispatch

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.buffer.Buffer
import pro.vlprojects.batcher.unit.TestRecord
import java.time.Duration
import java.util.concurrent.CopyOnWriteArrayList

class DispatchingBuffer(
    vararg batches: Batch<TestRecord>,
) : Buffer<TestRecord> {

    val unacknowledged = CopyOnWriteArrayList(batches.toList())

    val pulls = CopyOnWriteArrayList<Boolean>()

    var flushes = 0

    override fun start() {}

    override fun stop() {}

    override fun offer(records: Collection<TestRecord>, timeout: Duration) = false

    override fun pull(partial: Boolean) = unacknowledged
        .toList()
        .also { pulls.add(partial) }

    override fun flush() = unacknowledged
        .toList()
        .also { flushes++ }

    override fun acknowledge(batch: Batch<TestRecord>) {
        unacknowledged.remove(batch)
    }
}
