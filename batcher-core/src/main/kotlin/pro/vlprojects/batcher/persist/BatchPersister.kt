package pro.vlprojects.batcher.persist

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record

// A throw means the batch is not persisted: its records are retried one by one and then go to the fallback.
public fun interface BatchPersister<in R : Record<*>> {
    public fun persist(batch: Batch<R>)
}
