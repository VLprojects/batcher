package pro.vlprojects.batcher.accept.backpressure

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.fallback.RecordFallback

public class FallbackBackPressure<in R : Record<*>>(
    private val fallback: RecordFallback<R>,
) : AcceptBackPressure<R> {

    override fun isApplicable(records: Collection<R>): Boolean = true

    override fun handle(records: Collection<R>): Unit = fallback.handle(records)

    override fun toString(): String = "FallbackBackPressure[fallback: $fallback]"
}
