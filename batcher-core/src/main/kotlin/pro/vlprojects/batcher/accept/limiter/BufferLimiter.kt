package pro.vlprojects.batcher.accept.limiter

import pro.vlprojects.batcher.Record

public interface BufferLimiter<in R : Record<*>> {

    public val name: String

    public fun isExceeded(): Boolean

    public fun allows(records: Collection<R>): Boolean
}
