package pro.vlprojects.batcher.queue.fallback

public class EnqueueFailed(
    public val error: Throwable,
) : EnqueuingFallbackReason {
    override fun toString(): String = "EnqueueFailed[error: $error]"
}
