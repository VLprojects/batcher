package pro.vlprojects.batcher.accept.backpressure

import pro.vlprojects.batcher.accept.limiter.BufferLimiter

public class BufferLimitExceededException(
    public val limiter: BufferLimiter<*>,
    public val recordCount: Int,
) : RuntimeException("Buffer limit is exceeded, [limiter: ${limiter.name}, records: $recordCount]")
