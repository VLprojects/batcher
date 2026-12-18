package pro.vlprojects.batcher.accept.backpressure

import pro.vlprojects.batcher.Record

public interface AcceptBackPressure<in R : Record<*>> {
    public fun handle(records: Collection<R>)
}
