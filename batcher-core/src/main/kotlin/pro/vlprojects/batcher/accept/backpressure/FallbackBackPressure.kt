package pro.vlprojects.batcher.accept.backpressure

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.limiter.BufferLimiter
import pro.vlprojects.batcher.fallback.RecordFallback

public class FallbackBackPressure<in R : Record<*>>(
    private val fallback: RecordFallback<R>,
) : AcceptBackPressure<R> {

    override fun handle(records: Collection<R>, limiter: BufferLimiter<*>): Unit = fallback.handle(records)

    override fun toString(): String = "FallbackBackPressure[fallback: $fallback]"
}
