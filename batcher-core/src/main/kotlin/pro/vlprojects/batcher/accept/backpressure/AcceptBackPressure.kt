package pro.vlprojects.batcher.accept.backpressure

import pro.vlprojects.batcher.Record

public interface AcceptBackPressure<in R : Record<*>> {

    public fun isApplicable(records: Collection<R>): Boolean

    public fun handle(records: Collection<R>)
}
