package pro.vlprojects.batcher.queue.fallback

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record

// A throw counts the batch as lost: the buffer lets go of it once this returns.
public fun interface EnqueuingFallback<in R : Record<*>> {
    public fun handle(batch: Batch<R>, reason: EnqueuingFallbackReason)
}
