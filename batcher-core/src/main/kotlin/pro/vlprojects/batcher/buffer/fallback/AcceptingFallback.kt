package pro.vlprojects.batcher.buffer.fallback

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.policy.BufferAcceptancePolicy

// A throw rejects the records back to the source; a return means they are parked or dropped on purpose.
public fun interface AcceptingFallback<in R : Record<*>> {
    public fun handle(records: Collection<R>, policy: BufferAcceptancePolicy<*>)

    public fun handle(record: R, policy: BufferAcceptancePolicy<*>): Unit = listOf(record)
        .let { records -> handle(records, policy) }
}
