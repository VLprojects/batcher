package pro.vlprojects.batcher.buffer

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.usage.BufferUsage

// Must be thread-safe: add, pull, acknowledge and the usage reads come from different threads.
public interface RecordBuffer<R : Record<*>> : BufferUsage {

    public fun open()

    public fun close()

    public fun add(record: R)

    public fun add(records: Collection<R>): Unit = records.forEach(::add)

    public fun pull(): List<Batch<R>>

    public fun acknowledge(batch: Batch<R>)
}
