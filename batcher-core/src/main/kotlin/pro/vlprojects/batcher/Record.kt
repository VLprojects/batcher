package pro.vlprojects.batcher

import java.time.Instant

public interface Record<out T : Any> {
    public val payload: T

    public val acceptedAt: Instant
}
