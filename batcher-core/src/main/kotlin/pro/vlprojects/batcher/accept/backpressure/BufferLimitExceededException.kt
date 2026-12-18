package pro.vlprojects.batcher.accept.backpressure

import pro.vlprojects.batcher.accept.limit.BufferLimit

public class BufferLimitExceededException(
    public val limit: BufferLimit<*>,
    public val recordCount: Int,
) : RuntimeException("Buffer limit is exceeded, [limit: ${limit.name}, records: $recordCount]")
