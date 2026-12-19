package pro.vlprojects.batcher.dispatch

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record

// At least once: a throw from any handler dispatches the batch to all of them again, so handling must be idempotent.
public fun interface BatchHandler<in R : Record<*>> {

    public fun handle(batch: Batch<R>)

    public fun start() {}

    public fun stop() {}
}
