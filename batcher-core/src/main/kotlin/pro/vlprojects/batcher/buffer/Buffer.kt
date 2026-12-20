package pro.vlprojects.batcher.buffer

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Lifecycle
import pro.vlprojects.batcher.Record
import java.time.Duration

// Must be thread-safe: offer, pull and acknowledge come from different threads.
public interface Buffer<R : Record<*>> : Lifecycle {

    public fun offer(records: Collection<R>): Boolean = offer(records, Duration.ZERO)

    // Adds the records only if the buffer has capacity for all of them, atomically against concurrent offers.
    // Waits for the capacity up to the timeout, as BlockingQueue.offer does: false once it has passed.
    public fun offer(records: Collection<R>, timeout: Duration): Boolean

    // Full batches only, the rest waits; a partial pull hands the records over as one batch while no full one is ready.
    public fun pull(partial: Boolean): List<Batch<R>>

    // Hands over every record, the last batch partial if need be: only for a graceful shutdown.
    public fun flush(): List<Batch<R>>

    public fun acknowledge(batch: Batch<R>)
}
