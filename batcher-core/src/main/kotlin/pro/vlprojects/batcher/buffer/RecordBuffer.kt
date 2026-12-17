package pro.vlprojects.batcher.buffer

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record

// Called from the consumer, the dispatching and the scrape threads: must be thread-safe.
public interface RecordBuffer<R : Record<*>> {

    public fun open()

    public fun close()

    public fun add(record: R)

    public fun add(records: Collection<R>): Unit = records.forEach(::add)

    public fun poll(batchSize: Int): List<Batch<R>>

    public fun acknowledge(batch: Batch<R>)
}
