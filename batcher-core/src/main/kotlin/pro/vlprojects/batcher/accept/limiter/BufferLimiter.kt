package pro.vlprojects.batcher.accept.limiter

import pro.vlprojects.batcher.Record

public interface BufferLimiter<in R : Record<*>> {

    public val name: String

    public fun isExceeded(): Boolean

    public fun hasCapacityFor(records: Collection<R>): Boolean
}
