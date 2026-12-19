package pro.vlprojects.batcher.buffer

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record

// Must be thread-safe: offer, pull and acknowledge come from different threads.
public interface RecordBuffer<R : Record<*>> {

    public fun start()

    public fun stop()

    // Adds the records only if the buffer has capacity for all of them, atomically against concurrent offers.
    public fun offer(records: Collection<R>): Boolean

    // Full batches only, the rest waits; with partial batches the records leave as one while no full batch is ready.
    public fun pull(partialBatches: Boolean): List<Batch<R>>

    // Hands over every record, the last batch partial if need be: only for a graceful shutdown.
    public fun flush(): List<Batch<R>>

    public fun acknowledge(batch: Batch<R>)
}
