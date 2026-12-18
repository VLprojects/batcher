package pro.vlprojects.batcher.accept.backpressure

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.limit.BufferLimit

public interface AcceptBackPressure<in R : Record<*>> {
    public fun handle(records: Collection<R>, limit: BufferLimit<*>)
}
