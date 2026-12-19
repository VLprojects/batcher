package pro.vlprojects.batcher.buffer

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Lifecycle
import pro.vlprojects.batcher.Record

// Must be thread-safe: offer, pull and acknowledge come from different threads.
public interface RecordBuffer<R : Record<*>> : Lifecycle {

    // Adds the records only if the buffer has capacity for all of them, atomically against concurrent offers.
    public fun offer(records: Collection<R>): Boolean

    // Full batches only, the rest waits; a partial pull hands the records over as one batch while no full one is ready.
    public fun pull(partial: Boolean): List<Batch<R>>

    // Hands over every record, the last batch partial if need be: only for a graceful shutdown.
    public fun flush(): List<Batch<R>>

    public fun acknowledge(batch: Batch<R>)
}
