package pro.vlprojects.batcher.writer.fallback

public class PersistingFailed(
    public val error: Throwable,
) : WritingFallbackReason {
    override fun toString(): String = "PersistingFailed[error: $error]"
}
