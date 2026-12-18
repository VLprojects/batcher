package pro.vlprojects.batcher.accept.backpressure

public class BufferLimitExceededException(
    public val recordCount: Int,
) : RuntimeException("Buffer limit is exceeded, [records: $recordCount]")
