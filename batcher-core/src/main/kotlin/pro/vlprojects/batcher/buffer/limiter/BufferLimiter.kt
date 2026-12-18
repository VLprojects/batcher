package pro.vlprojects.batcher.buffer.limiter

import pro.vlprojects.batcher.Record

public interface BufferLimiter<in R : Record<*>> {

    public val name: String

    public fun isExceeded(): Boolean

    public fun admits(records: Collection<R>): Boolean
}
