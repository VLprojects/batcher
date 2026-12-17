package pro.vlprojects.batcher.buffer.fallback

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.policy.BufferBackPressurePolicy

// A throw rejects the records back to the source; a return means they are parked or dropped on purpose.
public fun interface AcceptingFallback<in R : Record<*>> {
    public fun handle(records: Collection<R>, policy: BufferBackPressurePolicy<*>)

    public fun handle(record: R, policy: BufferBackPressurePolicy<*>): Unit = listOf(record)
        .let { records -> handle(records, policy) }
}
