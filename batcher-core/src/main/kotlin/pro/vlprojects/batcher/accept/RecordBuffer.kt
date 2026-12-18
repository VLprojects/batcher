package pro.vlprojects.batcher.accept

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record

// Must be thread-safe: offer, pull and acknowledge come from different threads.
public interface RecordBuffer<R : Record<*>> {

    public fun open()

    public fun close()

    // Adds the records only if the buffer has capacity for all of them, atomically against concurrent offers.
    public fun offer(records: Collection<R>): Boolean

    public fun offer(record: R): Boolean = listOf(record).let(::offer)

    public fun pull(): List<Batch<R>>

    public fun flush(): List<Batch<R>>

    public fun acknowledge(batch: Batch<R>)
}
