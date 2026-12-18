package pro.vlprojects.batcher.buffer.limiter

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.usage.BufferUsage

// The buffer owns its limiters and passes its usage in, as ThreadPoolExecutor does to RejectedExecutionHandler.
public interface BufferLimiter<in R : Record<*>, in U : BufferUsage> {

    public val name: String

    public fun isExceeded(usage: U): Boolean

    public fun admits(usage: U, records: Collection<R>): Boolean
}
