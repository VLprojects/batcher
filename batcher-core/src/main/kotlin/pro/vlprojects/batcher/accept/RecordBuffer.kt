package pro.vlprojects.batcher.accept

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record

// Must be thread-safe: add, pull and acknowledge come from different threads.
public interface RecordBuffer<R : Record<*>> {

    public fun open()

    public fun close()

    public fun hasCapacityFor(records: Collection<R>): Boolean

    public fun add(record: R)

    public fun add(records: Collection<R>): Unit = records.forEach(::add)

    public fun pull(): List<Batch<R>>

    public fun flush(): List<Batch<R>>

    public fun acknowledge(batch: Batch<R>)
}
