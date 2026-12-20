package pro.vlprojects.batcher.unit

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.buffer.Buffer
import java.time.Duration
import java.util.concurrent.CopyOnWriteArrayList

class RecordingEventsBuffer : Buffer<TestRecord> {

    val events = CopyOnWriteArrayList<String>()

    private val records = mutableListOf<TestRecord>()

    override fun start() {
        events.add("buffer start")
    }

    override fun stop() {
        events.add("buffer stop")
    }

    @Synchronized
    override fun offer(records: Collection<TestRecord>, timeout: Duration): Boolean {
        events.add("offer")
        this.records.addAll(records)

        return true
    }

    @Synchronized
    override fun pull(partial: Boolean): List<Batch<TestRecord>> {
        events.add("pull")

        return takeRecords()
    }

    @Synchronized
    override fun flush(): List<Batch<TestRecord>> {
        events.add("flush")

        return takeRecords()
    }

    override fun acknowledge(batch: Batch<TestRecord>) {
        events.add("acknowledge")
    }

    private fun takeRecords() = records
        .takeIf(List<TestRecord>::isNotEmpty)
        ?.let { taken -> listOf(Batch.of(taken.toList())) }
        .also { records.clear() }
        .orEmpty()
}
