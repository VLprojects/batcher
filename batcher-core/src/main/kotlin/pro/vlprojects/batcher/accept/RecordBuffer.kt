package pro.vlprojects.batcher.accept

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record

// Must be thread-safe: offer, pull and acknowledge come from different threads.
public interface RecordBuffer<R : Record<*>> {

    public fun open()

    public fun close()

    // All or nothing in one step: false leaves the buffer as it was.
    public fun offer(records: Collection<R>): Boolean

    public fun offer(record: R): Boolean = listOf(record).let(::offer)

    public fun pull(): List<Batch<R>>

    public fun flush(): List<Batch<R>>

    public fun acknowledge(batch: Batch<R>)
}
