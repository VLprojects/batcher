package pro.vlprojects.batcher.accept

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record

// Must be thread-safe: offer, pull and acknowledge come from different threads.
public interface RecordBuffer<R : Record<*>> {

    public fun open()

    public fun close()

    // Atomic against concurrent offers: the capacity check and the add are one step, all records or none.
    public fun offer(records: Collection<R>): Boolean

    public fun offer(record: R): Boolean = listOf(record).let(::offer)

    public fun pull(): List<Batch<R>>

    public fun flush(): List<Batch<R>>

    public fun acknowledge(batch: Batch<R>)
}
