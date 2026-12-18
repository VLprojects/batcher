package pro.vlprojects.batcher.accept.limiter

public interface BufferLimiter {

    public val name: String

    public fun isExceededBy(recordCount: Int): Boolean
}
